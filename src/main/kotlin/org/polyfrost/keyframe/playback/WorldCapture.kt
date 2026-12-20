package org.polyfrost.keyframe.playback

import com.mojang.datafixers.util.Pair
import io.netty.buffer.ByteBuf
import io.netty.buffer.ByteBufUtil
import io.netty.buffer.Unpooled
import io.netty.channel.embedded.EmbeddedChannel
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.network.PacketDecoder
import net.minecraft.network.ProtocolInfo
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket
import net.minecraft.network.protocol.game.ClientboundBossEventPacket
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket
import net.minecraft.network.protocol.game.ClientboundGameEventPacket
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket
import net.minecraft.network.protocol.game.ClientboundSetEntityLinkPacket
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket
import net.minecraft.network.protocol.game.ClientboundSetScorePacket
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.Leashable
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.GameType
//? if <1.21.11
/*import net.minecraft.world.entity.ExperienceOrb*/
import net.minecraft.world.level.chunk.LevelChunk
import net.minecraft.world.scores.DisplaySlot
import org.polyfrost.keyframe.compat.*
import org.polyfrost.keyframe.mixin.Mixin_BossHealthOverlay_Checkpoint
import org.polyfrost.keyframe.mixin.Mixin_ClientboundPlayerInfoUpdatePacket_Checkpoint
import org.polyfrost.keyframe.mixin.Mixin_Hud_Checkpoint
import org.polyfrost.keyframe.mixin.Mixin_PacketDecoder_Checkpoint
import org.polyfrost.keyframe.recording.Recorder
import java.util.EnumSet
import java.util.Optional
import java.util.UUID
import java.util.concurrent.atomic.AtomicReferenceArray

object WorldCapture {
	private val spawnData = Int2IntOpenHashMap()

	private var chunks: AtomicReferenceArray<LevelChunk?>? = null

	fun setChunks(chunks: AtomicReferenceArray<LevelChunk?>) {
		this.chunks = chunks
	}

	fun onAddEntity(id: Int, data: Int) {
		if ((Keyframe.previewing || Recorder.writing) && Minecraft.getInstance().isSameThread) spawnData.put(id, data)
	}

	fun reset() = spawnData.clear()

	internal fun capture(channel: EmbeddedChannel, previous: SavedWorld?): SavedWorld? = encoder(channel)?.let { capture(it, previous) }

	internal fun captureLive(previous: SavedWorld?): SavedWorld? = Recorder.playProtocol?.let { capture(encoder(it), previous) }

	private fun capture(encode: (Packet<*>) -> ByteArray, previous: SavedWorld?): SavedWorld? {
		val mc = Minecraft.getInstance()
		val level = mc.level ?: return null
		val player = mc.player ?: return null
		val connection = mc.connection ?: return null
		settleLight(level)

		val chunks = HashMap<Long, SavedChunk>()
		for (chunk in loadedChunks()) {
			val bytes = encode(chunkPacket(chunk, level))
			val pos = key(chunk)
			val old = previous?.chunks?.get(pos)
			chunks[pos] = if (old != null && old.matches(bytes)) old else SavedChunk(hashOf(bytes), bytes.size, deflate(bytes))
		}

		val frames = ArrayList<ByteArray>()
		fun add(packet: Packet<*>) {
			frames += encode(packet)
		}

		mc.gameMode?.let { add(ClientboundGameEventPacket(ClientboundGameEventPacket.CHANGE_GAME_MODE, it.playerMode.id.toFloat())) }
		val rain = level.getRainLevel(1f)
		add(ClientboundGameEventPacket(if (rain > 0f) ClientboundGameEventPacket.START_RAINING else ClientboundGameEventPacket.STOP_RAINING, 0f))
		add(ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, rain))
		add(ClientboundGameEventPacket(ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, level.getThunderLevel(1f)))

