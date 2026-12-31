package org.polyfrost.keyframe.export

import net.minecraft.client.Minecraft
//? if >1.8.9 {
import net.minecraft.client.sounds.SoundEngineExecutor
//?}
import net.minecraft.sounds.SoundSource
//? if 1.8.9 {
/*import net.minecraft.client.sounds.SoundEngine
import org.polyfrost.keyframe.mixin.Mixin_Source_Audio
import org.lwjgl.openal.AL
import org.lwjgl.openal.AL10
import org.lwjgl.openal.ALC
*///?}
import org.lwjgl.openal.ALC10
import org.lwjgl.openal.SOFTLoopback
import org.lwjgl.system.MemoryStack
//? if 1.8.9 {
/*import paulscode.sound.Library
import paulscode.sound.SoundSystemConfig
import paulscode.sound.libraries.ChannelLWJGLOpenAL
*///?}
import java.nio.IntBuffer
import java.util.UUID
import java.nio.channels.FileChannel
import java.util.concurrent.CompletableFuture
//? if >1.8.9 {
import java.util.concurrent.ExecutionException
//?}
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
//? if >1.8.9 {
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicBoolean

private const val SOUND_THREAD_TIMEOUT_NANOS = 10_000_000_000L
//?} else {

/*private const val START_TIMEOUT_MILLIS = 5000L
private const val STREAM_WAIT_NANOS = 250_000_000L
private const val MIN_STREAM_BUFFERS = 2
*///?}

object AudioCapture {
    @JvmStatic
    var armed = false
        private set

    //? if >1.8.9 {
    @JvmStatic
    var switching = false
        private set

    @JvmStatic
    var executor: SoundEngineExecutor? = null

    private var device = 0L
    private val loads = ArrayDeque<CompletableFuture<*>>()

    fun arm() {
        armed = true
        reload()
    //?} else {
    /*private var device = 0L
    private var context = 0L

    private var commandQueue: List<*>? = null
    private var library: Library? = null

    @JvmStatic
    var soundFixExecutor: Executor? = null

    @JvmStatic
    fun attach(commandQueue: List<*>?, library: Library?) {
        this.commandQueue = commandQueue
        this.library = library
    }

    private val engine: SoundEngine get() = (Minecraft.getInstance().soundManager).engine

    fun arm() {
        check(runCatching { SOFTLoopback::class.java }.isSuccess) {
            "Exporting audio on 1.8.9 needs Pylon, or turn audio off"
        }
        armed = true
        restartSound()
    *///?}
        if (device == 0L) {
            disarm()
            error("OpenAL could not open a loopback device")
        }
    }

    fun disarm() {
        if (!armed) return
        armed = false
        //? if >1.8.9 {
        device = 0L
        loads.clear()
        reload()
    }

    private fun startedExecutor() = checkNotNull(executor) { "The sound engine has not started yet" }

    private fun reload() {
        switching = true
        try {
            Minecraft.getInstance().soundManager.reload()
            runOnce(startedExecutor(), SOUND_THREAD_TIMEOUT_NANOS) {}
        } finally {
            switching = false
        }
    }

    @JvmStatic
    fun openDevice(): Long {
        device = SOFTLoopback.alcLoopbackOpenDeviceSOFT(null as CharSequence?)
        check(device != 0L) { "alcLoopbackOpenDeviceSOFT failed" }
        return device
    }
        //?} else {
        /*if (soundFixExecutor != null) device = 0L
        restartSound()
    }

    private fun restartSound() {
        val engine = engine
        engine.reload()
        if (soundFixExecutor != null) return
        val deadline = System.currentTimeMillis() + START_TIMEOUT_MILLIS
        while (!engine.started && System.currentTimeMillis() < deadline) Thread.sleep(10)
    }

    @JvmStatic
    fun open() {
        val device = openLoopback()
        context = MemoryStack.stackPush().use { ALC10.alcCreateContext(device, attributes(it, it.ints(0))) }
        check(context != 0L) { "alcCreateContext failed" }
        ALC10.alcMakeContextCurrent(context)
        AL.createCapabilities(ALC.createCapabilities(device))
        this.device = device
    }

    @JvmStatic
    fun openSoundFix(): Long = openLoopback().also { device = it }
        *///?}

    @JvmStatic
    fun attributes(stack: MemoryStack, base: IntBuffer): IntBuffer {
        val attributes = stack.mallocInt(base.remaining() + 6)
        attributes.put(SOFTLoopback.ALC_FORMAT_CHANNELS_SOFT).put(SOFTLoopback.ALC_STEREO_SOFT)
        attributes.put(SOFTLoopback.ALC_FORMAT_TYPE_SOFT).put(SOFTLoopback.ALC_FLOAT_SOFT)
        attributes.put(ALC10.ALC_FREQUENCY).put(AUDIO_SAMPLE_RATE.toInt())
        return attributes.put(base).flip()
    }

