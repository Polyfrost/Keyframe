package org.polyfrost.keyframe.editor

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs

class ScrubPicturesTest {
	private fun strip(vararg times: Int, limit: Int = 100) = PictureStrip(limit).apply { times.forEach { add(ScrubPicture(it, ByteArray(0))) } }

	@Test
	fun `finds the closest picture within reach`() {
		val strip = strip(100, 104, 160)
		assertEquals(104, strip.nearest(103)?.time)
		assertEquals(100, strip.nearest(80)?.time)
		assertNull(strip.nearest(79))
		assertNull(strip.nearest(130))
	}

	@Test
	fun `only wants pictures away from the ones it has`() {
		val strip = strip(100)
		assertFalse(strip.wants(103))
		assertTrue(strip.wants(104))
	}

	@Test
	fun `thins out evenly when full`() {
		val strip = strip(*IntArray(400) { it * 4 }, limit = 100)
		assertTrue(strip.size in 50..100)
		for (time in 0..1596 step 50) assertTrue(abs(strip.nearest(time)!!.time - time) <= 16, "$time")
	}
}
