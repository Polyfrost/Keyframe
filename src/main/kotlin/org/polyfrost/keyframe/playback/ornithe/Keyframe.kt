package org.polyfrost.keyframe.playback

import com.mojang.authlib.GameProfile
import io.netty.buffer.Unpooled
import io.netty.channel.Channel
import io.netty.channel.ChannelHandlerContext
import io.netty.channel.ChannelInitializer
import io.netty.channel.ChannelOutboundHandlerAdapter
import io.netty.channel.ChannelPromise
import io.netty.channel.embedded.EmbeddedChannel
import io.netty.util.ReferenceCountUtil
import net.minecraft.client.Minecraft
import net.minecraft.client.network.handler.ClientPlayNetworkHandler
import net.minecraft.client.options.ServerListEntry
import net.minecraft.network.Connection
import net.minecraft.network.NetworkProtocol
import net.minecraft.network.PacketByteBuf
import net.minecraft.network.PacketFlow
import net.minecraft.network.packet.Packet
import net.minecraft.network.packet.s2c.play.AddEntityS2CPacket
import net.minecraft.network.packet.s2c.play.AddExperienceOrbS2CPacket
import net.minecraft.network.packet.s2c.play.AddGlobalEntityS2CPacket
import net.minecraft.network.packet.s2c.play.MapDataS2CPacket
import net.minecraft.network.packet.s2c.play.AddMobS2CPacket
import net.minecraft.network.packet.s2c.play.AddPaintingS2CPacket
import net.minecraft.network.packet.s2c.play.AddPlayerS2CPacket
import net.minecraft.network.packet.s2c.play.DifficultyS2CPacket
import net.minecraft.network.packet.s2c.play.PlayerAbilitiesS2CPacket
import net.minecraft.network.packet.s2c.play.PlayerHealthS2CPacket
import net.minecraft.network.packet.s2c.play.PlayerXpS2CPacket
import net.minecraft.network.packet.s2c.play.SpawnPointS2CPacket
import net.minecraft.network.packet.s2c.play.TabListS2CPacket
import net.minecraft.network.packet.s2c.play.WorldTimeS2CPacket
import net.minecraft.network.packet.s2c.play.DisconnectS2CPacket
import net.minecraft.network.packet.s2c.play.LoginS2CPacket
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket
import net.minecraft.network.packet.s2c.play.ResourcePackS2CPacket
import net.minecraft.network.packet.s2c.play.ChatMessageS2CPacket
import net.minecraft.network.packet.s2c.play.CompressionThresholdS2CPacket
import net.minecraft.network.packet.s2c.play.SoundEventS2CPacket
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket
import net.minecraft.client.gui.ChatMessage
import net.minecraft.text.Text
import org.polyfrost.keyframe.compat.*
import org.polyfrost.keyframe.mixin.ornithe.Mixin_ChatGui_Chat
import org.polyfrost.keyframe.mixin.ornithe.Mixin_ClientChunkCache_Rewind
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import org.polyfrost.keyframe.recording.Recorder
import org.polyfrost.keyframe.recording.ReplayHeader
import java.nio.ByteBuffer
import java.util.BitSet

private const val MAX_PACKET_ID = 256

