package org.polyfrost.keyframe.recording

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

class ShadowReplayTest {
	private val dir = createTempDirectory("keyframe-clip-test")

	@AfterTest
	@OptIn(ExperimentalPathApi::class)
	fun cleanUp() {
		dir.deleteRecursively()
	}

	private fun play(id: Int) = byteArrayOf(id.toByte())

	@Test
	fun clipsKeepOnlyTheWorldSnapshotBeforeThemAndTheLoginPackets() {
		val header = ReplayHeader(775, "26.3", UUID(1, 2), "Alex", true, "Hypixel")
		val source = dir.resolve("session.pbrm")
		ReplayWriter(source, header).use { writer ->
			writer.write(ReplayFile.CONFIG_FRAME, 0, byteArrayOf(40))
			writer.write(ReplayFile.PLAY_FRAME, 0, play(1))
			writer.write(ReplayFile.PLAY_FRAME, 0, play(12))
			writer.write(ReplayFile.PLAY_FRAME, 0, play(5))
			writer.write(ReplayFile.PLAY_FRAME, 1, play(2))
			writer.write(ReplayFile.PLAY_FRAME, 1, play(6))
			writer.write(ReplayFile.PLAY_FRAME, 1, play(11))
			writer.write(ReplayFile.SNAPSHOT, 50, byteArrayOf(50))
			writer.write(ReplayFile.PLAY_FRAME, 500, play(7))
			writer.write(ReplayFile.SNAPSHOT, 900, byteArrayOf(90))
			writer.write(ReplayFile.WORLD, 1000, byteArrayOf(99))
			writer.write(ReplayFile.PLAY_FRAME, 1100, play(8))
			writer.write(ReplayFile.PLAY_FRAME, 1280, play(9))
			writer.write(ReplayFile.PLAY_FRAME, 1300, play(4))
			writer.write(ReplayFile.CLIP, 1400, encodeClip(Clip(1250, 1270)))
		}
		val boot = ClipBoot(BitSet().apply { set(1) }, BitSet().apply { set(3) }, BitSet().apply { set(2) }, BitSet().apply { set(12) }, BitSet().apply { set(11) }) { payload, tick ->
			listOf(ReplayRecord(ReplayFile.PLAY_FRAME, tick, byteArrayOf(10, payload[0])))
		}
		val clip = dir.resolve("session.clip.pbrm")
		trimClips(source, clip, header.protocol, listOf(Clip(10, 30), Clip(1250, 1270)), 1400, boot)
		val records = ReplayReader(clip, header.protocol).use { generateSequence(it::next).map { r -> Triple(r.type, r.tick, r.payload.toList()) }.toList() }
		assertEquals(
			listOf(
				Triple(ReplayFile.CONFIG_FRAME, 0, listOf<Byte>(40)),
				Triple(ReplayFile.PLAY_FRAME, 0, listOf<Byte>(1)),
				Triple(ReplayFile.PLAY_FRAME, 0, listOf<Byte>(12)),
				Triple(ReplayFile.PLAY_FRAME, 0, listOf<Byte>(5)),
				Triple(ReplayFile.PLAY_FRAME, 1, listOf<Byte>(2)),
				Triple(ReplayFile.PLAY_FRAME, 1, listOf<Byte>(6)),
				Triple(ReplayFile.PLAY_FRAME, 1, listOf<Byte>(11)),
				Triple(ReplayFile.SNAPSHOT, 50, listOf<Byte>(50)),
				Triple(ReplayFile.SESSION_BREAK, 1000, emptyList()),
				Triple(ReplayFile.CONFIG_FRAME, 1000, listOf<Byte>(40)),
				Triple(ReplayFile.PLAY_FRAME, 1000, listOf<Byte>(1)),
				Triple(ReplayFile.PLAY_FRAME, 1000, listOf<Byte>(5)),
				Triple(ReplayFile.PLAY_FRAME, 1000, listOf<Byte>(11)),
				Triple(ReplayFile.SNAPSHOT, 1000, listOf<Byte>(90)),
				Triple(ReplayFile.PLAY_FRAME, 1000, listOf<Byte>(10, 99)),
				Triple(ReplayFile.WORLD, 1000, listOf<Byte>(99)),
				Triple(ReplayFile.PLAY_FRAME, 1100, listOf<Byte>(8)),
				Triple(ReplayFile.PLAY_FRAME, 1280, listOf<Byte>(9)),
				Triple(ReplayFile.CLIP, 1400, listOf<Byte>(0, 0, 4, -30, 0, 0, 4, -10)),
			),
			records,
		)
	}

	@Test
	fun clipsFromAnotherRecordingAreRefused() {
		val current = dir.resolve("current.pbrm")
		val fields = listOf("writer", "path", "pendingClips").map { Recorder::class.java.getDeclaredField(it).apply { isAccessible = true } }
		ReplayWriter(current, ReplayHeader(775, "26.3", UUID(1, 2), "Alex", true, "Hypixel")).use { writer ->
			try {
				fields.zip(listOf(writer, current, emptyList<Clip>())).forEach { (field, value) -> field.set(null, value) }
				assertFalse(Recorder.requestClip(0, 10, dir.resolve("earlier.pbrm")))
				assertTrue(Recorder.requestClip(0, 10, current))
			} finally {
				fields.zip(listOf(null, null, emptyList<Clip>())).forEach { (field, value) -> field.set(null, value) }
			}
		}
	}

	@Test
	fun separateRequestsStaySeparate() {
		assertEquals(listOf(Clip(0, 10), Clip(20, 30)), mergeClip(listOf(Clip(0, 10)), Clip(20, 30)))
	}

	@Test
	fun overlappingRequestsMerge() {
		assertEquals(listOf(Clip(0, 25)), mergeClip(listOf(Clip(0, 15)), Clip(10, 25)))
		assertEquals(listOf(Clip(5, 20)), mergeClip(listOf(Clip(5, 20)), Clip(10, 15)))
	}

	@Test
	fun touchingRequestsMerge() {
		assertEquals(listOf(Clip(0, 20)), mergeClip(listOf(Clip(0, 10)), Clip(10, 20)))
	}

	@Test
	fun requestBridgesTwoHeldClips() {
		assertEquals(listOf(Clip(100, 110), Clip(0, 50)), mergeClip(listOf(Clip(0, 10), Clip(40, 50), Clip(100, 110)), Clip(5, 45)))
	}

	@Test
	fun closeClampsToCurrentTick() {
		assertEquals(listOf(Clip(0, 10), Clip(20, 30)), clipsAtClose(listOf(Clip(0, 10), Clip(20, 90)), 30))
	}

	@Test
	fun closeDropsClipsThatHaveNotStarted() {
		assertEquals(emptyList(), clipsAtClose(listOf(Clip(30, 90), Clip(40, 90)), 30))
	}
}
