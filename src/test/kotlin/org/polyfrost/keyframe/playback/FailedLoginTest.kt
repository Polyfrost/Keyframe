package org.polyfrost.keyframe.playback

import io.netty.channel.ChannelHandlerContext
import io.netty.channel.ChannelInboundHandlerAdapter
import io.netty.channel.embedded.EmbeddedChannel
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.player.LocalPlayer
import net.minecraft.network.Connection
//? if >1.8.9 {
import net.minecraft.network.protocol.PacketFlow
//?} else
//import net.minecraft.network.PacketFlow
import org.polyfrost.keyframe.recording.Clip
import org.polyfrost.keyframe.recording.ReplayFile
import org.polyfrost.keyframe.recording.ReplayHeader
import org.polyfrost.keyframe.recording.ReplayReader
import org.polyfrost.keyframe.recording.ReplayWriter
import java.util.BitSet
import java.util.UUID
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val LOGIN = 1
private const val OTHER = 2
private const val PROTOCOL = 775

class FailedLoginTest {
	private val dir = createTempDirectory("keyframe-failed-login")
	private val file = dir.resolve("replay.pbrm")

	@AfterTest
	@OptIn(ExperimentalPathApi::class)
	fun cleanUp() = dir.deleteRecursively()

	private class Core(private val failing: Int) : KeyframeCore() {
		val seen = ArrayList<Int>()
		val channel = EmbeddedChannel(object : ChannelInboundHandlerAdapter() {
			override fun channelRead(ctx: ChannelHandlerContext, msg: Any) {
				seen += msg as Int
				check(msg != failing) { "packet $msg failed" }
				if (msg == LOGIN) joined = true
			}
		})
		override var joined = false
		override val blockedConfig: BitSet? = null
		override val blockedPlay = BitSet()
		override val loginPlay = BitSet().apply { set(LOGIN) }
		override val worldChangePlay = BitSet()
		override val noisyPlay = BitSet()
		override val chatPlay = BitSet()
		override fun openChannel(header: ReplayHeader) = error("unused")
		override fun frame(payload: ByteArray, skips: (Int) -> Boolean): Any = payload[0].toInt()
		override fun clearWorld(level: ClientLevel, player: LocalPlayer) {}
		override fun scaleTicks(session: Session, rate: Float) {}
	}

	private fun play(failing: Int): Core {
		val header = ReplayHeader(PROTOCOL, "26.2", UUID(1, 2), "Alex", false, "Server")
		ReplayWriter(file, header).use { writer ->
			writer.write(ReplayFile.PLAY_FRAME, 1, byteArrayOf(LOGIN.toByte()))
			writer.write(ReplayFile.PLAY_FRAME, 2, byteArrayOf(OTHER.toByte()))
		}
		val core = Core(failing)
		ReplayReader(file, PROTOCOL).use { reader ->
			val session = KeyframeCore.Session(file, reader, core.channel, Connection(PacketFlow.CLIENTBOUND), Clip(1, 5), null, false, emptyList(), emptyList())
			core.session = session
			core.advanceRecords(session)
			if (core.channel.isOpen) core.advanceRecords(session)
		}
		return core
	}

	@Test
	fun failedLoginClosesTheReplay() {
		assertFalse(play(failing = LOGIN).channel.isOpen)
	}

	@Test
	fun laterPacketErrorKeepsTheReplayOpen() {
		val core = play(failing = OTHER)
		assertEquals(listOf(LOGIN, OTHER), core.seen)
		assertTrue(core.channel.isOpen)
	}
}