object Keyframe : KeyframeCore() {
	override val blockedConfig: BitSet? = null
	override val blockedPlay by lazy {
		playIds { it is ResourcePackS2CPacket || it is DisconnectS2CPacket || it is CompressionThresholdS2CPacket }
	}
	override val loginPlay by lazy { playIds { it is LoginS2CPacket } }
	override val worldChangePlay by lazy { playIds { it is PlayerRespawnS2CPacket } }
	override val noisyPlay by lazy { playIds { it is SoundEventS2CPacket || it is ParticleS2CPacket || it is WorldEventS2CPacket } }
	override val chatPlay by lazy { playIds { it is ChatMessageS2CPacket } }
	override val latestPlay by lazy {
		playIds {
			it is WorldTimeS2CPacket || it is PlayerHealthS2CPacket || it is PlayerXpS2CPacket || it is PlayerAbilitiesS2CPacket ||
				it is TabListS2CPacket || it is SpawnPointS2CPacket || it is DifficultyS2CPacket
		}
	}
	private val spawnPlay by lazy {
		playIds {
			it is AddEntityS2CPacket || it is AddMobS2CPacket || it is AddPlayerS2CPacket ||
			it is AddPaintingS2CPacket || it is AddExperienceOrbS2CPacket || it is AddGlobalEntityS2CPacket
		}
	}
	private val mapPlay by lazy { playIds { it is MapDataS2CPacket } }
	private var keepChunks = false

	override fun captureWorld(channel: EmbeddedChannel, previous: CapturedWorld?): CapturedWorld? = WorldCapture.capture(previous as LegacyWorld?)

	override fun restoreWorld(channel: EmbeddedChannel, world: CapturedWorld): List<ByteArray>? =
		WorldCapture.restore(world as LegacyWorld)?.also { keepChunks = true }

	override fun restored(world: CapturedWorld) = WorldCapture.restored(world as LegacyWorld)

	override fun captureLive(previous: CapturedWorld?): CapturedWorld? = WorldCapture.capture(previous as LegacyWorld?)

	override fun worldKey(): String? = Minecraft.getInstance().world?.dimension?.id?.toString()

	override fun encodeWorld(world: CapturedWorld): ByteArray = WorldCapture.encode(world as LegacyWorld)

	override fun decodeWorld(bytes: ByteArray): CapturedWorld = WorldCapture.decode(bytes)

	override fun observeRecorded(payload: ByteArray, id: Int) {
		if (spawnPlay[id]) WorldCapture.onSpawn(payload)
		if (mapPlay[id]) WorldCapture.onMap(payload)
	}

	override fun openChannel(header: ReplayHeader): Pair<EmbeddedChannel, Connection> {
		val connection = Connection(PacketFlow.CLIENTBOUND)
		val channel = EmbeddedChannel(object : ChannelInitializer<Channel>() {
			override fun initChannel(channel: Channel) {
				channel.pipeline().addLast("packet_handler", connection).addLast(OutboundDropper())
			}
		})
		Minecraft.getInstance().setCurrentServerEntry(ServerListEntry("Keyframe", "", false))
		connection.setProtocol(NetworkProtocol.PLAY)
		connection.setListener(ClientPlayNetworkHandler(Minecraft.getInstance(), null, connection, GameProfile(header.uuid, header.name)))
		return channel to connection
	}

	override fun frame(payload: ByteArray, skips: (Int) -> Boolean): Any? {
		val frame = PacketByteBuf(Unpooled.wrappedBuffer(payload))
		val id = frame.readVarInt()
		if (skips(id)) return null
		if (spawnPlay[id]) WorldCapture.onSpawn(payload)
		if (mapPlay[id]) WorldCapture.onMap(payload)
		val packet = NetworkProtocol.PLAY.createPacket(PacketFlow.CLIENTBOUND, id) ?: error("Unknown packet $id")
		packet.read(frame)
		return packet
	}

	override fun clearWorld(level: ClientLevel, player: LocalPlayer) {
		level.entities.toList().filter { it !== player }.forEach { level.removeEntity(it.networkId) }
		level.globalEntities.clear()
		if (player.inChunk) level.getChunkAt(player.chunkX, player.chunkZ).removeEntity(player)
		player.inChunk = false
		if (!keepChunks) (level.chunkSource as Mixin_ClientChunkCache_Rewind).`keyframe$getChunks`().toList().forEach { level.updateChunk(it.chunkX, it.chunkZ, false) }
		keepChunks = false
		player.inventory.clear()
		val scoreboard = level.scoreboard
		scoreboard.objectives.toList().forEach(scoreboard::removeObjective)
		scoreboard.teams.toList().forEach(scoreboard::removeTeam)
		player.clearStatusEffects()
		LocalEvents.clearPredictions()
		val gui = Minecraft.getInstance().gui
		gui.resetPlayerTabOverlay()
		gui.chat.clear()
	}

