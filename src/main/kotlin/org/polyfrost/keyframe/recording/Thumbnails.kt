package org.polyfrost.keyframe.recording

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
//? if >=1.21.1
import com.mojang.blaze3d.systems.RenderSystem
//? if <1.21.11
/*import org.polyfrost.keyframe.compat.GlDevice*/
//? if >=1.21.11 {
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.commands.GpuFence
import com.mojang.renderpearl.api.textures.GpuTexture
//?}
import net.minecraft.client.Minecraft
import org.polyfrost.keyframe.KeyframeMod
import org.polyfrost.keyframe.compat.supportsGl32
//? if <1.21.1 {
/*import org.polyfrost.keyframe.compat.execute
import org.polyfrost.keyframe.compat.tick
*///?}
//? if <1.21.11 {
/*import org.polyfrost.keyframe.compat.GpuBuffer
import org.polyfrost.keyframe.compat.GpuFence
import org.polyfrost.keyframe.compat.GpuTexture
*///?}
//? if <26.2 {
/*import org.polyfrost.keyframe.compat.overlay
*///?}
//? if >=1.21.1 <1.21.11 {
/*import org.polyfrost.keyframe.compat.init
*///?}
//? if >=1.21.11 <26.2 {
/*import org.polyfrost.keyframe.compat.map
*///?}
import org.polyfrost.keyframe.editor.TICKS_PER_SECOND
import org.polyfrost.keyframe.export.Export
import org.polyfrost.keyframe.playback.FreeCamera
import org.polyfrost.keyframe.playback.Keyframe
import org.slf4j.LoggerFactory
import java.awt.image.BufferedImage
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO
import kotlin.math.abs

private val LOGGER = LoggerFactory.getLogger(KeyframeMod.MOD_ID)

internal const val THUMBNAIL_TICKS = 5 * TICKS_PER_SECOND
private const val THUMBNAIL_HEIGHT = 72
private const val MAX_THUMBNAIL_WIDTH = 160
private const val SAMPLES = 3
private const val MAX_JPEG_BYTES = 1 shl 20
private const val PACKS_TICK = -1
private const val STOP_TIMEOUT_SECONDS = 2L

class Thumbnail(val tick: Int, val jpeg: ByteArray, val packs: Int = 0)

internal fun decodeThumbnail(payload: ByteArray): Thumbnail? {
    if (payload.size <= Int.SIZE_BYTES) return null
    return Thumbnail(ByteBuffer.wrap(payload).int, payload.copyOfRange(Int.SIZE_BYTES, payload.size))
}

internal fun thumbnailSize(width: Int, height: Int): Pair<Int, Int> =
    (width * THUMBNAIL_HEIGHT / maxOf(height, 1)).coerceIn(1, MAX_THUMBNAIL_WIDTH) to THUMBNAIL_HEIGHT

internal fun downscale(pixels: ByteBuffer, width: Int, height: Int, outWidth: Int, outHeight: Int): IntArray {
    val out = IntArray(outWidth * outHeight)
    for (y in 0 until outHeight) for (x in 0 until outWidth) {
        var r = 0
        var g = 0
        var b = 0
        for (sy in 0 until SAMPLES) for (sx in 0 until SAMPLES) {
            val px = ((x * SAMPLES + sx) * width.toLong() / (outWidth * SAMPLES)).toInt()
            val py = height - 1 - ((y * SAMPLES + sy) * height.toLong() / (outHeight * SAMPLES)).toInt()
            val i = (py * width + px) * 4
            r += pixels.get(i).toInt() and 0xFF
            g += pixels.get(i + 1).toInt() and 0xFF
            b += pixels.get(i + 2).toInt() and 0xFF
        }
        val n = SAMPLES * SAMPLES
        out[y * outWidth + x] = (r / n shl 16) or (g / n shl 8) or (b / n)
    }
    return out
}

internal fun thumbnailFile(recording: Path): Path = recording.resolveSibling("${recording.fileName}.thumbs")

