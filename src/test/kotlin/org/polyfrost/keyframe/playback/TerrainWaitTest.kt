package org.polyfrost.keyframe.playback

import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TerrainWaitTest {
	private val wait = TerrainWait().apply { begin() }

	@Test
	fun `ends after enough finished frames in a row`() {
		repeat(STEADY_FRAMES - 1) { wait.frame(true, 1) }
		wait.frame(false, 1)
		repeat(STEADY_FRAMES - 1) { wait.frame(true, 1) }
		assertTrue(wait.active)
		wait.frame(true, 1)
		assertFalse(wait.active)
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
	fun `gives up when the terrain never finishes`() {
		wait.frame(false, 1)
		wait.frame(false, TimeUnit.SECONDS.toNanos(30))
		assertTrue(wait.active)
		wait.frame(false, 1 + TimeUnit.SECONDS.toNanos(30))
		assertFalse(wait.active)
	}
}
