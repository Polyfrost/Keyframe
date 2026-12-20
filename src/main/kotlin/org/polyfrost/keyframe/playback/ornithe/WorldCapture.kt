package org.polyfrost.keyframe.playback

import com.mojang.authlib.GameProfile
import io.netty.buffer.Unpooled
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap
import it.unimi.dsi.fastutil.ints.IntOpenHashSet
import net.minecraft.client.Minecraft
import net.minecraft.client.entity.living.player.ClientPlayerEntity
import net.minecraft.client.gui.BossBar
import net.minecraft.entity.Entity
import net.minecraft.entity.living.LivingEntity
import net.minecraft.entity.living.mob.MobEntity
import net.minecraft.entity.living.player.PlayerEntity
import net.minecraft.item.FilledMapItem
import net.minecraft.network.NetworkProtocol
import net.minecraft.network.PacketByteBuf
import net.minecraft.network.PacketFlow
import net.minecraft.network.packet.Packet
import net.minecraft.network.packet.s2c.play.AttachEntityS2CPacket
import net.minecraft.network.packet.s2c.play.EntityAttributesS2CPacket
import net.minecraft.network.packet.s2c.play.EntityDataS2CPacket
import net.minecraft.network.packet.s2c.play.EntityEquipmentS2CPacket
import net.minecraft.network.packet.s2c.play.EntityHeadAnglesS2CPacket
import net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket
import net.minecraft.network.packet.s2c.play.EntityTeleportS2CPacket
import net.minecraft.network.packet.s2c.play.EntityVelocityS2CPacket
import net.minecraft.network.packet.s2c.play.GameEventS2CPacket
import net.minecraft.network.packet.s2c.play.MapDataS2CPacket
import net.minecraft.network.packet.s2c.play.PlayerInfoS2CPacket
import net.minecraft.network.packet.s2c.play.ScoreboardDisplayS2CPacket
import net.minecraft.network.packet.s2c.play.ScoreboardObjectiveS2CPacket
import net.minecraft.network.packet.s2c.play.ScoreboardScoreS2CPacket
import net.minecraft.network.packet.s2c.play.TeamS2CPacket
import net.minecraft.network.packet.s2c.play.WorldBorderS2CPacket
import net.minecraft.network.packet.s2c.play.WorldChunkS2CPacket
import net.minecraft.network.packet.s2c.play.WorldChunksS2CPacket
import net.minecraft.text.Text
import net.minecraft.world.chunk.WorldChunk
import org.polyfrost.keyframe.mixin.ornithe.Mixin_ClientChunkCache_Rewind
import org.polyfrost.keyframe.mixin.ornithe.Mixin_GameGui_Checkpoint
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.util.UUID

private const val PLAYER_INFO_ADD = 0
private const val PLAYER_INFO_REMOVE = 4
private const val ALL_SECTIONS = 0xFFFF
private const val DISPLAY_SLOTS = 19
private const val MAP_SIZE = 128

internal class Titles(val title: String, val subtitle: String, val time: Int, val fadeIn: Int, val duration: Int, val fadeOut: Int)

internal class LegacyWorld(
	val world: SavedWorld,
	val bossHealth: Float,
	val bossTimer: Int,
	val bossName: String?,
	val bossSky: Boolean,
	val titles: Titles,
) : CapturedWorld

object WorldCapture {
	private val spawns = Int2ObjectOpenHashMap<ByteArray>()
	private val playerInfoId by lazy { NetworkProtocol.PLAY.getPacketId(PacketFlow.CLIENTBOUND, PlayerInfoS2CPacket()) }
	private val chunkId by lazy { NetworkProtocol.PLAY.getPacketId(PacketFlow.CLIENTBOUND, WorldChunkS2CPacket()) }
	private val chunksId by lazy { NetworkProtocol.PLAY.getPacketId(PacketFlow.CLIENTBOUND, WorldChunksS2CPacket()) }

