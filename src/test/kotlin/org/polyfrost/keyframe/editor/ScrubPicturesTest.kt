package org.polyfrost.keyframe.editor

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs

class ScrubPicturesTest {
	private val plain = Look(emptyList(), emptyList(), CameraEase.SMOOTH)
	private val titled = plain.copy(titles = listOf(TimelineTitle("Title", 0, 0)))

	private fun strip(vararg ticks: Int, limit: Int = 100) = PictureStrip(limit).apply { ticks.forEach { add(ScrubPicture(it, plain, ByteArray(0))) } }

	@Test
	fun `finds the closest picture within reach`() {
		val strip = strip(100, 104, 160)
		assertEquals(104, strip.nearest(103, plain)?.tick)
		assertEquals(100, strip.nearest(80, plain)?.tick)
		assertNull(strip.nearest(79, plain))
		assertNull(strip.nearest(130, plain))
	}

	@Test
	fun `only wants pictures away from the ones it has`() {
		val strip = strip(100)
		assertFalse(strip.wants(103, plain))
		assertTrue(strip.wants(104, plain))
	}

	@Test
	fun `thins out evenly when full`() {
		val strip = strip(*IntArray(400) { it * 4 }, limit = 100)
		assertTrue(strip.size in 50..100)
		for (time in 0..1596 step 50) assertTrue(abs(strip.nearest(time, plain)!!.tick - time) <= 16, "$time")
	}

	@Test
	fun `skips pictures with another look`() {
		val strip = strip(100, 104)
		assertNull(strip.nearest(100, titled))
		assertTrue(strip.wants(100, titled))
		strip.add(ScrubPicture(108, titled, ByteArray(0)))
		assertEquals(108, strip.nearest(100, titled)?.tick)
		assertEquals(104, strip.nearest(108, plain)?.tick)
	}

	@Test
	fun `the look of a source tick survives cuts, trims and moved titles`() {
		val clip = TimelineClip("a", 0, 200, camera = listOf(CameraKey(20, CameraPose(0.0, 0.0, 0.0, 0f, 0f, 0f, 70f))))
		val whole = Project(listOf(clip), listOf(TimelineTitle("Title", 90, 110)))
		val before = Look.at(whole, 0, 100)
		assertEquals(before, Look.at(whole.copy(clips = split(whole.clips, 60)), 1, 100))
		val trimmed = Project(listOf(clip.copy(start = 40)), listOf(TimelineTitle("Title", 50, 70)))
		assertEquals(before, Look.at(trimmed, 0, 60))
		assertNotEquals(before, Look.at(whole, 0, 120))
	}

	@Test
	fun `stops on the way cover the last stretch before the cursor`() {
		assertEquals(listOf(320, 360, 400, 440, 480), fillStops(0, 500).toList())
		assertEquals(listOf(480), fillStops(445, 500).toList())
		assertEquals(emptyList<Int>(), fillStops(490, 500).toList())
	}
}
