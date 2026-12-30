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
import org.polyfrost.keyframe.export.ExportProgress
import org.polyfrost.keyframe.export.ExportSettings
import org.polyfrost.keyframe.export.Ffmpeg
import org.polyfrost.keyframe.export.TitleSpan
import org.polyfrost.keyframe.export.exportFrames
import org.polyfrost.keyframe.export.ffmpegInstallRoot
import org.polyfrost.keyframe.export.hideHome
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
import java.nio.file.AtomicMoveNotSupportedException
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

	private var guiReferenceHeight = 0

	fun start(full: Project, base: ExportSettings): String? {
		val project = cropped(full)
		if (project.clips.isEmpty()) return "The export range is too short to render"
		val seconds = totalTicks(project.clips).toDouble() / TICKS_PER_SECOND
		val tracks = project.clips.flatMap { Editor.info(it)?.tracks.orEmpty() }.distinct()
		val settings = base.copy(tracks = tracks).sizedTo(KeyframeConfig.sizeTarget.megabytes, seconds)
		val needed = roughExportBytes(settings, seconds)
		val free = freeBytes(settings.outputDir)
		if (free < needed) return "Not enough disk space: this video needs about ${needed shr 20} MB and only ${free shr 20} MB is free. Free some up or pick another output folder"
		val stem = Editor.projectName
		val created = Job(project, settings, stem, settings.outputDir.resolve(".$stem-parts"))
		guiReferenceHeight = Minecraft.getInstance().window.height
		job = created
		ExportProgress.begin(created.clips.size, created.clips.sumOf { exportFrames(it.length, settings.fps, it.speed) })
		return null
	}

	internal fun encoderSetup(): (() -> Pair<Path, ExportSettings>)? =
		job?.let { current -> { current.encoderSetup } }


	private fun freeBytes(dir: Path): Long {
		var existing: Path? = dir.toAbsolutePath()
		while (existing != null && !Files.exists(existing)) existing = existing.parent
		return existing?.let { runCatching { Files.getFileStore(it).usableSpace }.getOrNull() } ?: Long.MAX_VALUE
	}

	fun tick() {
		ExportProgress.tick()
		val job = job ?: return
		val mc = Minecraft.getInstance()
		if (Keyframe.active || Export.busy || mc.level != null) return

		if (job.next > job.accounted) {
			if (partFile(job, job.next - 1) == null) return abort(job)
			ExportProgress.partDone()
			job.accounted = job.next
			LOGGER.info("Clip {}/{} rendered in {} s", job.next, job.clips.size, "%.1f".format((System.nanoTime() - job.partStartedAt) / 1e9))
		}
		if (job.next == job.clips.size) return finish(job)
		startPart(job)
	}

	private fun startPart(job: Job) {
		val index = job.next++
		val clip = job.clips[index]
		val file = Recorder.replayFile(clip.file)
		val frames = exportFrames(clip.length, job.settings.fps, clip.speed)
		ExportProgress.loading(index, frames)
		job.partStartedAt = System.nanoTime()
		LOGGER.info("Clip {}/{}: preparing ({} frames)", index + 1, job.clips.size, frames)
		try {
			Notifications.info("Keyframe", if (job.clips.size > 1) "Preparing clip ${index + 1} of ${job.clips.size}" else "Preparing the export")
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
			guiReferenceHeight = (if (KeyframeConfig.recordedGuiSize) Editor.info(clip)?.windowSize?.second?.takeIf { it > 0 } else null) ?: guiReferenceHeight,
			quietLeadIn = job.clips.getOrNull(index - 1).let { it == null || it.file != clip.file || it.end != clip.start },
		)
	}

	private fun abort(job: Job) {
		this.job = null
		ExportProgress.end()
		if (!failedWithLog(job)) clean(job)
		Editor.open()
	}

	private fun finish(job: Job) {
		this.job = null
		val settings = job.settings
		val mc = Minecraft.getInstance()
		val parts = job.clips.indices.map { partFile(job, it)!! }
		val extension = settings.container.extension
		val output = generateSequence(1) { it + 1 }.map { settings.outputDir.resolve(if (it == 1) "${job.stem}.$extension" else "${job.stem} $it.$extension") }.first { !Files.exists(it) }
		ExportProgress.joining()
		if (parts.size > 1) Notifications.info("Keyframe", "Joining ${parts.size} clips")
		thread(name = "Keyframe Export", isDaemon = true) {
			val joinStart = System.nanoTime()
			val failure: String? = try {
				if (parts.size == 1) {
					move(parts[0], output)
					null
				} else {
					join(job.encoderSetup.first, job, parts, output)
				}
			} catch (e: IOException) {
				e.message ?: e.toString()
			}
			if (failure == null) {
				LOGGER.info(
					"Finished {} clip(s): last step {} s, whole export {} s",
					parts.size,
					"%.1f".format((System.nanoTime() - joinStart) / 1e9),
					"%.1f".format((System.nanoTime() - job.startedAt) / 1e9),
				)
				clean(job)
			} else {
				LOGGER.warn(hideHome("Could not join the parts in ${job.parts}: $failure"))
			}
			mc.execute {
				ExportProgress.end()
				if (failure == null) {
					Notifications.send("Keyframe", "Saved ${output.fileName}. Click to open the folder", NotificationType.SUCCESS, onClick = Runnable { DesktopHelper.open(output.parent.toFile()) })
				} else {
					val reason = failure.lines().last().take(200)
					Notifications.error("Keyframe", hideHome(if (parts.size == 1) "Could not save the video: $reason" else "Could not join the parts: $reason. They are in ${job.parts}"))
				}
				Editor.open()
			}
		}
	}

	private fun move(part: Path, output: Path) {
		try {
			Files.move(part, output, StandardCopyOption.ATOMIC_MOVE)
		} catch (_: AtomicMoveNotSupportedException) {
			Files.move(part, output)
		}
	}

	private fun join(ffmpeg: Path, job: Job, parts: List<Path>, output: Path): String? {
		val list = job.parts.resolve("parts.txt")
		val log = job.parts.resolve("join.log")
		val joined = job.parts.resolve("joined.tmp")
		Files.writeString(list, Ffmpeg.concatList(parts))
		val crossfades = job.clips.indices.map { overlap(job.clips, it).toDouble() / TICKS_PER_SECOND }
		val command = if (crossfades.any { it > 0 }) {
			val settings = job.encoderSetup.second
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

	private class Job(val project: Project, val settings: ExportSettings, val stem: String, val parts: Path) {
		val encoderSetup by lazy {
			val ffmpeg = Ffmpeg.resolve(settings.ffmpegPath, ffmpegInstallRoot)
			ffmpeg to settings.withBestEncoder(ffmpeg)
		}
		val clips: List<TimelineClip> get() = project.clips
		val startedAt = System.nanoTime()
		var next = 0
		var accounted = 0
		var partStartedAt = 0L
	}
}
