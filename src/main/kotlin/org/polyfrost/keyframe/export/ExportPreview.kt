package org.polyfrost.keyframe.export

import com.mojang.blaze3d.platform.NativeImage
//? if >=1.21.1
import com.mojang.blaze3d.systems.RenderSystem
//? if <1.21.11
/*import org.polyfrost.keyframe.compat.GlDevice*/
import org.polyfrost.keyframe.compat.identifier
//? if <1.21.1 {
/*import org.polyfrost.keyframe.compat.gameWindow
import org.polyfrost.keyframe.compat.open
*///?}
//? if <1.21.11 {
/*import org.polyfrost.keyframe.compat.GpuTexture
import org.polyfrost.keyframe.compat.GpuTextureView
import org.polyfrost.keyframe.compat.TextureFormat
*///?}
//? if >=1.21.1 <1.21.11 {
/*import org.polyfrost.keyframe.compat.getPixel
import org.polyfrost.keyframe.compat.scale
import org.polyfrost.keyframe.compat.setPixelABGR
*///?}
//? if >=26.2 {
import com.mojang.renderpearl.api.GpuFormat
//?} elif >=1.21.11 {
/*import com.mojang.renderpearl.api.textures.TextureFormat
*///?}
//? if >=1.21.11 {
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
//?}
import net.minecraft.client.Minecraft
import kotlin.math.roundToInt

private const val BLACK = 0xFF000000.toInt()
private const val WHITE = -1
private const val MARGIN = 8
private const val GLYPH_SIZE = 8
private const val SPACE_ADVANCE = 4

internal data class Fit(val x: Int, val y: Int, val width: Int, val height: Int)

internal fun fit(sourceWidth: Int, sourceHeight: Int, width: Int, height: Int): Fit {
	val fittedWidth = minOf(width.toLong(), height.toLong() * sourceWidth / sourceHeight).toInt()
	val fittedHeight = minOf(height.toLong(), width.toLong() * sourceHeight / sourceWidth).toInt()
	return Fit((width - fittedWidth) / 2, (height - fittedHeight) / 2, fittedWidth, fittedHeight)
}

internal fun statusLines(frame: Int, total: Int, fps: Double, framesLeftFps: Double, renderMs: Double, readbackMs: Double, ffmpegMs: Double): List<String> {
	val percent = frame * 100L / total
	val lines = mutableListOf("%.1f fps".format(fps), "$percent% done ($frame/$total frames)")
	if (framesLeftFps > 0) {
		val seconds = ((total - frame) / framesLeftFps).roundToInt()
		lines += "%d:%02d left".format(seconds / 60, seconds % 60)
	}
	lines += "render %.0f ms, readback %.0f ms, ffmpeg %.0f ms".format(renderMs, readbackMs, ffmpegMs)
	return lines
}

internal class ExportPreview(private val showFrame: Boolean) : AutoCloseable {
	private val lazyFont = lazy {
		runCatching {
			Minecraft.getInstance().resourceManager.open(identifier("minecraft", "textures/font/ascii.png")).use(NativeImage::read)
		}.getOrNull()
	}
	private val advances by lazy { lazyFont.value?.let(::glyphAdvances) ?: IntArray(0) }
	private var image: NativeImage? = null
	private var texture: GpuTexture? = null

	var view: GpuTextureView? = null
		private set

