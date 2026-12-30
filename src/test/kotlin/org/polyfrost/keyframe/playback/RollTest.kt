package org.polyfrost.keyframe.playback

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RollTest {
	@Test
	fun `a settled preview is captured every 200 ticks`() {
		assertFalse(checkpointDue(199, rollingAhead = false, playedNanos = 1_000, captureNanos = 0))
		assertTrue(checkpointDue(200, rollingAhead = false, playedNanos = 0, captureNanos = 1_000))
	}

	@Test
	fun `a roll is captured only once it played five times as long as the last capture took`() {
		assertFalse(checkpointDue(5_000, rollingAhead = true, playedNanos = 4_999, captureNanos = 1_000))
		assertTrue(checkpointDue(200, rollingAhead = true, playedNanos = 5_000, captureNanos = 1_000))
		assertFalse(checkpointDue(199, rollingAhead = true, playedNanos = 5_000, captureNanos = 1_000))
	}

	@Test
	fun `one slow capture does not hold off the next one for more than 2500 ms`() {
		assertFalse(checkpointDue(200, rollingAhead = true, playedNanos = 2_499_999_999, captureNanos = 60_000_000_000))
		assertTrue(checkpointDue(200, rollingAhead = true, playedNanos = 2_500_000_000, captureNanos = 60_000_000_000))
	}
}
