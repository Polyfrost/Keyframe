package org.polyfrost.keyframe.editor

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.ConnectScreen
import org.polyfrost.keyframe.KeyframeMod
import org.polyfrost.keyframe.KeyframeConfig
//? if <1.21.1 {
/*import org.polyfrost.keyframe.compat.execute
import org.polyfrost.keyframe.compat.open
import org.polyfrost.keyframe.compat.tick
*///?}
//? if >=1.21.11 <26.2 {
/*import org.polyfrost.keyframe.compat.map
*///?}
//? if <26.2 {
/*import org.polyfrost.keyframe.compat.screen
*///?}
import org.polyfrost.keyframe.export.Export
import org.polyfrost.keyframe.export.ExportSettings
import org.polyfrost.keyframe.export.Ffmpeg
import org.polyfrost.keyframe.export.TitleSpan
import org.polyfrost.keyframe.export.ffmpegInstallRoot
import org.polyfrost.keyframe.export.hideHome
import org.polyfrost.keyframe.export.exportFrames
import org.polyfrost.keyframe.export.roughExportBytes
import org.polyfrost.keyframe.export.sizedTo
import org.polyfrost.keyframe.export.withBestEncoder
import org.polyfrost.keyframe.playback.Keyframe
import org.polyfrost.keyframe.recording.Clip
import org.polyfrost.keyframe.recording.Recorder
import org.polyfrost.oneconfig.api.notifications.v1.NotificationType
import org.polyfrost.oneconfig.api.platform.v1.DesktopHelper
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.slf4j.LoggerFactory
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.concurrent.thread
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.extension
import kotlin.io.path.listDirectoryEntries

object EditorExport {
	private val LOGGER = LoggerFactory.getLogger(KeyframeMod.MOD_ID)

	private var job: Job? = null

	fun start(full: Project, base: ExportSettings): String? {
		// its parts are still being read
		if (joiner?.isAlive == true) return "The last export is still being finished. Try again in a moment"
		val project = cropped(full)
		if (project.clips.isEmpty()) return "The export range is too short to render"
		val seconds = totalTicks(project.clips).toDouble() / TICKS_PER_SECOND
		val tracks = project.clips.flatMap { Editor.info(it)?.tracks.orEmpty() }.distinct()
		val settings = base.copy(tracks = tracks).sizedTo(KeyframeConfig.sizeTarget.megabytes, seconds)
		val needed = roughExportBytes(settings, seconds)
		val free = freeBytes(settings.outputDir)
		if (free < needed) return "Not enough disk space: this video needs about ${needed shr 20} MB and only ${free shr 20} MB is free. Free some up or pick another output folder"
		val stem = Editor.projectName
		job = Job(project, settings, stem, settings.outputDir.resolve(".$stem-parts"))
		return null
	}

	private fun freeBytes(dir: Path): Long {
		var existing: Path? = dir.toAbsolutePath()
		while (existing != null && !Files.exists(existing)) existing = existing.parent
		return existing?.let { runCatching { Files.getFileStore(it).usableSpace }.getOrNull() } ?: Long.MAX_VALUE
	}

	fun tick() {
		val job = job ?: return
		val mc = Minecraft.getInstance()
		if (Keyframe.active || Export.busy || mc.level != null || mc.gui.screen() is ConnectScreen) return

		if (job.next > 0 && partFile(job, job.next - 1) == null) return abort(job)
		if (job.next == job.clips.size) return finish(job)
		startPart(job)
	}

	private fun startPart(job: Job) {
		val index = job.next++
		val clip = job.clips[index]
		val file = Recorder.replayFile(clip.file)
		try {
			if (job.clips.size > 1) Notifications.info("Keyframe", "Rendering part ${index + 1} of ${job.clips.size}")
			clearFinished(partDir(job, index), job.settings.container.extension)
			Keyframe.start(file, partSettings(job, index), Clip(clip.start, clip.end), entries = Editor.info(clip)?.entries.orEmpty(), setup = Editor.replayScan(file)?.setup)
		} catch (e: Exception) {
			LOGGER.error("Could not render {}", clip.file, e)
			Notifications.error("Keyframe", hideHome("Could not render part ${index + 1}: ${e.message}"))
			abort(job)
		}
	}

	private fun partSettings(job: Job, index: Int): ExportSettings {
		val clip = job.clips[index]
		val start = startTime(job.clips, index)
		val titles = job.project.titles.filter { it.end > start && it.start < start + clip.duration }.map {
			TitleSpan(it.text, (it.start - start).toFloat() / TICKS_PER_SECOND, (it.end - start).toFloat() / TICKS_PER_SECOND, it.x, it.y, it.height, it.background, it.color)
		}
		return job.settings.copy(
			outputDir = partDir(job, index),
			speed = clip.speed,
			fadeIn = clip.fadeIn.toFloat() / TICKS_PER_SECOND,
			fadeOut = clip.fadeOut.toFloat() / TICKS_PER_SECOND,
			titles = titles,
			trackVolumes = clip.volumes,
			camera = linkedCamera(job.clips, index),
			cameraEase = clip.cameraEase,
			blurSamples = if (clip.skipBlur) 1 else job.settings.blurSamples,
			part = if (job.clips.size > 1) "Rendering clip ${index + 1} of ${job.clips.size}" else null,
			quietLeadIn = job.clips.getOrNull(index - 1).let { it == null || it.file != clip.file || it.end != clip.start },
		)
	}