		val entities = level.entitiesForRendering().filter { it !== player && !it.isRemoved }
		val players = connection.onlinePlayerIds.toSet()
		val listed = connection.listedOnlinePlayers.toSet()
		val entries = players.mapNotNull { uuid ->
			val info = connection.getPlayerInfo(uuid) ?: return@mapNotNull null
			//? if >=1.21.11 {
			ClientboundPlayerInfoUpdatePacket.Entry(uuid, info.profile, info in listed, info.latency, info.gameMode, info.tabListDisplayName, info.showHat(), info.tabListOrder, null)
			//?} else
			/*ClientboundPlayerInfoUpdatePacket.Entry(uuid, info.profile, info in listed, info.latency, info.gameMode, info.tabListDisplayName, null)*/
		}
		val npcs = entities.filterIsInstance<Player>().filter { it.uuid !in players }.map {
			//? if >=1.21.11 {
			ClientboundPlayerInfoUpdatePacket.Entry(it.uuid, it.gameProfile, false, 0, GameType.DEFAULT_MODE, null, true, 0, null)
			//?} else
			/*ClientboundPlayerInfoUpdatePacket.Entry(it.uuid, it.gameProfile, false, 0, GameType.DEFAULT_MODE, null, null)*/
		}
		val actions = EnumSet.allOf(ClientboundPlayerInfoUpdatePacket.Action::class.java).apply { remove(ClientboundPlayerInfoUpdatePacket.Action.INITIALIZE_CHAT) }
		add(ClientboundPlayerInfoUpdatePacket(actions, emptyList()).also { (it as Mixin_ClientboundPlayerInfoUpdatePacket_Checkpoint).`keyframe$setEntries`(entries + npcs) })

		for (entity in entities) {
			val base = entity.positionCodec.base
			//? if <1.21.11 {
			/*if (entity is ExperienceOrb) {
				add(experienceOrb(entity, base))
				continue
			}
			*///?}
			add(ClientboundAddEntityPacket(entity.id, entity.uuid, base.x, base.y, base.z, entity.xRot, entity.yRot, entity.type, spawnData.get(entity.id), entity.deltaMovement, entity.yHeadRot.toDouble()))
		}
		for (entity in entities + player) {
			entity.entityData.nonDefaultValues?.let { add(ClientboundSetEntityDataPacket(entity.id, it)) }
			if (entity is LivingEntity) {
				val equipment = EquipmentSlot.entries.map { Pair(it, entity.getItemBySlot(it).copy()) }.filterNot { it.second.isEmpty }
				if (equipment.isNotEmpty() && entity !== player) add(ClientboundSetEquipmentPacket(entity.id, equipment))
				val attributes = entity.attributes.syncableAttributes
				if (attributes.isNotEmpty()) add(ClientboundUpdateAttributesPacket(entity.id, attributes))
			}
			if (entity.passengers.isNotEmpty()) add(ClientboundSetPassengersPacket(entity))
			if (entity is Leashable) entity.leashHolder?.let { add(ClientboundSetEntityLinkPacket(entity, it)) }
		}
		for (effect in player.activeEffects) add(ClientboundUpdateMobEffectPacket(player.id, effect, false))

		val scoreboard = level.scoreboard
		for (objective in scoreboard.objectives) {
			add(ClientboundSetObjectivePacket(objective, ClientboundSetObjectivePacket.METHOD_ADD))
			for (score in scoreboard.listPlayerScores(objective)) {
				add(ClientboundSetScorePacket(score.owner(), objective.name, score.value(), Optional.ofNullable(score.display()), Optional.ofNullable(score.numberFormatOverride())))
			}
		}
		for (slot in DisplaySlot.entries) scoreboard.getDisplayObjective(slot)?.let { add(ClientboundSetDisplayObjectivePacket(slot, it)) }
		for (team in scoreboard.playerTeams) add(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(team, true))

