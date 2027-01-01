package org.polyfrost.keyframe.editor

import org.polyfrost.keyframe.recording.Clip
import org.polyfrost.keyframe.recording.Highlight
import org.polyfrost.keyframe.recording.HighlightKind
import org.polyfrost.keyframe.recording.RecordingInfo
import org.polyfrost.keyframe.recording.activityAverage
import org.polyfrost.keyframe.recording.recordingMatches
import org.polyfrost.keyframe.recording.searchTokens
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.deleteIfExists
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LibraryTest {
	private fun info(
		name: String = "2024-01-02_03-04-05-000.pbrm",
		clips: List<Clip> = emptyList(),
		firstTick: Int = 0,
		lastTick: Int = 200,
		activity: FloatArray = floatArrayOf(0f, 1f, 3f),
		highlights: List<Highlight> = emptyList(),
		clip: Clip? = null,
		world: String = "",
	) = RecordingInfo(
		Path.of(name),
		clips,
		firstTick,
		lastTick,
		activity,
		emptyList(),
		highlights,
		playable = true,
		clip = clip,
		world = world,
	)

	@Test
	fun searchMatchesLabelsByKeywordAndCase() {
		val recording = info()
		assertTrue(recordingMatches(recording, "bb fk rush", "BB"))
		assertTrue(recordingMatches(recording, "bb fk rush", "  fk   BB "))
		assertFalse(recordingMatches(recording, "bb fk rush", "combo"))
	}

	@Test
	fun searchMatchesWorldRawLabelAndHighlights() {
		val recording = info(world = "Hypixel BedWars", highlights = listOf(Highlight(10, 0, "Final kill")))
		assertTrue(recordingMatches(recording, "Anything", "hypixel"))
		assertTrue(recordingMatches(recording, "Anything", "final"))
		assertTrue(recordingMatches(recording, "Anything", "2024-01-02"))
		assertFalse(recordingMatches(recording, "Anything", "skywars"))
	}

	@Test
	fun emptySearchKeepsEverything() {
		assertEquals(emptyList(), searchTokens("   "))
		val recording = info()
		assertTrue(recordingMatches(recording, "name", ""))
		assertTrue(recordingMatches(recording, "name", "   "))
	}

	@Test
	fun activityAverageCoversBinsInclusively() {
		assertEquals(4f / 3f, activityAverage(floatArrayOf(0f, 1f, 3f), 0, 25))
		assertEquals(1f, activityAverage(floatArrayOf(0f, 1f, 3f), 10, 19))
		assertEquals(0f, activityAverage(FloatArray(0), 0, 100))
		assertEquals(0f, activityAverage(floatArrayOf(1f), 100, 0))
	}

	@Test
	fun activityAveragePadsMissingBinsWithZero() {
		assertEquals(0.1f, activityAverage(floatArrayOf(1f), 0, 90))
	}

	@Test
	fun highlightCountsRespectClipRange() {
		val highlights = listOf(
			Highlight(5, 0, HighlightKind.COMBO.label),
			Highlight(15, 0, HighlightKind.KILL.label),
			Highlight(25, 0, HighlightKind.FINAL_KILL.label),
			Highlight(35, 0, HighlightKind.BED.label),
			Highlight(95, 0, HighlightKind.KILL.label),
		)
		val whole = info(highlights = highlights)
		assertEquals(3, whole.killCount)
		assertEquals(1, whole.bedCount)
		assertEquals(1, whole.comboCount)

		val clip = info(highlights = highlights, clip = Clip(10, 40))
		assertEquals(2, clip.killCount)
		assertEquals(1, clip.bedCount)
		assertEquals(0, clip.comboCount)
		assertEquals(30, clip.durationTicks)
	}

	@Test
	fun durationUsesWholeRecordingWithoutClip() {
		val recording = info(firstTick = 40, lastTick = 160)
		assertEquals(120, recording.durationTicks)
	}

	@Test
	fun sortsByDateNewestFirstAndReverses() {
		val older = info(name = "2024-01-01_10-00-00-000.pbrm")
		val newer = info(name = "2024-02-01_10-00-00-000.pbrm")
		val sorted = listOf(older, newer).sortedWith(libraryComparator(LibrarySort.DATE, false) { "same" })
		assertEquals(listOf(newer, older), sorted)
		val reversed = listOf(older, newer).sortedWith(libraryComparator(LibrarySort.DATE, true) { "same" })
		assertEquals(listOf(older, newer), reversed)
	}

	@Test
	fun sortsByActivityDurationAndHighlights() {
		val quiet = info(activity = floatArrayOf(0f, 0.1f), lastTick = 150, highlights = listOf(Highlight(10, 0, HighlightKind.BED.label)))
		val busy = info(activity = floatArrayOf(0.9f, 1f, 1f), lastTick = 100, highlights = listOf(Highlight(10, 0, HighlightKind.COMBO.label), Highlight(20, 0, HighlightKind.COMBO.label)))
		val kills = info(activity = floatArrayOf(0.2f), lastTick = 120, highlights = listOf(Highlight(10, 0, HighlightKind.KILL.label), Highlight(20, 0, HighlightKind.FINAL_KILL.label)))
		val all = listOf(quiet, busy, kills)
		assertEquals(listOf(busy, kills, quiet), all.sortedWith(libraryComparator(LibrarySort.ACTIVITY, false) { "" }))
		assertEquals(listOf(quiet, kills, busy), all.sortedWith(libraryComparator(LibrarySort.DURATION, false) { "" }))
		assertEquals(listOf(kills, quiet, busy), all.sortedWith(libraryComparator(LibrarySort.KILLS, false) { "" }))
		assertEquals(listOf(quiet, busy, kills), all.sortedWith(libraryComparator(LibrarySort.BEDS, false) { "" }))
		assertEquals(listOf(busy, quiet, kills), all.sortedWith(libraryComparator(LibrarySort.COMBOS, false) { "" }))
		assertEquals(listOf(quiet, kills, busy), all.sortedWith(libraryComparator(LibrarySort.COMBOS, true) { "" }))
	}

	@Test
	fun sortsByFileSize() {
		val dir = Files.createTempDirectory("keyframe-size")
		val small = dir.resolve("small.pbrm")
		val large = dir.resolve("large.pbrm")
		try {
			Files.write(small, ByteArray(4))
			Files.write(large, ByteArray(64))
			val a = info(name = small.toString())
			val b = info(name = large.toString())
			assertEquals(listOf(b, a), listOf(a, b).sortedWith(libraryComparator(LibrarySort.FILE_SIZE, false) { "" }))
		} finally {
			small.deleteIfExists()
			large.deleteIfExists()
			dir.deleteIfExists()
		}
	}
}
