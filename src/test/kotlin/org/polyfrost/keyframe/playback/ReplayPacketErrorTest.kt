package org.polyfrost.keyframe.playback

import io.netty.channel.ChannelHandlerContext
import io.netty.channel.ChannelInboundHandlerAdapter
import io.netty.channel.ChannelOutboundHandlerAdapter
import io.netty.channel.ChannelPromise
import io.netty.channel.embedded.EmbeddedChannel
import io.netty.util.ReferenceCountUtil
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.player.LocalPlayer
import net.minecraft.network.Connection
//? if >1.8.9 {
import com.mojang.authlib.GameProfile
import io.netty.buffer.ByteBuf
import net.minecraft.SharedConstants
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl
import net.minecraft.client.multiplayer.CommonListenerCookie
import net.minecraft.server.Bootstrap
//? if >=1.21.11 {
import net.minecraft.client.gui.screens.dialog.DialogConnectionAccess
import net.minecraft.client.multiplayer.LevelLoadTracker
import net.minecraft.network.PacketProcessor
//?}
//? if >=26.4
import net.minecraft.commands.SuggestionBox
import net.minecraft.client.telemetry.TelemetryEventSender
import net.minecraft.client.telemetry.WorldSessionTelemetryManager
import net.minecraft.core.RegistryAccess
import net.minecraft.network.ConnectionProtocol
import net.minecraft.network.ProtocolInfo
import net.minecraft.network.UnconfiguredPipelineHandler
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.BundlerInfo
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.PacketFlow
import net.minecraft.network.protocol.PacketType
import net.minecraft.network.protocol.common.ClientCommonPacketListener
import net.minecraft.network.protocol.common.ClientboundUpdateTagsPacket
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.server.ServerLinks
import net.minecraft.world.flag.FeatureFlags
import net.minecraft.world.scores.DisplaySlot
import net.minecraft.world.scores.ScoreHolder
import net.minecraft.world.scores.Scoreboard
import net.minecraft.world.scores.criteria.ObjectiveCriteria
//?} else {
/*import net.minecraft.network.PacketFlow
import net.minecraft.scoreboard.criterion.ScoreboardCriterion
import net.minecraft.world.scores.Scoreboard
*///?}
import org.polyfrost.keyframe.recording.Clip
import org.polyfrost.keyframe.recording.ReplayFile
import org.polyfrost.keyframe.recording.ReplayHeader
import org.polyfrost.keyframe.recording.ReplayReader
import org.polyfrost.keyframe.recording.ReplayWriter
import java.nio.file.Path
import java.util.BitSet
import java.util.UUID
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

//? if >1.8.9 {
// ClientCommonPacketListenerImpl does not dereference its Minecraft parameter during construction or onPacketError.
@Suppress("UNCHECKED_CAST")
private fun <T> nullRef(): T = null as T
//?}

class ReplayPacketErrorTest {
	init {
		//? if >1.8.9 {
		SharedConstants.tryDetectVersion()
		Bootstrap.bootStrap()
		//?}
	}

	private val dir = createTempDirectory("keyframe-packet-error-test")
	private var fileIndex = 0

	@AfterTest
	@OptIn(ExperimentalPathApi::class)
	fun cleanUp() {
		Keyframe.session = null
		dir.deleteRecursively()
	}

	private fun writeTestReplay(protocol: Int = 775): Pair<Path, ReplayHeader> {
		val header = ReplayHeader(protocol, "26.2", UUID(1, 2), "Alex", false, "Server")
		val path = dir.resolve("test-${fileIndex++}.pbrm")
		ReplayWriter(path, header).use { writer ->
			writer.write(ReplayFile.PLAY_FRAME, 1, byteArrayOf(1))
			writer.write(ReplayFile.PLAY_FRAME, 1, byteArrayOf(2))
			writer.write(ReplayFile.PLAY_FRAME, 1, byteArrayOf(3))
			writer.write(ReplayFile.PLAY_FRAME, 2, byteArrayOf(4))
		}
		return path to header
	}

	@Test
	fun advanceRecordsStopsImmediatelyWhenChannelClosesMidTick() {
		val (path, header) = writeTestReplay()
		val seen = mutableListOf<Int>()
		val channel = EmbeddedChannel(object : ChannelInboundHandlerAdapter() {
			override fun channelRead(ctx: ChannelHandlerContext, msg: Any) {
				val id = msg as Int
				seen += id
				if (id == 1) ctx.close()
			}
		})
		val connection = Connection(PacketFlow.CLIENTBOUND)
		val core = object : KeyframeCore() {
			override val blockedConfig: BitSet? = null
			override val blockedPlay = BitSet()
			override val loginPlay = BitSet()
			override val worldChangePlay = BitSet()
			override val noisyPlay = BitSet()
			override val chatPlay = BitSet()
			override fun openChannel(header: ReplayHeader) = channel to connection
			override fun frame(payload: ByteArray, skips: (Int) -> Boolean): Any = payload[0].toInt()
			override fun clearWorld(level: ClientLevel, player: LocalPlayer) {}
			override fun scaleTicks(session: Session, rate: Float) {}
		}
		ReplayReader(path, header.protocol).use { reader ->
			val session = KeyframeCore.Session(path, reader, channel, connection, Clip(1, 5), null, false, emptyList(), emptyList())
			core.session = session
			core.advanceRecords(session)
			assertFalse(channel.isOpen)
			assertEquals(listOf(1), seen)
			core.advanceRecords(session)
			assertEquals(listOf(1), seen)
		}
	}