	fun onSpawn(payload: ByteArray) {
		val buffer = PacketByteBuf(Unpooled.wrappedBuffer(payload))
		buffer.readVarInt()
		val id = buffer.readVarInt()
		synchronized(this) { spawns.put(id, payload) }
	}

	private val maps = IntOpenHashSet()

	fun onMap(payload: ByteArray) {
		val buffer = PacketByteBuf(Unpooled.wrappedBuffer(payload))
		buffer.readVarInt()
		val id = buffer.readVarInt()
		synchronized(this) { maps.add(id) }
	}

	@Synchronized
	fun reset() {
		spawns.clear()
		maps.clear()
	}

	internal fun encode(legacy: LegacyWorld): ByteArray {
		val bytes = ByteArrayOutputStream()
		DataOutputStream(bytes).use { out ->
			out.writeSavedWorld(legacy.world)
			out.writeFloat(legacy.bossHealth)
			out.writeInt(legacy.bossTimer)
			out.writeBoolean(legacy.bossName != null)
			legacy.bossName?.let(out::writeUTF)
			out.writeBoolean(legacy.bossSky)
			with(legacy.titles) {
				out.writeUTF(title)
				out.writeUTF(subtitle)
				for (value in intArrayOf(time, fadeIn, duration, fadeOut)) out.writeInt(value)
			}
		}
		return bytes.toByteArray()
	}

	internal fun decode(bytes: ByteArray): LegacyWorld = DataInputStream(bytes.inputStream()).use { input ->
		LegacyWorld(
			input.readSavedWorld(),
			input.readFloat(),
			input.readInt(),
			if (input.readBoolean()) input.readUTF() else null,
			input.readBoolean(),
			Titles(input.readUTF(), input.readUTF(), input.readInt(), input.readInt(), input.readInt(), input.readInt()),
		)
	}

