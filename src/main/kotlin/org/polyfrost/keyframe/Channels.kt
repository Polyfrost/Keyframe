package org.polyfrost.keyframe

import net.fabricmc.loader.api.FabricLoader
import net.minecraft.util.Util
import org.polyfrost.keyframe.playback.Keyframe
import org.polyfrost.keyframe.playback.decodeCamera
import org.polyfrost.keyframe.recording.Recorder
import org.polyfrost.keyframe.recording.ReplayRecord
import org.slf4j.LoggerFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.function.BiConsumer
import java.util.function.BooleanSupplier
import java.util.function.Consumer
import java.util.function.Function
import java.util.function.LongSupplier
import java.util.function.Supplier

object Channels {
	private val LOGGER = LoggerFactory.getLogger(KeyframeMod.MOD_ID)

	private val samplers = ConcurrentHashMap<String, Supplier<String?>>()
	private val written = HashMap<String, String?>()
	private val replayed = ConcurrentHashMap<String, String>()
	private val held = ArrayDeque<Held>()
	private var frame: ReplayRecord? = null

	fun install() {
		val share = FabricLoader.getInstance().objectShare
		share.put("keyframe:register_channel", BiConsumer<String, Supplier<String?>>(::register))
		share.put("keyframe:unregister_channel", Consumer<String>(::unregister))
		share.put("keyframe:write_channel", Consumer<String>(Recorder::writeChannel))
		share.put("keyframe:channel", Function<String, String?> { id -> if (Keyframe.active) replayed(id) else null })
		share.put("keyframe:replaying", BooleanSupplier { Keyframe.active })
		share.put("keyframe:nanos", LongSupplier { Util.getNanos() })
	}

	internal fun register(id: String, sampler: Supplier<String?>) {
		samplers[id] = sampler
	}

	internal fun unregister(id: String) {
		samplers.remove(id)
	}

	internal fun sample(write: (ByteArray) -> Unit) {
		for ((id, sampler) in samplers) sample(id, sampler, write)
	}

	internal fun sample(id: String, write: (ByteArray) -> Unit) {
		sample(id, samplers[id] ?: return, write)
	}

	private fun sample(id: String, sampler: Supplier<String?>, write: (ByteArray) -> Unit) {
		try {
			val value = sampler.get()
			if (written.containsKey(id) && written[id] == value) return
			write(encodeChannel(id, value))
			written[id] = value
		} catch (e: Exception) {
			LOGGER.warn("Channel {} failed to sample, dropping it", id, e)
			samplers.remove(id)
		}
	}

	internal fun resetWritten() = written.clear()

	internal fun onFrame(record: ReplayRecord) {
		frame = record
	}

	/**
	 * A value written after a frame of its own tick was drawn belongs to that frame, so it waits until playback gets there.
	 * A channel's first value has nothing to show in the meantime, so it applies at once.
	 */
	internal fun onRecord(record: ReplayRecord) {
		val (id) = decodeChannel(record.payload) ?: return
		val time = frame?.takeIf { it.tick == record.tick && replayed.containsKey(id) }?.let(::decodeCamera)?.time
		if (time == null) apply(record) else held += Held(record, time)
	}

	internal fun showUntil(time: Double) {
		while (held.isNotEmpty() && held.first().time <= time) apply(held.removeFirst().record)
	}

	internal fun replayed(id: String): String? = replayed[id]

	internal fun settle() = showUntil(Double.POSITIVE_INFINITY)

	private fun apply(record: ReplayRecord) {
		val (id, value) = decodeChannel(record.payload) ?: return
		if (value == null) replayed.remove(id) else replayed[id] = value
	}

	internal fun clearReplayed() {
		replayed.clear()
		held.clear()
		frame = null
	}

	private class Held(val record: ReplayRecord, val time: Double)
}

internal fun encodeChannel(id: String, value: String?): ByteArray {
	val bytes = ByteArrayOutputStream()
	DataOutputStream(bytes).use {
		it.writeUTF(id)
		val bytes = value?.toByteArray(Charsets.UTF_8)
		it.writeInt(bytes?.size ?: -1)
		if (bytes != null) it.write(bytes)
	}
	return bytes.toByteArray()
}

internal fun decodeChannel(payload: ByteArray): Pair<String, String?>? = try {
	DataInputStream(ByteArrayInputStream(payload)).use {
		val id = it.readUTF()
		val length = it.readInt()
		id to if (length < 0) null else String(it.readNBytes(length).also { bytes -> if (bytes.size != length) throw IOException("Truncated channel") }, Charsets.UTF_8)
	}
} catch (_: IOException) {
	null
}