		for (event in (mc.gui.hud.bossOverlay as Mixin_BossHealthOverlay_Checkpoint).`keyframe$getEvents`().values) {
			add(ClientboundBossEventPacket.createAddPacket(event))
		}
		val hud = mc.gui.hud as Mixin_Hud_Checkpoint
		val titleTime = hud.`keyframe$getTitleTime`()
		if (titleTime > 0) {
			add(ClientboundSetTitlesAnimationPacket(hud.`keyframe$getTitleFadeInTime`(), hud.`keyframe$getTitleStayTime`(), hud.`keyframe$getTitleFadeOutTime`()))
			hud.`keyframe$getSubtitle`()?.let { add(ClientboundSetSubtitleTextPacket(it)) }
			hud.`keyframe$getTitle`()?.let { add(ClientboundSetTitleTextPacket(it)) }
		}
		return SavedWorld(players, chunks, frames, titleTime)
	}

	internal fun restore(channel: EmbeddedChannel, world: SavedWorld): List<ByteArray>? {
		val mc = Minecraft.getInstance()
		val level = mc.level ?: return null
		val connection = mc.connection ?: return null
		val encode = encoder(channel) ?: return null
		settleLight(level)

		val frames = ArrayList<ByteArray>()
		val gone = connection.onlinePlayerIds.filter { it !in world.players }
		if (gone.isNotEmpty()) frames += encode(ClientboundPlayerInfoRemovePacket(gone))
		val loaded = HashSet<Long>()
		for (chunk in loadedChunks()) {
			val pos = key(chunk)
			loaded += pos
			val saved = world.chunks[pos]
			when {
				saved == null -> frames += encode(ClientboundForgetLevelChunkPacket(chunk.pos))
				!saved.matches(encode(chunkPacket(chunk, level))) -> frames += saved.inflate()
			}
		}
		for ((pos, saved) in world.chunks) if (pos !in loaded) frames += saved.inflate()
		frames += world.frames
		return frames
	}

	internal fun restored(world: SavedWorld) {
		val mc = Minecraft.getInstance()
		if (world.titleTime > 0) (mc.gui.hud as Mixin_Hud_Checkpoint).`keyframe$setTitleTime`(world.titleTime)
		val connection = mc.connection ?: return
		val npcs = mc.level?.players()?.filter { it.uuid !in world.players }.orEmpty()
		if (npcs.isEmpty()) return
		npcs.forEach { it.skin }
		connection.handlePlayerInfoRemove(ClientboundPlayerInfoRemovePacket(npcs.map { it.uuid }))
	}

	//? if <1.21.11 {
	/*private fun experienceOrb(orb: ExperienceOrb, base: net.minecraft.world.phys.Vec3): Packet<*> {
		val buffer = net.minecraft.network.FriendlyByteBuf(Unpooled.buffer())
		buffer.writeVarInt(orb.id)
		buffer.writeDouble(base.x)
		buffer.writeDouble(base.y)
		buffer.writeDouble(base.z)
		buffer.writeShort(orb.value)
		return try {
			net.minecraft.network.protocol.game.ClientboundAddExperienceOrbPacket.STREAM_CODEC.decode(buffer)
		} finally {
			buffer.release()
		}
	}
	*///?}

	//? if >=26.1 {
	private fun key(chunk: LevelChunk) = chunk.pos.pack()
	//?} else
	/*private fun key(chunk: LevelChunk) = chunk.pos.toLong()*/

	private fun settleLight(level: ClientLevel) {
		while (true) (level.lightUpdateQueue.poll() ?: break).run()
		level.lightEngine.runLightUpdates()
	}

	private fun chunkPacket(chunk: LevelChunk, level: ClientLevel) = ClientboundLevelChunkWithLightPacket(chunk, level.lightEngine, null, null)

	private fun loadedChunks(): List<LevelChunk> {
		val chunks = chunks ?: return emptyList()
		return (0 until chunks.length()).mapNotNull(chunks::get)
	}

	private fun encoder(channel: EmbeddedChannel): ((Packet<*>) -> ByteArray)? {
		val decoder = channel.pipeline().get(PacketDecoder::class.java) ?: return null
		return encoder((decoder as Mixin_PacketDecoder_Checkpoint).`keyframe$getProtocolInfo`())
	}

	private fun encoder(protocol: ProtocolInfo<*>): (Packet<*>) -> ByteArray {
		@Suppress("UNCHECKED_CAST")
		val codec = protocol.codec() as StreamCodec<ByteBuf, Packet<*>>
		return { packet ->
			val buffer = Unpooled.buffer()
			try {
				codec.encode(buffer, packet)
				ByteBufUtil.getBytes(buffer)
			} finally {
				buffer.release()
			}
		}
	}
}
