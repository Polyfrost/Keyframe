package org.polyfrost.keyframe

import org.polyfrost.keyframe.recording.ReplayFile
import org.polyfrost.keyframe.recording.ReplayRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChannelsTest {
	@Test
	fun roundTripsValuesAndRemovals() {
		assertEquals("evergreenhud:huds/fps.json:text" to "1144", decodeChannel(encodeChannel("evergreenhud:huds/fps.json:text", "1144")))
		assertEquals("a" to null, decodeChannel(encodeChannel("a", null)))
		assertEquals("a" to "", decodeChannel(encodeChannel("a", "")))
		val art = "x".repeat(200_000)
		assertEquals("art" to art, decodeChannel(encodeChannel("art", art)))
	}

	@Test
	fun rejectsTruncatedPayloads() {
		assertNull(decodeChannel(encodeChannel("a", "value").copyOf(8)))
	}

	@Test
	fun samplesOnlyChangedValues() {
		var value: String? = "1"
		val written = ArrayList<Pair<String, String?>?>()
		Channels.register("test") { value }
		try {
			Channels.resetWritten()
			repeat(2) { Channels.sample { channel -> written += decodeChannel(channel) } }
			value = null
			Channels.sample { channel -> written += decodeChannel(channel) }
			assertEquals(listOf<Pair<String, String?>?>("test" to "1", "test" to null), written)
		} finally {
			Channels.unregister("test")
		}
	}

	private fun replay(tick: Int, value: String?, partial: Float? = null, id: String = "keys") =
		Channels.onRecord(ReplayRecord(ReplayFile.CHANNEL, tick, encodeChannel(id, value, partial)))

	private fun shownAt(time: Double): String? {
		Channels.frameTime = time
		return Channels.replayed("keys")
	}

	@Test
	fun showsTheLastChangeUpToEachFrame() {
		Channels.clearReplayed()
		try {
			replay(7, "up")
			assertEquals("up", Channels.replayed("keys"), "a value sampled per tick must not wait")
			replay(7, "down", 0.25f)
			replay(7, null, 0.5f)
			replay(7, "down again", 0.75f)
			assertEquals("up", shownAt(7.0))
			assertEquals("down", shownAt(7.25))
			assertNull(shownAt(7.5))
			assertEquals("down", shownAt(7.25), "a slowed export can step back within a tick")
			replay(7, "sampled by a world snapshot")
			assertEquals("down", shownAt(7.25))
			assertEquals("sampled by a world snapshot", shownAt(7.75))
			replay(8, "1", id = "clock")
			assertEquals("sampled by a world snapshot", shownAt(8.0), "another channel must not drop it")
			replay(9, "sampled")
			assertEquals("sampled", shownAt(9.0), "changes of an earlier tick must not come after")
		} finally {
			Channels.clearReplayed()
		}
	}

	@Test
	fun restoresChangesThatWereStillWaiting() {
		Channels.clearReplayed()
		try {
			replay(7, "up")
			replay(7, "down", 0.75f)
			val saved = Channels.save()
			replay(8, "later")
			assertEquals("later", shownAt(8.0))
			Channels.restore(saved)
			assertEquals("up", shownAt(7.5))
			assertEquals("down", shownAt(7.75))
		} finally {
			Channels.clearReplayed()
		}
	}
}
