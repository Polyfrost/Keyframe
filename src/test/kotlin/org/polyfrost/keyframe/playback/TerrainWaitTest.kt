package org.polyfrost.keyframe.playback

import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TerrainWaitTest {
	private val wait = TerrainWait().apply { begin() }

	private fun ms(value: Long) = TimeUnit.MILLISECONDS.toNanos(value)

	@Test
	fun `settles once the terrain stays ready and then ends`() {
		for (time in 1L..4L) wait.frame(true, ms(time * 100))
		wait.frame(false, ms(500))
		for (time in 6L..9L) wait.frame(true, ms(time * 100))
		assertFalse(wait.settling)
		wait.frame(true, ms(1000))
		assertTrue(wait.settling)
		for (time in 11L..19L) wait.frame(false, ms(time * 100))
		assertTrue(wait.active)
		wait.frame(false, ms(2000))
		assertFalse(wait.active)
	}

	@Test
	fun `fast frames still wait a moment`() {
		for (time in 1L..250L) wait.frame(true, ms(time))
		assertFalse(wait.settling)
		wait.frame(true, ms(251))
		assertTrue(wait.settling)
	}

	@Test
	fun `only a longer jump starts a wait`() {
		wait.end()
		wait.jump(100, 99)
		assertFalse(wait.active)
		wait.jump(100, 500)
		assertTrue(wait.active)
	}

	@Test
	fun `gives up when the terrain never gets ready`() {
		wait.frame(false, 1)
		wait.frame(false, 1 + TimeUnit.SECONDS.toNanos(29))
		assertTrue(wait.active)
		wait.frame(false, 1 + TimeUnit.SECONDS.toNanos(30))
		assertFalse(wait.active)
	}

	@Test
	fun `a new jump starts the wait again`() {
		wait.frame(false, 1)
		wait.end()
		wait.begin()
		wait.frame(false, TimeUnit.SECONDS.toNanos(60))
		assertTrue(wait.active)
	}
}
