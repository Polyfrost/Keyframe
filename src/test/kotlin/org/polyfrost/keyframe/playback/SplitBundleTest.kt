package org.polyfrost.keyframe.playback

//? if >=1.21.1 {
import io.netty.channel.embedded.EmbeddedChannel
import net.minecraft.network.PacketBundlePacker
import net.minecraft.network.protocol.BundlerInfo
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundBundleDelimiterPacket
import net.minecraft.network.protocol.game.ClientboundBundlePacket
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket
import net.minecraft.network.protocol.game.GamePacketTypes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SplitBundleTest {
	private val delimiter = ClientboundBundleDelimiterPacket()
	private val info = BundlerInfo.createForPacket<ClientGamePacketListener, ClientboundBundlePacket>(GamePacketTypes.CLIENTBOUND_BUNDLE, ::ClientboundBundlePacket, delimiter)
	private val channel = EmbeddedChannel().apply { pipeline().addLast("bundler", PacketBundlePacker(info)) }

	private fun packet(id: Int) = ClientboundContainerClosePacket(id)

	private fun feed(vararg packets: Packet<*>): List<Any> {
		packets.forEach { channel.writeInbound(it) }
		return generateSequence { channel.readInbound<Any>() }.map { if (it is ClientboundBundlePacket) it.subPackets().toList() else it }.toList()
	}

	@Test
	fun `a seek inside a bundle does not swap later delimiters`() {
		val stale = packet(1)
		val restored = packet(2)
		val bundled = packet(3)
		val after = packet(4)
		assertEquals(emptyList(), feed(delimiter, stale))
		assertTrue(Keyframe.inBundle(channel))
		Keyframe.dropBundle(channel)
		assertFalse(Keyframe.inBundle(channel))
		assertEquals(listOf<Any>(restored), feed(restored))
		assertEquals(listOf(listOf(bundled), after), feed(delimiter, bundled, delimiter, after))
	}
}
//?}