	@Synchronized
	internal fun capture(previousWorld: LegacyWorld?): LegacyWorld? {
		val previous = previousWorld?.world
		val mc = Minecraft.getInstance()
		val level = mc.world ?: return null
		val player = mc.player ?: return null
		val handler = mc.networkHandler ?: return null

		val chunks = HashMap<Long, SavedChunk>()
		for (chunk in loadedChunks()) {
			val bytes = encode(WorldChunkS2CPacket(chunk, true, ALL_SECTIONS))
			val pos = key(chunk)
			val old = previous?.chunks?.get(pos)
			chunks[pos] = if (old != null && old.matches(bytes)) old else SavedChunk(hashOf(bytes), bytes.size, deflate(bytes))
		}

		val frames = ArrayList<ByteArray>()
		fun add(packet: Packet<*>) {
			frames += encode(packet)
		}

		val entities = level.entities.filter { it !== player && !it.removed && spawns.containsKey(it.networkId) }
		val infos = handler.onlinePlayers.toList()
		val ids = infos.map { it.profile.id }.toSet()
		val npcs = entities.filterIsInstance<PlayerEntity>().map { it.gameProfile }.filter { it.id !in ids }
		if (infos.isNotEmpty() || npcs.isNotEmpty()) frames += playerInfo(PLAYER_INFO_ADD) { buffer ->
			buffer.writeVarInt(infos.size + npcs.size)
			fun write(profile: GameProfile, gameMode: Int, ping: Int, name: Text?) {
				buffer.writeUuid(profile.id)
				buffer.writeString(profile.name)
				buffer.writeVarInt(profile.properties.size())
				for (property in profile.properties.values()) {
					buffer.writeString(property.name)
					buffer.writeString(property.value)
					buffer.writeBoolean(property.hasSignature())
					if (property.hasSignature()) buffer.writeString(property.signature)
				}
				buffer.writeVarInt(gameMode)
				buffer.writeVarInt(ping)
				buffer.writeBoolean(name != null)
				if (name != null) buffer.writeText(name)
			}
			for (info in infos) write(info.profile, info.gameMode.id, info.ping, info.displayName)
			for (profile in npcs) write(profile, 0, 0, null)
		}

		for (entity in entities) {
			frames += spawns.get(entity.networkId)
			add(EntityTeleportS2CPacket(entity.networkId, entity.lastKnownX, entity.lastKnownY, entity.lastKnownZ, angle(entity.yaw), angle(entity.pitch), entity.onGround))
			add(EntityVelocityS2CPacket(entity))
			if (entity is LivingEntity) add(EntityHeadAnglesS2CPacket(entity, angle(entity.headYaw)))
		}
		for (entity in level.globalEntities) spawns.get(entity.networkId)?.let { frames += it }
		for (entity in entities + player) {
			add(EntityDataS2CPacket(entity.networkId, entity.syncedData, true))
			if (entity is LivingEntity) {
				if (entity !== player) for (slot in 0..4) entity.getEquipment(slot)?.let { add(EntityEquipmentS2CPacket(entity.networkId, slot, it.copy())) }
				val attributes = entity.attributes.all
				if (attributes.isNotEmpty()) add(EntityAttributesS2CPacket(entity.networkId, attributes))
			}
		}
		for (entity in entities + player) {
			entity.vehicle?.let { add(AttachEntityS2CPacket(0, entity, it)) }
			if (entity is MobEntity) entity.leashHolder?.let { add(AttachEntityS2CPacket(1, entity, it)) }
		}
		for (effect in player.statusEffects) add(EntityStatusEffectS2CPacket(player.networkId, effect))

		val scoreboard = level.scoreboard
		for (objective in scoreboard.objectives) {
			add(ScoreboardObjectiveS2CPacket(objective, 0))
			for (score in scoreboard.getScores(objective)) add(ScoreboardScoreS2CPacket(score))
		}
		for (slot in 0 until DISPLAY_SLOTS) scoreboard.getDisplayObjective(slot)?.let { add(ScoreboardDisplayS2CPacket(slot, it)) }
		for (team in scoreboard.teams) add(TeamS2CPacket(team, 0))

		add(WorldBorderS2CPacket(level.worldBorder, WorldBorderS2CPacket.Type.INITIALIZE))
		mc.interactionManager?.let { add(GameEventS2CPacket(3, it.gameMode.id.toFloat())) }
		val rain = level.getRain(1f)
		add(GameEventS2CPacket(if (rain > 0f) 1 else 2, 0f))
		add(GameEventS2CPacket(7, rain))
		add(GameEventS2CPacket(8, level.getThunder(1f)))
		for (chunk in loadedChunks()) for (blockEntity in chunk.blockEntities.values) blockEntity.createUpdatePacket()?.let(::add)
		for (id in maps) FilledMapItem.getMapData(id, level)?.let { add(MapDataS2CPacket(id, it.scale, it.decorations.values, it.colors, 0, 0, MAP_SIZE, MAP_SIZE)) }

		val gui = mc.gui as Mixin_GameGui_Checkpoint
		val titles = Titles(
			gui.`keyframe$getTitle`().orEmpty(), gui.`keyframe$getSubtitle`().orEmpty(), gui.`keyframe$getTitleTime`(),
			gui.`keyframe$getTitleFadeInTime`(), gui.`keyframe$getTitleDuration`(), gui.`keyframe$getTitleFadeOutTime`(),
		)
		val world = SavedWorld(ids, chunks, frames)
		return LegacyWorld(world, BossBar.health, BossBar.timer, BossBar.name, BossBar.modifiesSkyColor, titles)
	}

