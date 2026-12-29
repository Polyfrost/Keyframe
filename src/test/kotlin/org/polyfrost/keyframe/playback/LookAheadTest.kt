package org.polyfrost.keyframe.playback

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val AHEAD = 40

class LookAheadTest {
	private val lookAhead = LookAhead()
	private var readTo = -1

	private fun advance(tick: Int, live: Boolean): Pair<List<Int>, Boolean>? {
		val until = if (live) tick + AHEAD else tick
		val read = (readTo + 1..until).map { QueuedVoice(1, "Voice chat", it, false, null, ShortArray(0)) }
		readTo = maxOf(readTo, until)
		return lookAhead.advance(if (live) read else emptyList(), tick, live)?.let { (frames, restart) -> frames.map { it.tick } to restart }
	}

	private fun seek(from: Int, to: Int): Pair<List<Int>, Boolean>? {
		lookAhead.seek()
		for (tick in from + 1 until to) assertNull(advance(tick, false))
		return advance(to, true)
	}

	@Test
	fun seekingQueuesVoiceFromTheTargetOnce() {
		assertEquals((80..120).toList() to true, seek(-1, 80))
		assertEquals(listOf(121) to false, advance(81, true))
		assertEquals((82..122).toList() to true, seek(81, 82))
		assertEquals((100..140).toList() to true, seek(82, 100))
		assertEquals((180..220).toList() to true, seek(100, 180))
		assertEquals((300..340).toList() to true, seek(180, 300))
		assertEquals(listOf(341) to false, advance(301, true))
	}

	@Test
	fun clearingForgetsVoiceThatWasRead() {
		seek(-1, 80)
		lookAhead.clear()
		assertEquals(listOf(121) to false, advance(81, true))
	}
}
