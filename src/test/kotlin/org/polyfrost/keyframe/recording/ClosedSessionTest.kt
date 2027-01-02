package org.polyfrost.keyframe.recording

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.BitSet
import java.util.UUID
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ClosedSessionTest {
	private val header = ReplayHeader(47, "1.8.9", UUID(1, 2), "Alex", false)
	private val dir = createTempDirectory("keyframe-session")
	private val source = dir.resolve("session.pbrm")
	private val target = dir.resolve("clips/session.clip.pbrm")
	private val boot = ClipBoot(BitSet(), BitSet(), BitSet(), BitSet(), BitSet()) { _, _ -> null }

	@AfterTest
	@OptIn(ExperimentalPathApi::class)
	fun cleanUp() {
		dir.deleteRecursively()
	}

	private fun session(hasRecording: Boolean): ClosedSession {
		ReplayWriter(source, header).use { writer ->
			for (tick in 0..400) writer.write(ReplayFile.PLAY_FRAME, tick, byteArrayOf(1))
			writer.write(ReplayFile.CLIP, 400, encodeClip(Clip(100, 200)))
		}
		return ClosedSession(source, header.protocol, listOf(Clip(100, 200)), 400, hasRecording, 400)
	}

	private fun files(path: Path) = path.listDirectoryEntries().map { it.name }.sorted()

	@Test
	fun recordingOnlyHidesItsClipsOnceTheyAreSorted() {
		val session = session(hasRecording = true)
		val before = Files.readAllBytes(source)
		session.remember()
		assertEquals(listOf(Clip(100, 200)), scanRecording(source, header.protocol).clips)
		session.sort(target, clipsSaved = false, boot)
		assertContentEquals(before, Files.readAllBytes(source).copyOf(before.size))
		val sorted = scanRecording(source, header.protocol)
		assertEquals(emptyList(), sorted.clips)
		assertEquals(false, sorted.damaged)
		assertEquals(listOf(Clip(100, 200)), scanRecording(target, header.protocol).clips)
		assertEquals(listOf("clips", "session.pbrm"), files(dir))
	}

	@Test
	fun sessionCutOffWhileSortingIsFinishedLater() {
		session(hasRecording = false).remember()
		Files.write(thumbnailFile(source), byteArrayOf(1))
		Files.createDirectories(target.parent)
		Files.write(target.resolveSibling("${target.name}.tmp"), byteArrayOf(1, 2, 3))
		unsortedSessions(dir, header.protocol).single().sort(target, clipsSaved = false, boot)
		assertEquals(listOf(Clip(100, 200)), scanRecording(target, header.protocol).clips)
		assertEquals(listOf("clips"), files(dir))
		assertEquals(listOf("session.clip.pbrm", "session.clip.pbrm.thumbs"), files(target.parent))
		assertEquals(emptyList(), unsortedSessions(dir, header.protocol))
	}

	@Test
	fun sessionCutOffAfterTheRecordingWasDeletedKeepsItsClips() {
		val session = session(hasRecording = false)
		session.sort(target, clipsSaved = false, boot)
		val clip = Files.readAllBytes(target)
		session.remember()
		unsortedSessions(dir, header.protocol).single().sort(target, clipsSaved = false, boot)
		assertContentEquals(clip, Files.readAllBytes(target))
		assertEquals(listOf("clips"), files(dir))
	}

	@Test
	fun clipsStayInTheRecordingWhenTheyCannotBeSaved() {
		val session = session(hasRecording = true)
		session.remember()
		Files.write(target.parent, byteArrayOf(1))
		assertFailsWith<IOException> { session.sort(target, clipsSaved = false, boot) }
		assertEquals(listOf(Clip(100, 200)), scanRecording(source, header.protocol).clips)
		assertEquals(source, unsortedSessions(dir, header.protocol).single().path)
	}

	@Test
	fun savedClipsAreNotTrimmedAgain() {
		val session = session(hasRecording = false)
		Files.createDirectories(target.parent)
		Files.write(target, byteArrayOf(9))
		session.sort(target, clipsSaved = true, boot)
		assertContentEquals(byteArrayOf(9), Files.readAllBytes(target))
		assertEquals(listOf("clips"), files(dir))
	}

	@Test
	fun sessionsOfAnotherVersionAndTornNotesAreLeftAlone() {
		session(hasRecording = false).remember()
		Files.write(dir.resolve("torn.pbrm.unsorted"), byteArrayOf(0, 0, 0, 47))
		assertEquals(emptyList(), unsortedSessions(dir, 775))
		assertEquals(source, unsortedSessions(dir, header.protocol).single().path)
	}
}
