package org.polyfrost.keyframe.editor

import net.minecraft.client.Minecraft
//? if >=1.21.11
import com.mojang.renderpearl.api.textures.GpuTexture
//? if <1.21.11
/*import org.polyfrost.keyframe.compat.GpuTexture*/
import org.polyfrost.keyframe.recording.Thumbnails
import java.util.TreeMap
import kotlin.math.abs

private const val PICTURE_HEIGHT = 360
private const val SPACING_TICKS = 4
private const val REACH_TICKS = 20
private const val MAX_PICTURES = 600

internal class ScrubPicture(val time: Int, val jpeg: ByteArray)

/** Keeps one picture per stretch of the timeline. When it is full, the stretches get twice as long. */
internal class PictureStrip(private val limit: Int = MAX_PICTURES) {
	private var pictures = TreeMap<Int, ScrubPicture>()
	private var spacing = SPACING_TICKS

	val size: Int get() = pictures.size

	fun nearest(time: Int): ScrubPicture? {
		val slot = time / spacing
		return listOfNotNull(pictures[slot], pictures.lowerEntry(slot)?.value, pictures.higherEntry(slot)?.value)
			.minByOrNull { abs(it.time - time) }
			?.takeIf { abs(it.time - time) <= maxOf(REACH_TICKS, spacing) }
	}

	fun wants(time: Int): Boolean = time / spacing !in pictures

	fun add(picture: ScrubPicture) {
		pictures[picture.time / spacing] = picture
		while (pictures.size > limit) {
			spacing *= 2
			pictures = pictures.values.associateByTo(TreeMap()) { it.time / spacing }
		}
	}

	fun clear() {
		pictures.clear()
		spacing = SPACING_TICKS
	}
}

/** Small pictures of preview moments already shown, for dragging backward without reloading the world at every step. */
internal object ScrubPictures {
	private data class Look(val clips: List<TimelineClip>, val exportWidth: Int, val exportHeight: Int, val width: Int, val height: Int, val packs: List<String>)

	private val strip = PictureStrip()
	private var look: Look? = null

	fun nearest(time: Int): ScrubPicture? {
		refresh()
		return strip.nearest(time)
	}

	fun offer(texture: GpuTexture, time: Int, ready: () -> Boolean) {
		refresh()
		if (!strip.wants(time) || !ready()) return
		val taken = look
		Thumbnails.shrink(texture, PICTURE_HEIGHT) { jpeg -> if (jpeg != null && look == taken) strip.add(ScrubPicture(time, jpeg)) }
	}

	fun clear() {
		strip.clear()
		look = null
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
		val now = Look(Editor.clips, Editor.exportWidth, Editor.exportHeight, width, height, mc.options.resourcePacks.toList())
		if (now == look) return
		strip.clear()
		look = now
	}
}