	override fun playRate(session: KeyframeCore.Session) = session.clipSpeed

	override fun started() {
		WorldCapture.reset()
		ArgentumCompat.forceUnbatchedFont(true)
		Minecraft.getInstance().gui.chat.clear()
	}

	override fun stopped() {
		ArgentumCompat.forceUnbatchedFont(false)
		Minecraft.getInstance().resourcePacks.removeServerPack()
		Minecraft.getInstance().gui.chat.clear()
		Minecraft.getInstance().setCurrentServerEntry(null)
	}

	override fun ticked(tick: Int) = LocalEvents.releaseHeldBlocks()

	override fun sampleChatHistory(): ByteArray? {
		val gui = Minecraft.getInstance().gui
		val messages = (gui.chat as Mixin_ChatGui_Chat).`keyframe$getMessages`().toList()
		if (messages.isEmpty()) return null
		val bytes = ByteArrayOutputStream()
		DataOutputStream(bytes).use { out ->
			out.writeInt(messages.size)
			for (message in messages) {
				val json = Text.Serializer.toJson(message.text).toByteArray(Charsets.UTF_8)
				out.writeInt(gui.ticks - message.timeOfCreation)
				out.writeInt(message.id)
				out.writeInt(json.size)
				out.write(json)
			}
		}
		return bytes.toByteArray()
	}

	private var serverChat = false

	fun addServerChat(add: Runnable) {
		serverChat = true
		try {
			add.run()
		} finally {
			serverChat = false
		}
	}

	fun acceptsChat(text: Text, id: Int): Boolean {
		if (serverChat) return true
		if (active) return false
		if (Recorder.writing) {
			Recorder.writeChatLine(ByteBuffer.allocate(Int.SIZE_BYTES).putInt(id).array() + Text.Serializer.toJson(text).toByteArray(Charsets.UTF_8))
		}
		return true
	}

	override fun onChatLine(payload: ByteArray) {
		val json = String(payload, Int.SIZE_BYTES, payload.size - Int.SIZE_BYTES, Charsets.UTF_8)
		val text = runCatching { Text.Serializer.fromJson(json) }.getOrNull() ?: return
		addServerChat { Minecraft.getInstance().gui.chat.addMessage(text, ByteBuffer.wrap(payload).int) }
	}

	override fun onChatHistory(payload: ByteArray) {
		val gui = Minecraft.getInstance().gui
		val messages = (gui.chat as Mixin_ChatGui_Chat).`keyframe$getMessages`()
		DataInputStream(ByteArrayInputStream(payload)).use { input ->
			repeat(input.readInt()) {
				val age = input.readInt()
				val id = input.readInt()
				val json = String(input.readNBytes(input.readInt()), Charsets.UTF_8)
				runCatching { Text.Serializer.fromJson(json) }.getOrNull()?.let { messages.add(ChatMessage(gui.ticks - age, it, id)) }
			}
		}
		gui.chat.reset()
	}

	private fun playIds(match: (Packet<*>) -> Boolean): BitSet {
		val ids = BitSet()
		for (id in 0 until MAX_PACKET_ID) {
			val packet = NetworkProtocol.PLAY.createPacket(PacketFlow.CLIENTBOUND, id) ?: continue
			if (match(packet)) ids.set(id)
		}
		return ids
	}

	private class OutboundDropper : ChannelOutboundHandlerAdapter() {
		override fun write(ctx: ChannelHandlerContext, msg: Any, promise: ChannelPromise) {
			ReferenceCountUtil.release(msg)
			promise.setSuccess()
		}
	}
}