	//? if >1.8.9 {
	private val failingType = PacketType<Packet<ClientCommonPacketListener>>(PacketFlow.CLIENTBOUND, Identifier.fromNamespaceAndPath("keyframe", "test_fail"))

	private fun failingPacket(error: () -> Throwable) = object : Packet<ClientCommonPacketListener> {
		override fun type() = failingType
		override fun handle(listener: ClientCommonPacketListener) = throw error()
	}

	private fun testCookie(header: ReplayHeader) = CommonListenerCookie(
		//? if >=1.21.11
		LevelLoadTracker(),
		GameProfile(header.uuid, header.name),
		//? if >=26.2 {
		WorldSessionTelemetryManager(TelemetryEventSender.DISABLED, false, null, null, UUID.randomUUID()),
		//?} else
		//WorldSessionTelemetryManager(TelemetryEventSender.DISABLED, false, null, null),
		RegistryAccess.EMPTY,
		FeatureFlags.DEFAULT_FLAGS,
		null,
		null,
		null,
		mapOf(),
		null,
		//? if >=1.21.11 {
		mapOf(),
		ServerLinks.EMPTY,
		hashMapOf(),
		false,
		//? if >=26.4
		SuggestionBox.EMPTY,
		//?} else {
		/*false,
		mapOf(),
		ServerLinks.EMPTY,
		*///?}
	)

	private class TestCommonListener(connection: Connection, cookie: CommonListenerCookie) :
		ClientCommonPacketListenerImpl(nullRef<Minecraft>(), connection, cookie) {
		override fun protocol() = ConnectionProtocol.CONFIGURATION
		override fun isAcceptingMessages() = connection.isConnected
		override fun handleCustomPayload(payload: CustomPacketPayload) {}
		override fun handleUpdateTags(packet: ClientboundUpdateTagsPacket) {}
		//? if >=1.21.11
		override fun createDialogAccess(): DialogConnectionAccess = error("unused")
	}

	private val testProtocol = object : ProtocolInfo<ClientCommonPacketListener> {
		override fun id() = ConnectionProtocol.CONFIGURATION
		override fun flow() = PacketFlow.CLIENTBOUND
		override fun codec(): StreamCodec<ByteBuf, Packet<in ClientCommonPacketListener>> = StreamCodec.of(
			{ _, _ -> error("unused") },
			{ error("unused") },
		)
		override fun bundlerInfo(): BundlerInfo? = null
	}

	private fun openTestConnection(header: ReplayHeader): Triple<EmbeddedChannel, Connection, ClientCommonPacketListenerImpl> {
		val channel = EmbeddedChannel(false, false)
		val connection = Connection(PacketFlow.CLIENTBOUND)
		val pipeline = channel.pipeline()
		Connection.configureInMemoryPipeline(pipeline, PacketFlow.CLIENTBOUND)
		connection.configurePacketHandler(pipeline)
		pipeline.addBefore("packet_handler", "test_entry", ChannelInboundHandlerAdapter())
		pipeline.addAfter("hackfix", "test_outbound_dropper", object : ChannelOutboundHandlerAdapter() {
			override fun write(ctx: ChannelHandlerContext, msg: Any, promise: ChannelPromise) {
				if (msg is UnconfiguredPipelineHandler.InboundConfigurationTask) {
					ctx.write(msg, promise)
				} else {
					ReferenceCountUtil.release(msg)
					promise.setSuccess()
				}
			}
		})
		channel.register()
		val listener = TestCommonListener(connection, testCookie(header))
		connection.setupInboundProtocol(testProtocol, listener)
		return Triple(channel, connection, listener)
	}

	private fun withReplayActive(channel: EmbeddedChannel, connection: Connection, block: () -> Unit) {
		val (path, header) = writeTestReplay()
		ReplayReader(path, header.protocol).use { reader ->
			Keyframe.session = KeyframeCore.Session(path, reader, channel, connection, Clip(1, 5), null, false, emptyList(), emptyList())
			try {
				block()
			} finally {
				Keyframe.session = null
			}
		}
	}