	fun drop() {
		val job = job?.takeIf { Keyframe.active } ?: return
		Keyframe.stop()
		this.job = null
		clean(job)
	}

	private fun abort(job: Job) {
		this.job = null
		if (!failedWithLog(job)) clean(job)
		Editor.open()
	}

	private var joiner: Thread? = null

	private fun finish(job: Job) {
		this.job = null
		val settings = job.settings
		val mc = Minecraft.getInstance()
		val extension = settings.container.extension
		val output = generateSequence(1) { it + 1 }.map { settings.outputDir.resolve(if (it == 1) "${job.stem}.$extension" else "${job.stem} $it.$extension") }.first { !Files.exists(it) }
		joiner = thread(name = "Keyframe Export", isDaemon = true) {
			val failure = try {
				val parts = job.clips.indices.map { partFile(job, it) ?: throw IOException("part ${it + 1} is missing") }
				join(Ffmpeg.resolve(settings.ffmpegPath, ffmpegInstallRoot), job, parts, output)
			} catch (e: IOException) {
				e.message ?: e.toString()
			}
			if (failure == null) clean(job) else LOGGER.warn(hideHome("Could not join the parts in ${job.parts}: $failure"))
			mc.execute {
				if (failure == null) {
					Notifications.send("Keyframe", "Saved ${output.fileName}. Click to open the folder", NotificationType.SUCCESS, onClick = Runnable { DesktopHelper.open(output.parent.toFile()) })
				} else {
					Notifications.error("Keyframe", hideHome("Could not join the parts: ${failure.lines().last().take(200)}. They are in ${job.parts}"))
				}
				Editor.open()
			}
		}
	}

	private fun join(ffmpeg: Path, job: Job, parts: List<Path>, output: Path): String? {
		val list = job.parts.resolve("parts.txt")
		val log = job.parts.resolve("join.log")
		val joined = job.parts.resolve("joined.tmp")
		Files.writeString(list, Ffmpeg.concatList(parts))
		val crossfades = job.clips.indices.map { overlap(job.clips, it).toDouble() / TICKS_PER_SECOND }
		val command = if (crossfades.any { it > 0 }) {
			val settings = job.settings.withBestEncoder(ffmpeg)
			val durations = job.clips.map { exportFrames(it.length, settings.fps, it.speed).toDouble() / settings.fps }
			Ffmpeg.transitionCommand(ffmpeg, parts, Ffmpeg.transitionGraph(durations, crossfades, settings), settings, joined)
		} else {
			Ffmpeg.concatCommand(ffmpeg, list, job.settings, joined)
		}
		val process = ProcessBuilder(command)
			.redirectErrorStream(true)
			.redirectOutput(log.toFile())
			.start()
		process.outputStream.close()
		val exit = process.waitFor()
		if (exit != 0) return Files.readString(log).trim().ifEmpty { "ffmpeg exited with code $exit" }
		Files.move(joined, output, StandardCopyOption.ATOMIC_MOVE)
		return null
	}

	private fun partDir(job: Job, index: Int) = job.parts.resolve("$index")

	private fun partFile(job: Job, index: Int): Path? = finishedPart(partDir(job, index), job.settings.container.extension)

	private fun failedWithLog(job: Job): Boolean = try {
		partDir(job, job.next - 1).listDirectoryEntries("*.log").isNotEmpty()
	} catch (_: IOException) {
		false
	}

	@OptIn(ExperimentalPathApi::class)
	private fun clean(job: Job) {
		try {
			job.parts.deleteRecursively()
		} catch (e: IOException) {
			LOGGER.warn("Could not delete {}", job.parts, e)
		}
	}

	private class Job(val project: Project, val settings: ExportSettings, val stem: String, val parts: Path) {
		val clips: List<TimelineClip> get() = project.clips
		var next = 0
	}
}

internal fun finishedPart(dir: Path, extension: String): Path? = try {
	dir.listDirectoryEntries().firstOrNull { it.extension == extension }
} catch (_: IOException) {
	null
}

/** Deletes what an earlier export that failed left here, so that it can't be taken for the new part. */
internal fun clearFinished(dir: Path, extension: String) {
	if (!Files.notExists(dir)) dir.listDirectoryEntries("*.$extension").forEach(Files::delete)
}
