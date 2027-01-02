package org.polyfrost.keyframe.recording

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.listDirectoryEntries

private const val UNSORTED_SUFFIX = ".unsorted"

internal class ClosedSession(val path: Path, val protocol: Int, val clips: List<Clip>, val lastClipTick: Int, val hasRecording: Boolean, val endTick: Int) {
	private val note: Path get() = path.resolveSibling("${path.fileName}$UNSORTED_SUFFIX")

	fun remember() = DataOutputStream(Files.newOutputStream(note).buffered()).use {
		it.writeInt(protocol)
		it.writeInt(lastClipTick)
		it.writeBoolean(hasRecording)
		it.writeInt(endTick)
		it.writeInt(clips.size)
		for (clip in clips) {
			it.writeInt(clip.start)
			it.writeInt(clip.end)
		}
	}

	fun sort(target: Path, clipsSaved: Boolean, boot: ClipBoot) {
		val thumbnails = thumbnailFile(path)
		if (clips.isNotEmpty() && Files.exists(path)) {
			Files.createDirectories(target.parent)
			if (Files.exists(thumbnails)) Files.copy(thumbnails, thumbnailFile(target), StandardCopyOption.REPLACE_EXISTING)
			if (!clipsSaved || !Files.exists(target)) trimClips(path, target, protocol, clips, lastClipTick, boot)
			if (hasRecording) appendMarker(path, endTick, ReplayFile.MARKER_CLIPS_MOVED)
			else ClosedSession(path, protocol, emptyList(), lastClipTick, false, endTick).remember()
		}
		if (!hasRecording) {
			Files.deleteIfExists(path)
			Files.deleteIfExists(thumbnails)
		}
		Files.deleteIfExists(note)
	}
}

internal fun unsortedSessions(directory: Path, protocol: Int): List<ClosedSession> {
	if (!Files.isDirectory(directory)) return emptyList()
	return directory.listDirectoryEntries("*$UNSORTED_SUFFIX").mapNotNull { note ->
		try {
			readSession(note)
		} catch (_: IOException) {
			null
		}
	}.filter { it.protocol == protocol }
}

private fun readSession(note: Path): ClosedSession = DataInputStream(Files.newInputStream(note).buffered()).use {
	val protocol = it.readInt()
	val lastClipTick = it.readInt()
	val hasRecording = it.readBoolean()
	val endTick = it.readInt()
	val clips = List(it.readInt()) { _ -> Clip(it.readInt(), it.readInt()) }
	ClosedSession(note.resolveSibling(note.fileName.toString().removeSuffix(UNSORTED_SUFFIX)), protocol, clips, lastClipTick, hasRecording, endTick)
}