internal fun readThumbnails(file: Path): List<Thumbnail> {
    if (!Files.exists(file)) return emptyList()
    val thumbnails = mutableListOf<Thumbnail>()
    var packs = 0
    try {
        DataInputStream(BufferedInputStream(Files.newInputStream(file))).use { input ->
            while (true) {
                val tick = input.readInt()
                val length = input.readInt()
                if (length !in 1..MAX_JPEG_BYTES) break
                val bytes = ByteArray(length).also(input::readFully)
                if (tick == PACKS_TICK) packs = ByteBuffer.wrap(bytes).int else thumbnails += Thumbnail(tick, bytes, packs)
            }
        }
    } catch (_: EOFException) {
    } catch (e: IOException) {
        LOGGER.warn("Could not read thumbnails from {}", file, e)
    }
    return thumbnails
}

internal fun appendThumbnail(file: Path, thumbnail: Thumbnail) {
    DataOutputStream(BufferedOutputStream(Files.newOutputStream(file, StandardOpenOption.CREATE, StandardOpenOption.APPEND))).use {
        it.writeInt(PACKS_TICK)
        it.writeInt(Int.SIZE_BYTES)
        it.writeInt(thumbnail.packs)
        it.writeInt(thumbnail.tick)
        it.writeInt(thumbnail.jpeg.size)
        it.write(thumbnail.jpeg)
    }
}

internal fun thumbnailAt(thumbnails: List<Thumbnail>, tick: Int): Thumbnail? {
    val found = thumbnails.binarySearchBy(tick) { it.tick }
    if (found >= 0) return thumbnails[found]
    val nearest = listOfNotNull(thumbnails.getOrNull(-found - 2), thumbnails.getOrNull(-found - 1)).minByOrNull { abs(it.tick - tick) }
    return nearest?.takeIf { abs(it.tick - tick) < THUMBNAIL_TICKS }
}

internal fun thumbnailOrLatest(thumbnails: List<Thumbnail>, tick: Int): Thumbnail? {
    if (thumbnails.isEmpty()) return null
    return thumbnailAt(thumbnails, tick) ?: thumbnails[maxOf(-thumbnails.binarySearchBy(tick) { it.tick } - 2, 0)]
}

object Thumbnails {
    private class Pending(val fence: GpuFence, val file: Path, val tick: Int, val packs: Int, val width: Int, val height: Int)