	fun draw(pixels: ByteArray, frameWidth: Int, frameHeight: Int, hasFrame: Boolean, nv12: Boolean, lines: List<String>) {
		//? if >=26.2 {
		val size = Minecraft.getInstance().windowSurface().currentConfiguration().orElse(null) ?: return
		val width = size.width()
		val height = size.height()
		//?} else {
		/*val width = Export.screenWidth
		val height = Export.screenHeight
		*///?}
		if (width <= 0 || height <= 0) return
		val image = target(width, height)

		image.fillRect(0, 0, width, height, BLACK)
		if (showFrame && hasFrame) drawFrame(image, pixels, frameWidth, frameHeight, nv12)
		drawLines(image, lines)
		//? if >=26.4 {
		image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture!!)
		//?} else
		//RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture!!, image)
	}

	override fun close() {
		view?.close()
		texture?.close()
		image?.close()
		if (lazyFont.isInitialized()) lazyFont.value?.close()
	}

	private fun target(width: Int, height: Int): NativeImage {
		image?.takeIf { it.width == width && it.height == height }?.let { return it }
		view?.close()
		texture?.close()
		image?.close()

		val device = RenderSystem.getDevice()
		val usage = GpuTexture.USAGE_COPY_DST or GpuTexture.USAGE_COPY_SRC or GpuTexture.USAGE_TEXTURE_BINDING or GpuTexture.USAGE_RENDER_ATTACHMENT
		//? if >=26.2 {
		val texture = device.createTexture({ "Keyframe preview" }, usage, GpuFormat.RGBA8_UNORM, width, height, 1, 1)
		//?} else
		/*val texture = device.createTexture({ "Keyframe preview" }, usage, TextureFormat.RGBA8, width, height, 1, 1)*/
		this.texture = texture
		view = device.createTextureView(texture)
		return NativeImage(width, height, false).also { image = it }
	}

	private fun drawFrame(image: NativeImage, pixels: ByteArray, frameWidth: Int, frameHeight: Int, nv12: Boolean) {
		val area = fit(frameWidth, frameHeight, image.width, image.height)
		for (y in 0 until area.height) {
			val sourceY = (y.toLong() * frameHeight / area.height).toInt()
			for (x in 0 until area.width) {
				val sourceX = (x.toLong() * frameWidth / area.width).toInt()
				val abgr = if (nv12) nv12Pixel(pixels, frameWidth, frameHeight, sourceX, sourceY) else rgbPixel(pixels, frameWidth, sourceX, sourceY)
				image.setPixelABGR(area.x + x, area.y + y, abgr)
			}
		}
	}

	private fun advance(char: Char): Int = advances.getOrElse(char.code) { SPACE_ADVANCE }

	private fun lineWidth(line: String): Int = line.sumOf(::advance)

	private fun drawLines(image: NativeImage, lines: List<String>) {
		val font = lazyFont.value ?: return
		val cellWidth = font.width / 16
		val cellHeight = font.height / 16
		val scale = maxOf(1, image.height / 270)
		val glyphSize = GLYPH_SIZE * scale
		val lineHeight = (GLYPH_SIZE + 2) * scale
		val panelWidth = minOf(image.width, MARGIN * 2 + lines.maxOf(::lineWidth) * scale)
		val panelHeight = minOf(image.height, MARGIN * 2 + lines.size * lineHeight)
		image.fillRect(0, image.height - panelHeight, panelWidth, panelHeight, BLACK)

		lines.forEachIndexed { row, line ->
			var lineX = MARGIN
			for (char in line) {
				if (char.code < 256) {
					val glyphX = char.code % 16 * cellWidth
					val glyphY = char.code / 16 * cellHeight
					for (y in 0 until glyphSize) for (x in 0 until glyphSize) {
						val columns = sourceSpan(x, cellWidth, glyphSize)
						if (sourceSpan(y, cellHeight, glyphSize).none { sy -> columns.any { sx -> font.getPixel(glyphX + sx, glyphY + sy) ushr 24 != 0 } }) continue
						val px = lineX + x
						val py = image.height - 1 - (MARGIN + row * lineHeight + y)
						if (px in 0 until image.width && py in 0 until image.height) image.setPixelABGR(px, py, WHITE)
					}
				}
				lineX += advance(char) * scale
			}
		}
	}
}

internal fun sourceSpan(pixel: Int, cell: Int, glyphSize: Int): IntRange {
	val start = pixel * cell / glyphSize
	return start..maxOf(start, (pixel + 1) * cell / glyphSize - 1)
}

private fun glyphAdvances(font: NativeImage): IntArray {
	val cellWidth = font.width / 16
	val cellHeight = font.height / 16
	return IntArray(256) { code ->
		val glyphX = code % 16 * cellWidth
		val glyphY = code / 16 * cellHeight
		val last = (cellWidth - 1 downTo 0).firstOrNull { x -> (0 until cellHeight).any { y -> font.getPixel(glyphX + x, glyphY + y) ushr 24 != 0 } }
		if (last == null) SPACE_ADVANCE else ((last + 1) * GLYPH_SIZE + cellWidth - 1) / cellWidth + 1
	}
}

private fun rgbPixel(pixels: ByteArray, width: Int, x: Int, y: Int): Int {
	val i = (y * width + x) * 4
	return abgr(pixels[i].toInt() and 0xFF, pixels[i + 1].toInt() and 0xFF, pixels[i + 2].toInt() and 0xFF)
}

internal fun nv12Pixel(pixels: ByteArray, width: Int, height: Int, x: Int, glY: Int): Int {
	val y = height - 1 - glY
	val luma = ((pixels[y * width + x].toInt() and 0xFF) - 16) * 1.164383f
	val chroma = width * height + y / 2 * width + x / 2 * 2
	val u = (pixels[chroma].toInt() and 0xFF) - 128
	val v = (pixels[chroma + 1].toInt() and 0xFF) - 128
	return abgr(
		Math.clamp((luma + 1.792741f * v).toLong(), 0, 255),
		Math.clamp((luma - 0.213249f * u - 0.532909f * v).toLong(), 0, 255),
		Math.clamp((luma + 2.112402f * u).toLong(), 0, 255),
	)
}

private fun abgr(r: Int, g: Int, b: Int): Int = BLACK or (b shl 16) or (g shl 8) or r
