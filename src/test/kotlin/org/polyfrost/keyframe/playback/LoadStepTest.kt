package org.polyfrost.keyframe.playback

import org.polyfrost.keyframe.recording.Clip
import kotlin.test.Test
import kotlin.test.assertEquals

class LoadStepTest {
	private val clip = Clip(1000, 1378)

	private fun startTick(from: Int, loadTicks: Int, levelAt: Int = 0, chunksAt: Int = 0, timeoutTicks: Int = 700): Int {
		var tick = from
		var waited = 0
		repeat(loadTicks) {
			when (loadStep(tick, clip, tick >= levelAt, tick >= chunksAt, waited > timeoutTicks)) {
				LoadStep.ADVANCE -> tick++
				LoadStep.WAIT -> waited++
				LoadStep.START -> return tick
			}
		}
		return tick
	}

	@Test
	fun aSlowLoadTakesNoTicks() {
		for (loadTicks in listOf(0, 7, 168, 250, 600)) assertEquals(960, startTick(960, loadTicks))
	}

	@Test
	fun missingChunksAreReadPastTheClipStart() {
		assertEquals(975, startTick(960, 250, chunksAt = 975))
		assertEquals(1003, startTick(960, 250, chunksAt = 1003))
		assertEquals(1003, startTick(1000, 250, levelAt = 1001, chunksAt = 1003))
		assertEquals(clip.end, startTick(960, 1000, chunksAt = Int.MAX_VALUE))
	}

	@Test
	fun aSlowLoadTakesNoTicksOnceTheChunksAreThere() {
		for (loadTicks in listOf(10, 168, 600)) assertEquals(1003, startTick(1000, loadTicks, chunksAt = 1003))
	}

	@Test
	fun recordsAreReadUntilThereIsAWorld() {
		assertEquals(1003, startTick(1000, 250, levelAt = 1003))
		assertEquals(clip.end, startTick(1000, 1000, levelAt = Int.MAX_VALUE))
	}

	@Test
	fun aWorldThatNeverLoadsStillStarts() {
		assertEquals(LoadStep.START, loadStep(960, clip, hasLevel = true, hasChunks = true, timedOut = true))
	}
}