	@Test
	fun connectionKeepsReplayChannelOpenOnPacketExceptionsAndClassCast() {
		val (_, header) = writeTestReplay()
		val (channel, connection, _) = openTestConnection(header)
		try {
			withReplayActive(channel, connection) {
				channel.pipeline().context("test_entry").fireChannelRead(
					failingPacket { IllegalArgumentException("An objective with the name 'fb-2630a9cb' already exists!") },
				)
				assertTrue(channel.isOpen)
				assertTrue(connection.isConnected)

				channel.pipeline().context("test_entry").fireChannelRead(
					failingPacket { ClassCastException("Invalid replayed packet cast") },
				)
				assertTrue(channel.isOpen)
				assertTrue(connection.isConnected)
			}
		} finally {
			channel.close()
		}

		val (liveChannel, liveConnection, _) = openTestConnection(header)
		try {
			liveChannel.pipeline().context("test_entry").fireChannelRead(
				failingPacket { ClassCastException("Invalid live packet cast") },
			)
			assertFalse(liveChannel.isOpen)
			assertFalse(liveConnection.isConnected)
		} finally {
			liveChannel.close()
		}
	}

	@Test
	fun onPacketErrorDoesNotDisconnectActiveReplay() {
		val (_, header) = writeTestReplay()
		val (channel, connection, listener) = openTestConnection(header)
		val packet = failingPacket { IllegalArgumentException("An objective with the name 'fb-2630a9cb' already exists!") }
		try {
			withReplayActive(channel, connection) {
				listener.onPacketError(packet, IllegalArgumentException("An objective with the name 'fb-2630a9cb' already exists!"))
				assertTrue(channel.isOpen)
				assertTrue(connection.isConnected)

				//? if >=1.21.11 {
				val processor = PacketProcessor(Thread.currentThread())
				processor.scheduleIfPossible(listener, packet)
				processor.processQueuedPackets()
				assertTrue(channel.isOpen)
				assertTrue(connection.isConnected)
				//?}
			}
		} finally {
			channel.close()
		}
	}

	@Test
	fun duplicateScoreboardObjectiveIsReplacedOnlyDuringReplay() {
		val (_, header) = writeTestReplay()
		val (channel, connection, _) = openTestConnection(header)
		val scoreboard = Scoreboard()
		try {
			val original = scoreboard.addObjective(
				"fb-2630a9cb",
				ObjectiveCriteria.DUMMY,
				Component.literal("Old Title"),
				ObjectiveCriteria.RenderType.INTEGER,
				false,
				null,
			)
			scoreboard.setDisplayObjective(DisplaySlot.SIDEBAR, original)
			scoreboard.getOrCreatePlayerScore(ScoreHolder.forNameOnly("stale_line"), original).set(1)

			// Outside replay, duplicate objective must still fail as in vanilla.
			Keyframe.clearExistingObjective(scoreboard, "fb-2630a9cb")
			assertFailsWith<IllegalArgumentException> {
				scoreboard.addObjective(
					"fb-2630a9cb",
					ObjectiveCriteria.DUMMY,
					Component.literal("Duplicate"),
					ObjectiveCriteria.RenderType.INTEGER,
					false,
					null,
				)
			}

			// During replay, duplicate objective cleanly replaces the existing one and clears stale state.
			withReplayActive(channel, connection) {
				Keyframe.clearExistingObjective(scoreboard, "fb-2630a9cb")
				val replacement = scoreboard.addObjective(
					"fb-2630a9cb",
					ObjectiveCriteria.DUMMY,
					Component.literal("Updated Title"),
					ObjectiveCriteria.RenderType.INTEGER,
					false,
					null,
				)
				assertEquals("Updated Title", replacement.displayName.string)
				assertNull(scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR))
				assertTrue(scoreboard.listPlayerScores(replacement).isEmpty())
				assertNotNull(scoreboard.getObjective("fb-2630a9cb"))
			}
		} finally {
			channel.close()
		}
	}
	//?} else {
	/*@Test
	fun duplicateScoreboardObjectiveAndTeamAreReplacedOnlyDuringReplay() {
		val (path, header) = writeTestReplay()
		val channel = EmbeddedChannel(ChannelInboundHandlerAdapter())
		val connection = Connection(PacketFlow.CLIENTBOUND)
		val scoreboard = Scoreboard()
		try {
			scoreboard.createObjective("fb-2630a9cb", ScoreboardCriterion.DUMMY)
			scoreboard.addTeam("red")

			Keyframe.clearExistingObjective(scoreboard, "fb-2630a9cb")
			assertFailsWith<IllegalArgumentException> { scoreboard.createObjective("fb-2630a9cb", ScoreboardCriterion.DUMMY) }
			Keyframe.clearExistingTeam(scoreboard, "red")
			assertFailsWith<IllegalArgumentException> { scoreboard.addTeam("red") }

			ReplayReader(path, header.protocol).use { reader ->
				Keyframe.session = KeyframeCore.Session(path, reader, channel, connection, Clip(1, 5), null, false, emptyList(), emptyList())
				Keyframe.clearExistingObjective(scoreboard, "fb-2630a9cb")
				assertNotNull(scoreboard.createObjective("fb-2630a9cb", ScoreboardCriterion.DUMMY))
				Keyframe.clearExistingTeam(scoreboard, "red")
				assertNotNull(scoreboard.addTeam("red"))
			}
		} finally {
			Keyframe.session = null
			channel.close()
		}
	}
	*///?}
}
