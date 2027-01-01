package org.polyfrost.keyframe.recording

import org.polyfrost.keyframe.editor.TICKS_PER_SECOND
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import kotlin.io.path.nameWithoutExtension
import kotlin.math.sqrt

internal const val ACTIVITY_TICKS = 10

internal val FILE_STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS")
private val LABEL = DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.ENGLISH)
private val DAY = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.ENGLISH)
private val DAY_WITH_YEAR = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)

internal fun recordedTime(path: Path, clip: Clip? = null): LocalDateTime? = try {
	LocalDateTime.parse(path.nameWithoutExtension.removeSuffix(".clip"), FILE_STAMP).plusSeconds(((clip?.start ?: 0) / TICKS_PER_SECOND).toLong())
} catch (_: DateTimeParseException) {
	null
}

internal fun dayLabel(day: LocalDate?, today: LocalDate): String = when {
	day == null -> "Older"
	day == today -> "Today"
	day == today.minusDays(1) -> "Yesterday"
	day.year == today.year -> DAY.format(day)
	else -> DAY_WITH_YEAR.format(day)
}

class RecordingInfo(
	val path: Path,
	val clips: List<Clip>,
	val firstTick: Int,
	val lastTick: Int,
	val activity: FloatArray,
	val screens: List<Clip>,
	val highlights: List<Highlight>,
	val playable: Boolean,
	val thumbnails: List<Thumbnail> = emptyList(),
	val clip: Clip? = null,
	val tracks: List<String> = emptyList(),
	val windowSize: Pair<Int, Int>? = null,
	val entries: List<Int> = emptyList(),
	val worlds: List<Int> = emptyList(),
	val world: String = "",
	val resumes: Set<Int> = emptySet(),
	val setup: List<ReplayRecord> = emptyList(),
	val damaged: Boolean = false,
) {
	val fileName: String get() = path.fileName.toString()
	val isClipFile: Boolean get() = path.nameWithoutExtension.endsWith(".clip")
	val key: String get() = if (clip == null) fileName else "$fileName#${clip.start}-${clip.end}"
	val recordedAt: LocalDateTime? get() = recordedTime(path, clip)
	private val clipHighlights: List<Highlight> get() = clip?.let { c -> highlights.filter { it.tick in c.start..c.end } }.orEmpty()
	private val scopedHighlights: List<Highlight> get() = clip?.let { c -> highlights.filter { it.tick in c.start..c.end } } ?: highlights
	internal val clipHighlight: Highlight? get() = clipHighlights.lastOrNull()
	internal val highlightKind: HighlightKind? get() = clipHighlight?.let { h -> HighlightKind.entries.find { it.label == h.description } }
	val durationTicks: Int get() = clip?.let { maxOf(it.end - it.start, 0) } ?: maxOf(lastTick - firstTick, 0)
	val rangeStart: Int get() = clip?.start ?: firstTick
	val rangeEnd: Int get() = clip?.end ?: lastTick
	val averageActivity: Float get() = activityAverage(activity, rangeStart, rangeEnd)
	val killCount: Int get() = scopedHighlights.count { highlightKind(it).let { kind -> kind == HighlightKind.KILL || kind == HighlightKind.FINAL_KILL } }
	val bedCount: Int get() = scopedHighlights.count { highlightKind(it) == HighlightKind.BED }
	val comboCount: Int get() = scopedHighlights.count { highlightKind(it) == HighlightKind.COMBO }
	val fileSize: Long by lazy { runCatching { Files.size(path) }.getOrDefault(0L) }
	val label: String
		get() = if (clip == null) recordingLabel(path) else recordingLabel(path, clip, clipTitle(clipHighlights) ?: "Clip")

	fun withClips(clips: List<Clip>, clip: Clip? = null) =
		RecordingInfo(path, clips, firstTick, lastTick, activity, screens, highlights, playable, thumbnails, clip, tracks, windowSize, entries, worlds, world, resumes, setup, damaged)

	fun splitClips(): List<RecordingInfo> {
		val takes = clips.fold(emptyList<List<Clip>>()) { acc, clip ->
			if (clip.start in resumes && acc.isNotEmpty()) acc.dropLast(1) + listOf(acc.last() + clip) else acc + listOf(listOf(clip))
		}
		if (takes.isEmpty() || !isClipFile && takes.size == 1) return listOf(this)
		return takes.map { withClips(it, Clip(it.first().start, it.last().end)) }
	}
}

