package org.polyfrost.keyframe.export

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt

internal enum class ExportStage { LOADING, PREPARING, RENDERING, FINISHING, JOINING }

internal fun percentDone(done: Int, total: Int): Int = if (total <= 0) 0 else (done.coerceIn(0, total) * 100L / total).toInt()

internal fun formatLeft(seconds: Int): String {
	val s = maxOf(seconds, 0)
	return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s % 3600 / 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

internal fun leftSeconds(framesLeft: Int, fps: Double): Int? =
	if (fps > 0.0 && framesLeft > 0) (framesLeft / fps).roundToInt() else null

internal fun progressLines(
	stage: ExportStage,
	clip: Int,
	clips: Int,
	clipFrame: Int,
	clipFrames: Int,
	finishedFrames: Int,
	totalFrames: Int,
	warmupDone: Int,
	warmupFrames: Int,
	fps: Double,
	waiting: Boolean = false,
	timings: String? = null,
): List<String> {
	val multi = clips > 1
	val lines = ArrayList<String>(4)
	val label = if (multi) "clip ${clip + 1} of $clips" else ""
	when (stage) {
		ExportStage.LOADING -> lines += if (multi) "Preparing $label" else "Preparing export"
		ExportStage.PREPARING -> {
			lines += if (multi) "Preparing $label" else "Preparing export"
			lines += if (warmupFrames > 0) {
				"Warm-up: ${percentDone(warmupDone, warmupFrames)}% (${warmupDone.coerceIn(0, warmupFrames)}/$warmupFrames frames)"
			} else {
				"Starting the render"
			}
			if (multi) lines += "All clips: ${percentDone(finishedFrames, totalFrames)}% done (${finishedFrames.coerceIn(0, totalFrames)}/$totalFrames frames)"
		}
		ExportStage.RENDERING -> {
			lines += if (multi) "Rendering $label" else "Rendering"
			if (waiting) lines += "Waiting for chunks"
			val clipLeft = leftSeconds(clipFrames - clipFrame, fps)
			val current = "${percentDone(clipFrame, clipFrames)}% done (${clipFrame.coerceIn(0, clipFrames)}/$clipFrames frames)" + (clipLeft?.let { ", ${formatLeft(it)} left" } ?: "")
			lines += if (multi) "This clip: $current" else "Video: $current"
			if (multi) {
				val done = finishedFrames + clipFrame
				val wholeLeft = leftSeconds(totalFrames - done, fps)
				lines += "Whole export: ${percentDone(done, totalFrames)}% done ($done/$totalFrames frames)" + (wholeLeft?.let { ", ${formatLeft(it)} left" } ?: "")
			}
			timings?.takeIf { it.isNotBlank() }?.let { lines += it }
		}
		ExportStage.FINISHING, ExportStage.JOINING -> {}
	}
	return lines
}

internal fun progressBanner(
	stage: ExportStage,
	clip: Int,
	clips: Int,
	clipFrame: Int,
	clipFrames: Int,
	finishedFrames: Int,
	totalFrames: Int,
	warmupDone: Int,
	warmupFrames: Int,
	fps: Double,
	elapsedSeconds: Int,
): String {
	val multi = clips > 1
	val label = if (multi) " clip ${clip + 1} of $clips" else ""
	return when (stage) {
		ExportStage.LOADING -> if (multi) "Preparing$label…" else "Preparing export…"
		ExportStage.PREPARING -> (if (multi) "Preparing$label…" else "Preparing export…") + " " + if (warmupFrames > 0) "warm-up ${percentDone(warmupDone, warmupFrames)}%" else "starting"
		ExportStage.RENDERING -> {
			val done = finishedFrames + clipFrame
			val left = if (multi) leftSeconds(totalFrames - done, fps) else leftSeconds(clipFrames - clipFrame, fps)
			val progress = if (multi) {
				"${percentDone(clipFrame, clipFrames)}% of clip, ${percentDone(done, totalFrames)}% of export"
			} else {
				"${percentDone(clipFrame, clipFrames)}% done"
			}
			"Rendering$label — $progress" + (left?.let { ", ${formatLeft(it)} left" } ?: "")
		}
		ExportStage.FINISHING -> "Finishing${label.ifEmpty { " the video" }} — saving audio and video…"
		ExportStage.JOINING -> (if (multi) "Joining $clips clips…" else "Saving the video…") + if (elapsedSeconds >= 1) " ${formatLeft(elapsedSeconds)}" else ""
	}
}

// Job-wide export progress, shared by the export renderer and the editor.
internal object ExportProgress {
	private const val BANNER_INTERVAL_NANOS = 500_000_000L

	@Volatile private var running = false
	@Volatile private var stage = ExportStage.LOADING
	@Volatile private var stageStarted = 0L
	@Volatile private var clip = 0
	@Volatile private var clips = 0
	@Volatile private var clipFrames = 0
	@Volatile private var clipFrame = 0
	@Volatile private var finishedFrames = 0
	@Volatile private var totalFrames = 0
	@Volatile private var warmupDone = 0
	@Volatile private var warmupFrames = 0
	@Volatile private var fps = 0.0
	@Volatile private var waiting = false
	private var lastBanner = 0L

	var banner by mutableStateOf<String?>(null)
		private set

	val currentClip: Int get() = clip + 1
	val clipCount: Int get() = clips

	fun elapsedStageMillis(): Long = (System.nanoTime() - stageStarted) / 1_000_000L

	private fun publish(now: Long = System.nanoTime()) {
		lastBanner = now
		val text = if (!running) null else progressBanner(stage, clip, clips, clipFrame, clipFrames, finishedFrames, totalFrames, warmupDone, warmupFrames, fps, ((now - stageStarted) / 1_000_000_000L).toInt())
		if (banner != text) banner = text
	}

	private fun enter(next: ExportStage, now: Long) {
		stage = next
		stageStarted = now
		publish(now)
	}

	fun begin(clips: Int, totalFrames: Int) {
		val now = System.nanoTime()
		this.clips = clips
		this.totalFrames = maxOf(totalFrames, 0)
		clip = 0
		clipFrames = 0
		clipFrame = 0
		finishedFrames = 0
		warmupDone = 0
		warmupFrames = 0
		fps = 0.0
		waiting = false
		running = true
		enter(ExportStage.LOADING, now)
	}

	fun loading(index: Int, frames: Int) {
		clip = index
		clipFrames = frames
		clipFrame = 0
		warmupDone = 0
		warmupFrames = 0
		fps = 0.0
		waiting = false
		enter(ExportStage.LOADING, System.nanoTime())
	}

	fun preparing(warmup: Int) {
		warmupFrames = warmup
		warmupDone = 0
		waiting = false
		enter(ExportStage.PREPARING, System.nanoTime())
	}

	fun rendering() {
		waiting = false
		enter(ExportStage.RENDERING, System.nanoTime())
	}

	fun finishing() {
		clipFrame = clipFrames
		waiting = false
		enter(ExportStage.FINISHING, System.nanoTime())
	}

	fun partDone() {
		finishedFrames = (finishedFrames + clipFrames).coerceAtMost(totalFrames)
	}

	fun joining() {
		clipFrame = clipFrames
		enter(ExportStage.JOINING, System.nanoTime())
	}

	fun end() {
		running = false
		waiting = false
		banner = null
	}

	fun live(warmupDone: Int, clipFrame: Int, fps: Double, waiting: Boolean) {
		this.warmupDone = warmupDone.coerceAtLeast(0)
		this.clipFrame = clipFrame.coerceAtLeast(0)
		this.fps = fps
		this.waiting = waiting
	}

	fun lines(timings: String? = null): List<String> =
		progressLines(stage, clip, clips, clipFrame, clipFrames, finishedFrames, totalFrames, warmupDone, warmupFrames, fps, waiting, timings)

	fun tick() {
		if (!running) return
		val now = System.nanoTime()
		if (now - lastBanner < BANNER_INTERVAL_NANOS) return
		publish(now)
	}
}
