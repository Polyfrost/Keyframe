package org.polyfrost.keyframe

import org.polyfrost.keyframe.playback.encodeCamera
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

	@Test
	fun changeWithinATickWaitsForTheFrameItWasMadeOn() {
		fun channel(tick: Int, value: String) = Channels.onRecord(ReplayRecord(ReplayFile.CHANNEL, tick, encodeChannel("keys", value)))
		fun frame(tick: Int, partial: Float) = Channels.onFrame(ReplayRecord(ReplayFile.CAMERA, tick, encodeCamera(partial, 0f, 0f)))
		Channels.clearReplayed()
		try {
			frame(7, 0f)
			channel(7, "up")
			assertEquals("up", Channels.replayed("keys"), "first value must not wait")
			frame(7, 0.25f)
			channel(7, "down")
			frame(7, 0.5f)
			channel(7, "up again")
			Channels.showUntil(7.0)
			assertEquals("up", Channels.replayed("keys"))
			Channels.showUntil(7.25)
			assertEquals("down", Channels.replayed("keys"))
			Channels.settle()
			assertEquals("up again", Channels.replayed("keys"))
			channel(8, "next tick")
			assertEquals("next tick", Channels.replayed("keys"))
		} finally {
			Channels.clearReplayed()
		}
	}
}