internal fun clipTitle(highlights: List<Highlight>): String? {
	val counts = highlights.groupingBy { it.description }.eachCount()
	if (counts.isEmpty()) return null
	return counts.entries.withIndex().joinToString(" + ") { (i, entry) ->
		val name = if (i == 0) entry.key else entry.key.lowercase()
		if (entry.value == 1) name else "$name ×${entry.value}"
	}
}

@JvmOverloads
internal fun recordingLabel(path: Path, clip: Clip? = null, kind: String = "Clip"): String {
	val stem = path.nameWithoutExtension.removeSuffix(".clip")
	val label = recordedTime(path, clip)?.let(LABEL::format) ?: stem
	return if (stem == path.nameWithoutExtension) label else "$kind, $label"
}

internal fun holdsOtherClips(file: RecordingInfo?, clip: Clip): Boolean {
	if (file == null) return false
	return !file.playable || file.damaged || file.clips.any { it.start !in clip.start..clip.end }
}

// the scan leaves out clips that end before the first snapshot
internal fun isUnlisted(record: ReplayRecord, firstTick: Int): Boolean =
	record.type == ReplayFile.CLIP && decodeClip(record.payload).end <= firstTick

private val SETUP_TYPES = setOf(ReplayFile.RESOURCE_PACKS, ReplayFile.CONFIG_CHANGE)

/**
 * Reads the records that playback needs before it starts, wherever they are in the file.
 */
internal fun readSetup(path: Path, protocol: Int): List<ReplayRecord> = ReplayReader(path, protocol).use { reader ->
	generateSequence { reader.next { type, _ -> type in SETUP_TYPES } }.filter { it.type in SETUP_TYPES }.toList()
}

