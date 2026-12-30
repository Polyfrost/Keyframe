package org.polyfrost.keyframe.editor

import net.minecraft.client.Minecraft
//? if >=1.21.11
import com.mojang.renderpearl.api.textures.GpuTexture
//? if <1.21.11
/*import org.polyfrost.keyframe.compat.GpuTexture*/
import org.polyfrost.keyframe.recording.Thumbnails
import java.nio.file.Path
import java.util.TreeMap
import kotlin.math.abs

private const val PICTURE_HEIGHT = 360
private const val SPACING_TICKS = 4
private const val REACH_TICKS = 20
private const val MAX_PICTURES = 600
private const val MAX_RECORDINGS = 4
private const val FILL_TICKS = 200

internal data class Look(val titles: List<TimelineTitle>, val camera: List<CameraKey>, val ease: CameraEase) {
	companion object {
		fun at(project: Project, index: Int, time: Int): Look {
			val camera = linkedCamera(project.clips, index)
			val titles = titlesAt(project.titles, time).filter { it.text.isNotBlank() }.map { it.copy(start = 0, end = 0) }
			return Look(titles, camera, if (camera.isEmpty()) CameraEase.SMOOTH else project.clips[index].cameraEase)
		}
	}
}

internal class ScrubPicture(val tick: Int, val look: Look, val jpeg: ByteArray)

/** Keeps one picture per stretch of a recording. When it is full, the stretches get twice as long. */
internal class PictureStrip(private val limit: Int = MAX_PICTURES) {
	private var pictures = TreeMap<Int, ScrubPicture>()
	private var spacing = SPACING_TICKS

	val size: Int get() = pictures.size

	fun nearest(tick: Int, look: Look): ScrubPicture? {
		val reach = maxOf(REACH_TICKS, spacing)
		return pictures.subMap((tick - reach).floorDiv(spacing), true, (tick + reach) / spacing, true).values
			.filter { abs(it.tick - tick) <= reach && it.look == look }
			.minByOrNull { abs(it.tick - tick) }
	}

	fun wants(tick: Int, look: Look): Boolean = pictures[tick / spacing]?.look != look

	fun add(picture: ScrubPicture) {
		pictures[picture.tick / spacing] = picture
		while (pictures.size > limit) {
			spacing *= 2
			pictures = pictures.values.associateByTo(TreeMap()) { it.tick / spacing }
		}
	}
}

internal fun fillStops(from: Int, until: Int): IntProgression {
	val step = 2 * REACH_TICKS
	return (maxOf(from, until - FILL_TICKS) / step + 1) * step until until step step
}

/** Small pictures of preview moments already shown, for dragging backward without reloading the world at every step. */
internal object ScrubPictures {
	private data class Frame(val exportWidth: Int, val exportHeight: Int, val width: Int, val height: Int, val packs: List<String>)

	private val strips = object : LinkedHashMap<Path, PictureStrip>(MAX_RECORDINGS, 0.75f, true) {
		override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Path, PictureStrip>): Boolean = size > MAX_RECORDINGS
	}
	private var frame: Frame? = null

	fun nearest(file: Path, tick: Int, look: Look): ScrubPicture? {
		refresh()
		return strips[file]?.nearest(tick, look)
	}

	fun offer(texture: GpuTexture, file: Path, tick: Int, look: Look, ready: () -> Boolean) {
		refresh()
		val strip = strips.getOrPut(file, ::PictureStrip)
		if (!strip.wants(tick, look) || !ready()) return
		Thumbnails.shrink(texture, PICTURE_HEIGHT) { jpeg -> if (jpeg != null) strip.add(ScrubPicture(tick, look, jpeg)) }
	}

	fun clear() {
		strips.clear()
		frame = null
		Thumbnails.closeShrinker()
	}

	private fun refresh() {
		val mc = Minecraft.getInstance()
		//? if >=1.21.1 {
		val width = mc.window.width
		val height = mc.window.height
		//?} else {
		/*val width = mc.width
		val height = mc.height
		*///?}
		val now = Frame(Editor.exportWidth, Editor.exportHeight, width, height, mc.options.resourcePacks.toList())
		if (now == frame) return
		strips.clear()
		frame = now
	}
}
