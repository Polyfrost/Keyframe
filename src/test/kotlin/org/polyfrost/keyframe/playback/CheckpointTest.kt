package org.polyfrost.keyframe.playback

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class CheckpointTest {
	@Test
	fun `packet ids are read from the frame varint`() {
		assertEquals(0x27, packetId(byteArrayOf(0x27, 5, 6)))
		assertEquals(300, packetId(byteArrayOf(0xAC.toByte(), 0x02, 9)))
		assertEquals(-1, packetId(byteArrayOf()))
		assertEquals(-1, packetId(byteArrayOf(0x80.toByte())))
	}

	@Test
	fun `world records survive a round trip`() {
		val chunk = ByteArray(4096) { (it % 7).toByte() }
		val saved = SavedWorld(setOf(UUID(1, 2)), mapOf(42L to SavedChunk(hashOf(chunk), chunk.size, deflate(chunk))), listOf(byteArrayOf(1, 2, 3)))
		val bytes = ByteArrayOutputStream().also { out -> DataOutputStream(out).use { it.writeSavedWorld(saved) } }.toByteArray()
		val record = WorldRecord.decode(WorldRecord("overworld", mapOf(7 to byteArrayOf(9)), byteArrayOf(4), null, bytes).encode())
		assertEquals("overworld", record.key)
		assertContentEquals(byteArrayOf(9), record.latest[7])
		assertContentEquals(byteArrayOf(4), record.transition)
		assertNull(record.chat)
		val world = DataInputStream(record.world.inputStream()).use { it.readSavedWorld() }
		assertEquals(saved.players, world.players)
		assertContentEquals(chunk, world.chunks.getValue(42L).inflate())
		assertContentEquals(byteArrayOf(1, 2, 3), world.frames.single())
	}

	@Test
	fun `saved waypoints survive a round trip and stay unknown in files without them`() {
		fun reread(waypoints: Set<String>?): Set<String>? {
			val saved = SavedWorld(emptySet(), emptyMap(), emptyList(), 0, waypoints)
			val bytes = ByteArrayOutputStream().also { out -> DataOutputStream(out).use { it.writeModernWorld(saved) } }.toByteArray()
			return DataInputStream(bytes.inputStream()).use { it.readModernWorld() }.waypoints
		}
		assertEquals(setOf("beacon"), reread(setOf("beacon")))
		assertEquals(emptySet(), reread(emptySet()))
		assertNull(reread(null))
	}

	@Test
	fun packingReusesOnlyUnchangedChunks() {
		val first = SavedWorld(emptySet(), packChunks(mapOf(1L to "same", 2L to "old"), null, String::toByteArray), emptyList())
		val second = packChunks(mapOf(1L to "same", 2L to "new"), first, String::toByteArray)
		assertSame(first.chunks.getValue(1L), second.getValue(1L))
		assertContentEquals("new".toByteArray(), second.getValue(2L).inflate())
	}
}
