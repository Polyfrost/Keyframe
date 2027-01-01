package org.polyfrost.keyframe.playback

//? if 1.8.9 {
/*import io.netty.buffer.Unpooled
import net.minecraft.network.PacketByteBuf
import net.minecraft.network.packet.s2c.play.CloseInventoryMenuS2CPacket
import net.minecraft.network.packet.s2c.play.CustomPayloadS2CPacket
import net.minecraft.network.packet.s2c.play.GameEventS2CPacket
import net.minecraft.network.packet.s2c.play.OpenInventoryMenuS2CPacket
import net.minecraft.network.packet.s2c.play.OpenSignEditorS2CPacket
import kotlin.test.assertFalse
import kotlin.test.assertTrue
*///?} else {
import net.minecraft.network.protocol.game.GamePacketTypes
//?}
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenPacketTest {
	private fun gameEvent(id: ByteArray, event: Int) = ByteBuffer.allocate(id.size + 5).put(id).put(event.toByte()).putFloat(1f).array()

	@Test
	fun `only the credits and demo game events change the screen`() {
		for (id in listOf(byteArrayOf(0x2B), byteArrayOf(0x80.toByte(), 0x01))) {
			assertEquals(listOf(4, 5), (0..13).filter { gameEventId(gameEvent(id, it)) in SCREEN_GAME_EVENTS })
		}
		assertEquals(-1, gameEventId(byteArrayOf(0x2B)))
	}

	//? if 1.8.9 {
	/*@Test
	fun `packets that change the screen`() {
		fun payload(channel: String) = CustomPayloadS2CPacket(channel, PacketByteBuf(Unpooled.buffer()))
		for (packet in listOf(OpenInventoryMenuS2CPacket(), CloseInventoryMenuS2CPacket(), OpenSignEditorS2CPacket(), payload("MC|BOpen"))) {
			assertTrue(changesScreen(packet), "$packet")
		}
		assertFalse(changesScreen(payload("MC|Brand")))
		assertEquals(listOf(4, 5), (0..10).filter { changesScreen(GameEventS2CPacket(it, 0f)) })
	}
	*///?} else {
	@Test
	fun `packets that change the screen`() {
		assertEquals(
			setOf(
				GamePacketTypes.CLIENTBOUND_OPEN_SCREEN,
				//? if >=1.21.11 {
				GamePacketTypes.CLIENTBOUND_MOUNT_SCREEN_OPEN,
				//?} else
				//GamePacketTypes.CLIENTBOUND_HORSE_SCREEN_OPEN,
				GamePacketTypes.CLIENTBOUND_OPEN_BOOK,
				GamePacketTypes.CLIENTBOUND_OPEN_SIGN_EDITOR,
				GamePacketTypes.CLIENTBOUND_CONTAINER_CLOSE,
				GamePacketTypes.CLIENTBOUND_PLAYER_COMBAT_KILL,
				GamePacketTypes.CLIENTBOUND_START_CONFIGURATION,
			),
			SCREEN_TYPES,
		)
	}
	//?}
}
