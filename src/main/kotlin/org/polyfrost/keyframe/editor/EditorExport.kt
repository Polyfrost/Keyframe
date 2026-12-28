package org.polyfrost.keyframe.editor

import net.minecraft.client.Minecraft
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

internal fun separateOutputs(dir: Path, stem: String, count: Int, extension: String): List<Path> {
	val digits = "$count".length
	return generateSequence(1) { it + 1 }.map { run ->
		val name = if (run == 1) stem else "$stem $run"
		(1..count).map { dir.resolve("$name - clip ${"$it".padStart(digits, '0')}.$extension") }
	}.first { outputs -> outputs.none(Files::exists) }
}

object EditorExport {
	private val LOGGER = LoggerFactory.getLogger(KeyframeMod.MOD_ID)

	private var job: Job? = null

	fun start(full: Project, base: ExportSettings): String? {
		val project = cropped(full)
		if (project.clips.isEmpty()) return "The export range is too short to render"
		val separate = KeyframeConfig.separateClips && project.clips.size > 1
		val videos = if (separate) project.clips.map(::listOf) else listOf(project.clips)
		val videoSettings = videos.map { clips ->
			base.copy(tracks = clips.flatMap { Editor.info(it)?.tracks.orEmpty() }.distinct()).sizedTo(KeyframeConfig.sizeTarget.megabytes, seconds(clips))
		}
		val settings = videoSettings.first()
		val sizes = videos.indices.map { roughExportBytes(videoSettings[it], seconds(videos[it])) }
		val needed = (sizes.sum() + sizes.max()) / 2
		val free = freeBytes(settings.outputDir)
		if (free < needed) return "Not enough disk space: this export needs about ${needed shr 20} MB and only ${free shr 20} MB is free. Free some up or pick another output folder"
		val stem = Editor.projectName
		job = if (separate) {
			val outputs = separateOutputs(settings.outputDir, stem, project.clips.size, settings.container.extension)
			val parts = generateSequence(1) { it + 1 }.map { settings.outputDir.resolve(if (it == 1) ".$stem-clips" else ".$stem-clips $it") }.first { !Files.exists(it) }
			Job(project, videoSettings, stem, parts, outputs)
		} else {
			Job(project, project.clips.map { settings }, stem, settings.outputDir.resolve(".$stem-parts"))
		}
		return null
	}

	private fun seconds(clips: List<TimelineClip>): Double = totalTicks(clips).toDouble() / TICKS_PER_SECOND

	private fun freeBytes(dir: Path): Long {
		var existing: Path? = dir.toAbsolutePath()
		while (existing != null && !Files.exists(existing)) existing = existing.parent
		return existing?.let { runCatching { Files.getFileStore(it).usableSpace }.getOrNull() } ?: Long.MAX_VALUE
	}

	fun tick() {
		val job = job ?: return
		val mc = Minecraft.getInstance()
		if (Keyframe.active || Export.busy || mc.level != null) return

		if (job.next > 0) {
			val part = partFile(job, job.next - 1) ?: return abort(job)
			if (job.separate && !saveClip(job, part)) return
		}
		if (job.next == job.clips.size) return if (job.separate) finishSeparate(job) else finish(job)
		startPart(job)
	}

	private fun saveClip(job: Job, part: Path): Boolean = try {
		Files.move(part, job.outputs[job.saved])
		job.saved++
		true
	} catch (e: IOException) {
		LOGGER.error("Could not save {}", part, e)
		Notifications.error("Keyframe", hideHome("Could not save clip ${job.saved + 1}: ${e.message}. It is in ${part.parent}"))
		this.job = null
		notifySaved(job)
		Editor.open()
		false
	}

	private fun finishSeparate(job: Job) {
		this.job = null
		clean(job)
		notifySaved(job)
		Editor.open()
	}

	private fun notifySaved(job: Job) {
		if (job.saved == 0) return
		val all = job.saved == job.clips.size
		val count = if (all) "${job.saved}" else "${job.saved} of ${job.clips.size}"
		val folder = job.outputs.first().parent.toFile()
		Notifications.send("Keyframe", "Saved $count clips. Click to open the folder", if (all) NotificationType.SUCCESS else NotificationType.INFO, onClick = Runnable { DesktopHelper.open(folder) })
	}

	private fun startPart(job: Job) {
		val index = job.next++
		val clip = job.clips[index]
		val file = Recorder.replayFile(clip.file)
		try {
			if (job.clips.size > 1) Notifications.info("Keyframe", "Rendering part ${index + 1} of ${job.clips.size}")
			Keyframe.start(file, partSettings(job, index), Clip(clip.start, clip.end), entries = Editor.info(clip)?.entries.orEmpty())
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
		val settings = job.partSettings[index]
		return settings.copy(
			outputDir = partDir(job, index),
			speed = clip.speed,
			fadeIn = clip.fadeIn.toFloat() / TICKS_PER_SECOND,
			fadeOut = clip.fadeOut.toFloat() / TICKS_PER_SECOND,
			titles = titles,
			trackVolumes = clip.volumes,
			camera = linkedCamera(job.clips, index),
			cameraEase = clip.cameraEase,
			blurSamples = if (clip.skipBlur) 1 else settings.blurSamples,
			part = if (job.clips.size > 1) "Rendering clip ${index + 1} of ${job.clips.size}" else null,
			quietLeadIn = job.separate || job.clips.getOrNull(index - 1).let { it == null || it.file != clip.file || it.end != clip.start },
		)
	}

	private fun abort(job: Job) {
		this.job = null
		if (!failedWithLog(job)) clean(job)
		notifySaved(job)
		Editor.open()
	}

	private fun finish(job: Job) {
		this.job = null
		val settings = job.settings
		val mc = Minecraft.getInstance()
		val parts = job.clips.indices.map { partFile(job, it)!! }
		val extension = settings.container.extension
		val output = generateSequence(1) { it + 1 }.map { settings.outputDir.resolve(if (it == 1) "${job.stem}.$extension" else "${job.stem} $it.$extension") }.first { !Files.exists(it) }
		thread(name = "Keyframe Export", isDaemon = true) {
			val failure = try {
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

	private fun partFile(job: Job, index: Int): Path? = try {
		partDir(job, index).listDirectoryEntries().firstOrNull { it.extension == job.settings.container.extension }
	} catch (_: IOException) {
		null
	}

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

	private class Job(val project: Project, val partSettings: List<ExportSettings>, val stem: String, val parts: Path, val outputs: List<Path> = emptyList()) {
		val settings: ExportSettings get() = partSettings.first()
		val separate: Boolean get() = outputs.isNotEmpty()
		var saved = 0
		val clips: List<TimelineClip> get() = project.clips
		var next = 0
	}
}