internal fun scanRecording(path: Path, protocol: Int): RecordingInfo {
	val reader = try {
		ReplayReader(path, protocol)
	} catch (_: IOException) {
		return RecordingInfo(path, emptyList(), 0, 0, FloatArray(0), emptyList(), emptyList(), false)
	}
	val clips = mutableListOf<Clip>()
	val screens = mutableListOf<Clip>()
	val highlights = mutableListOf<Highlight>()
	val thumbnails = mutableListOf<Thumbnail>()
	val tracks = LinkedHashSet<String>()
	val packets = ArrayList<Long>()
	val entries = mutableListOf<Int>()
	val worlds = mutableListOf<Int>()
	val entryTracker = EntryTracker()
	val resumes = HashSet<Int>()
	val setup = mutableListOf<ReplayRecord>()
	var takeStart = -1
	var clipStart = -1
	var screenStart = -1
	var windowSize: Pair<Int, Int>? = null
	var first = -1
	var last = 0
	var damaged = false
	reader.use {
		while (true) {
			val record = it.next { type, _ -> type != ReplayFile.WORLD } ?: break
			last = record.tick
			if (entryTracker.isEntry(record)) entries += record.tick
			when (record.type) {
				in SETUP_TYPES -> setup += record
				ReplayFile.SNAPSHOT -> if (first < 0) first = record.tick
				ReplayFile.PLAY_FRAME -> {
					val bucket = record.tick / ACTIVITY_TICKS
					while (packets.size <= bucket) packets += 0L
					packets[bucket]++
				}
				ReplayFile.MARKER -> when (record.payload[0]) {
					ReplayFile.MARKER_START -> {
						takeStart = record.tick
						clipStart = record.tick
					}
					ReplayFile.MARKER_RESUME -> {
						resumes += record.tick
						clipStart = record.tick
					}
					ReplayFile.MARKER_CANCEL -> {
						clips.removeAll { clip -> clip.start >= takeStart }
						clipStart = -1
					}
					else -> if (clipStart >= 0) {
						clips += Clip(clipStart, record.tick)
						clipStart = -1
					}
				}
				ReplayFile.CLIP -> clips += decodeClip(record.payload)
				ReplayFile.WORLD -> worlds += record.tick
				ReplayFile.HIGHLIGHT -> highlights += decodeHighlight(record.tick, record.payload)
				ReplayFile.THUMBNAIL -> decodeThumbnail(record.payload)?.let { thumbnail -> thumbnails += thumbnail }
				ReplayFile.VOICE -> runCatching { voiceTrack(record.payload) }.getOrNull()?.let(tracks::add)
				ReplayFile.WINDOW_SIZE -> if (record.payload.size >= 2 * Int.SIZE_BYTES) ByteBuffer.wrap(record.payload).let { buffer -> windowSize = buffer.int to buffer.int }
				ReplayFile.SCREEN_TRANSITION -> {
					if (screenStart >= 0) screens += Clip(screenStart, record.tick)
					screenStart = if (record.payload.isEmpty()) -1 else record.tick
				}
			}
		}
		damaged = it.damaged
	}
	if (clipStart >= 0) clips += Clip(clipStart, last)
	if (screenStart >= 0) screens += Clip(screenStart, last)
	val firstTick = maxOf(first, 0)
	return RecordingInfo(
		path,
		clips.map { Clip(maxOf(it.start, firstTick), it.end) }.filter { it.end > it.start }.fold(emptyList(), ::mergeClip).sortedBy { it.start },
		firstTick,
		last,
		normalizeActivity(packets),
		screens,
		highlights,
		true,
		(thumbnails + readThumbnails(thumbnailFile(path))).sortedBy { it.tick },
		tracks = tracks.toList(),
		windowSize = windowSize,
		entries = entries,
		worlds = worlds,
		world = reader.header.world,
		resumes = resumes,
		setup = setup,
		// a damaged tick can move the first snapshot past a clip, which then isn't listed
		damaged = damaged || clips.any { it.end <= firstTick },
	)
}

internal fun normalizeActivity(packets: List<Long>): FloatArray {
	val peak = packets.maxOrNull() ?: 0L
	if (peak == 0L) return FloatArray(packets.size)
	return FloatArray(packets.size) { sqrt(packets[it].toDouble() / peak).toFloat() }
}

internal fun activityPeak(activity: FloatArray, fromTick: Int, toTick: Int): Float =
	(fromTick / ACTIVITY_TICKS..toTick / ACTIVITY_TICKS).maxOf { activity.getOrElse(it) { 0f } }

internal fun activityAverage(activity: FloatArray, fromTick: Int, toTick: Int): Float {
	if (activity.isEmpty() || toTick < fromTick) return 0f
	val from = (fromTick / ACTIVITY_TICKS).coerceAtLeast(0)
	val to = (toTick / ACTIVITY_TICKS).coerceAtLeast(from)
	var sum = 0f
	for (bucket in from..to) sum += activity.getOrElse(bucket) { 0f }
	return sum / (to - from + 1)
}

internal fun highlightKind(highlight: Highlight): HighlightKind? = HighlightKind.entries.find { it.label == highlight.description }

internal fun searchTokens(query: String): List<String> =
	query.trim().lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotEmpty() }

internal fun recordingMatches(info: RecordingInfo, label: String, query: String): Boolean {
	val tokens = searchTokens(query)
	if (tokens.isEmpty()) return true
	val text = buildString {
		append(label).append('\n')
		append(info.label).append('\n')
		append(info.fileName).append('\n')
		append(info.world).append('\n')
		info.highlights.forEach { append(it.description).append('\n') }
	}.lowercase(Locale.ROOT)
	return tokens.all { it in text }
}