    private val lists = HashMap<Pair<Path, Int>, MutableList<Thumbnail>>()
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "Keyframe Thumbnails").apply { isDaemon = true } }
    private var pending: Pending? = null
    private var busy = false
    private var readback: GpuBuffer? = null
    private var readbackBytes = 0L
    private var failed = false
    private var lastRecorded: Pair<Path, Int>? = null
    private var packs by mutableIntStateOf(selectedPacks())

    var revision by mutableIntStateOf(0)
        private set

    val working: Boolean
        get() = !failed && supportsGl32() && Minecraft.getInstance().gui.overlay() == null

    private fun selectedPacks(): Int = Minecraft.getInstance().options.resourcePacks.hashCode()

    internal fun packsChanged(): Boolean {
        if (!working || packs == selectedPacks()) return false
        packs = selectedPacks()
        return true
    }

    fun of(info: RecordingInfo): List<Thumbnail> {
        revision
        return lists.getOrPut(info.path to packs) { info.thumbnails.filterTo(mutableListOf()) { it.packs == packs } }
    }

    fun forget(file: Path) {
        lists.keys.removeIf { it.first == file }
    }

    internal fun offer(texture: GpuTexture) {
        pending?.let(::collect)
        if (!working || busy || packs != selectedPacks() || !Keyframe.previewing || !Keyframe.settled || FreeCamera.current != null) return
        val file = Keyframe.file ?: return
        val list = lists[file to packs] ?: return
        val tick = Keyframe.tick
        if (thumbnailAt(list, tick) != null || !Export.ready()) return
        start(texture, file, tick, packs)
    }

    internal fun offerRecording(texture: GpuTexture) {
        pending?.let(::collect)
        val file = Recorder.file ?: return
        val tick = Recorder.currentTick
        if (!working || busy || Keyframe.active || Minecraft.getInstance().level == null) return
        lastRecorded?.let { (lastFile, lastTick) -> if (lastFile == file && tick - lastTick in 0 until THUMBNAIL_TICKS) return }
        if (!Export.ready()) return
        lastRecorded = file to tick
        start(texture, file, tick, selectedPacks())
    }

    /** Waits for the worker to stop reading mapped GPU memory, which the game frees right after it stops. */
    fun stop() {
        failed = true
        pending = null
        runCatching { worker.submit {}.get(STOP_TIMEOUT_SECONDS, TimeUnit.SECONDS) }
            .onFailure { LOGGER.warn("Timeline thumbnails did not finish before the game closed", it) }
    }

    private fun start(texture: GpuTexture, file: Path, tick: Int, packs: Int) {
        try {
            capture(texture, file, tick, packs)
        } catch (e: RuntimeException) {
            LOGGER.warn("Could not capture timeline thumbnails", e)
            failed = true
        }
    }

    private fun capture(texture: GpuTexture, file: Path, tick: Int, packs: Int) {
        val width = texture.getWidth(0)
        val height = texture.getHeight(0)
        if (width <= 0 || height <= 0) return
        val bytes = width.toLong() * height * 4
        val buffer = readback?.takeIf { readbackBytes == bytes } ?: RenderSystem.getDevice().createBuffer(
            { "Keyframe thumbnail" },
            GpuBuffer.USAGE_MAP_READ or GpuBuffer.USAGE_COPY_DST,
            //? if >=1.21.11 {
            bytes,
            //?} else
            /*bytes.toInt(),*/
        ).also {
            readback?.close()
            readback = it
            readbackBytes = bytes
        }
        val encoder = RenderSystem.getDevice().createCommandEncoder()
        //? if >=26.4 {
        encoder.copyTextureToBuffer(texture, buffer, 0L, 0)
        //?} elif >=1.21.11 {
        /*encoder.copyTextureToBuffer(texture, buffer, 0L, Runnable {}, 0)
        *///?} else
        /*encoder.copyTextureToBuffer(texture, buffer, 0, Runnable {}, 0)*/
        pending = Pending(encoder.createFence(), file, tick, packs, width, height)
        busy = true
    }

    private fun collect(job: Pending) {
        if (!job.fence.awaitCompletion(0L)) return
        pending = null
        job.fence.close()
        val buffer = readback ?: return run { busy = false }
        val (outWidth, outHeight) = thumbnailSize(job.width, job.height)
        val view = buffer.map(true, false)
        val mc = Minecraft.getInstance()
        worker.execute {
            val thumbnail = runCatching { Thumbnail(job.tick, encode(downscale(view.data(), job.width, job.height, outWidth, outHeight), outWidth, outHeight), job.packs) }
                .onFailure { LOGGER.warn("Could not encode a thumbnail for {}", job.file, it) }
                .getOrNull()
            if (thumbnail != null) {
                try {
                    appendThumbnail(thumbnailFile(job.file), thumbnail)
                } catch (e: IOException) {
                    LOGGER.warn("Could not save a thumbnail for {}", job.file, e)
                }
            }
            mc.execute {
                view.close()
                busy = false
                val list = lists[job.file to job.packs]
                if (thumbnail == null || list == null) return@execute
                val at = list.binarySearchBy(thumbnail.tick) { it.tick }
                list.add(if (at < 0) -at - 1 else at, thumbnail)
                revision++
            }
        }
    }

    private fun encode(pixels: IntArray, width: Int, height: Int): ByteArray {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        image.setRGB(0, 0, width, height, pixels, 0, width)
        val bytes = ByteArrayOutputStream()
        check(ImageIO.write(image, "jpg", bytes)) { "no JPEG writer" }
        return bytes.toByteArray()
    }
}