	internal fun restore(legacy: LegacyWorld): List<ByteArray>? {
		val world = legacy.world
		val mc = Minecraft.getInstance()
		val handler = mc.networkHandler ?: return null
		val frames = ArrayList<ByteArray>()
		val gone = handler.onlinePlayers.map { it.profile.id }.filter { it !in world.players }
		if (gone.isNotEmpty()) frames += playerInfo(PLAYER_INFO_REMOVE) { buffer ->
			buffer.writeVarInt(gone.size)
			gone.forEach { uuid: UUID -> buffer.writeUuid(uuid) }
		}
		val loaded = HashSet<Long>()
		for (chunk in loadedChunks()) {
			val pos = key(chunk)
			loaded += pos
			val saved = world.chunks[pos]
			when {
				saved == null -> frames += encode(WorldChunkS2CPacket(chunk, true, 0))
				!saved.matches(encode(WorldChunkS2CPacket(chunk, true, ALL_SECTIONS))) -> {
					frames += encode(WorldChunkS2CPacket(chunk, true, 0))
					frames += loadable(saved.inflate())
				}
			}
		}
		for ((pos, saved) in world.chunks) if (pos !in loaded) frames += loadable(saved.inflate())
		frames += world.frames
		BossBar.health = legacy.bossHealth
		BossBar.timer = legacy.bossTimer
		BossBar.name = legacy.bossName
		BossBar.modifiesSkyColor = legacy.bossSky
		val gui = mc.gui as Mixin_GameGui_Checkpoint
		with(legacy.titles) {
			gui.`keyframe$setTitle`(title)
			gui.`keyframe$setSubtitle`(subtitle)
			gui.`keyframe$setTitleTime`(time)
			gui.`keyframe$setTitleFadeInTime`(fadeIn)
			gui.`keyframe$setTitleDuration`(duration)
			gui.`keyframe$setTitleFadeOutTime`(fadeOut)
		}
		return frames
	}

	internal fun restored(legacy: LegacyWorld) {
		val mc = Minecraft.getInstance()
		val handler = mc.networkHandler ?: return
		val npcs = mc.world?.players?.filterIsInstance<ClientPlayerEntity>()?.filter { it.gameProfile.id !in legacy.world.players }.orEmpty()
		if (npcs.isEmpty()) return
		npcs.forEach { it.hasInfo() }
		val ids = npcs.map { it.gameProfile.id }.toSet()
		handler.onlinePlayers.removeIf { it.profile.id in ids }
	}

	private fun loadable(bytes: ByteArray): ByteArray {
		val input = PacketByteBuf(Unpooled.wrappedBuffer(bytes))
		if (input.readVarInt() != chunkId) return bytes
		val packet = WorldChunkS2CPacket().apply { read(input) }
		if (!packet.isFull || packet.sections != 0) return bytes
		val buffer = PacketByteBuf(Unpooled.buffer())
		buffer.writeVarInt(chunksId)
		buffer.writeBoolean(true)
		buffer.writeVarInt(1)
		buffer.writeInt(packet.chunkX)
		buffer.writeInt(packet.chunkZ)
		buffer.writeShort(0)
		buffer.writeBytes(packet.chunkData)
		return bytes(buffer)
	}

	private fun angle(degrees: Float) = (degrees * 256f / 360f).toInt().toByte()

	private fun key(chunk: WorldChunk) = (chunk.chunkX.toLong() shl 32) or (chunk.chunkZ.toLong() and 0xFFFFFFFFL)

	private fun loadedChunks(): List<WorldChunk> {
		val level = Minecraft.getInstance().world ?: return emptyList()
		return (level.chunkSource as Mixin_ClientChunkCache_Rewind).`keyframe$getChunks`().toList()
	}

	private fun playerInfo(action: Int, body: (PacketByteBuf) -> Unit): ByteArray {
		val buffer = PacketByteBuf(Unpooled.buffer())
		buffer.writeVarInt(playerInfoId)
		buffer.writeVarInt(action)
		body(buffer)
		return bytes(buffer)
	}

	private fun encode(packet: Packet<*>): ByteArray {
		val buffer = PacketByteBuf(Unpooled.buffer())
		buffer.writeVarInt(NetworkProtocol.PLAY.getPacketId(PacketFlow.CLIENTBOUND, packet))
		packet.write(buffer)
		return bytes(buffer)
	}

	private fun bytes(buffer: PacketByteBuf): ByteArray {
		val out = ByteArray(buffer.readableBytes())
		buffer.readBytes(out)
		buffer.release()
		return out
	}
}