    //? if >1.8.9 {
    @JvmStatic
    fun trackLoad(load: CompletableFuture<*>): CompletableFuture<*> {
        if (armed) loads.addLast(load)
        return load
    //?} else {
    /*private fun openLoopback(): Long {
        val device = SOFTLoopback.alcLoopbackOpenDeviceSOFT(null as CharSequence?)
        check(device != 0L) { "alcLoopbackOpenDeviceSOFT failed" }
        return device
    }

    @JvmStatic
    fun close(): Boolean {
        if (device == 0L) return false
        ALC10.alcMakeContextCurrent(0L)
        ALC10.alcDestroyContext(context)
        ALC10.alcCloseDevice(device)
        AL.setCurrentProcess(null)
        device = 0L
        context = 0L
        return true
    *///?}
    }

    fun onSoundThread(task: Runnable) {
        //? if >1.8.9 {
        executor?.execute(task)
    }

    fun entityPosition(id: UUID): DoubleArray? =
        runCatching { Minecraft.getInstance().level?.entitiesForRendering()?.firstOrNull { it.uuid == id }?.eyePosition }.getOrNull()?.let { doubleArrayOf(it.x, it.y, it.z) }

    fun voiceGain(): Float =
        //? if >=1.21.11 {
        Minecraft.getInstance().options.getFinalSoundSourceVolume(SoundSource.VOICE)
        //?} else {
        /*Minecraft.getInstance().options.getSoundSourceVolume(SoundSource.VOICE)
        *///?}

    @JvmStatic
    fun tick() {
        if (armed && device != 0L && !Export.active) render(TICK_SAMPLES, null)
    }

    fun render(samples: Int, output: FileChannel?) {
        for (load in loads) {
            try {
                load.join()
            } catch (_: Exception) {
                // a sound that fails to load just stays silent
            }
        }
        loads.clear()
        runOnce(startedExecutor(), SOUND_THREAD_TIMEOUT_NANOS) {
            renderLoopback(device, samples, output)
        }
    }
}

internal fun runOnce(executor: Executor, timeoutNanos: Long, task: () -> Unit) {
    val claimed = AtomicBoolean()
    val done = CompletableFuture<Unit>()
    val run = Runnable {
        if (claimed.compareAndSet(false, true)) {
            try {
                task()
                done.complete(Unit)
            } catch (e: Throwable) {
                done.completeExceptionally(e)
            }
        }
    }
    val deadline = System.nanoTime() + timeoutNanos
    while (true) {
        if (!claimed.get()) executor.execute(run)
        try {
            return done.get(50, TimeUnit.MILLISECONDS)
        } catch (_: TimeoutException) {
            check(claimed.get() || System.nanoTime() < deadline) { "The sound thread stopped running tasks" }
        } catch (e: ExecutionException) {
            throw e.cause ?: e
        }
    }
}
        //?} else {
        /*soundFixExecutor?.execute(task) ?: synchronized(SoundSystemConfig.THREAD_SYNC) { task.run() }
    }

    fun entityPosition(id: UUID): DoubleArray? = null

    fun voiceGain(): Float = Minecraft.getInstance().options.getSoundCategoryVolume(SoundSource.UI)

    @JvmStatic
    fun tick() {
        if (armed && device != 0L && !Export.active) render(TICK_SAMPLES, null)
    }

    fun render(samples: Int, output: FileChannel?) {
        soundFixExecutor?.let {
            CompletableFuture.runAsync({ renderLoopback(device, samples, output) }, it).get(START_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
            return
        }
        val deadline = System.currentTimeMillis() + START_TIMEOUT_MILLIS
        while (commandQueue?.isEmpty() == false && System.currentTimeMillis() < deadline) Thread.onSpinWait()
        awaitStreams()
        synchronized(SoundSystemConfig.THREAD_SYNC) {
            renderLoopback(device, samples, output)
        }
    }

    private fun awaitStreams() {
        val streams = synchronized(SoundSystemConfig.THREAD_SYNC) {
            library?.sources?.values?.filter { it.toStream && it.playing() }.orEmpty()
        }
        val deadline = System.nanoTime() + STREAM_WAIT_NANOS
        for (stream in streams) {
            val id = (stream.channel as? ChannelLWJGLOpenAL)?.ALSource?.get(0) ?: continue
            val codec = (stream as Mixin_Source_Audio).`keyframe$getCodec`()
            while (buffered(id) < MIN_STREAM_BUFFERS && codec?.endOfStream() == false && System.nanoTime() < deadline) {
                Thread.sleep(1)
            }
        }
    }

    private fun buffered(source: Int) = AL10.alGetSourcei(source, AL10.AL_BUFFERS_QUEUED) - AL10.alGetSourcei(source, AL10.AL_BUFFERS_PROCESSED)
}
        *///?}
