package org.polyfrost.keyframe

import net.fabricmc.loader.api.FabricLoader
import net.minecraft.util.Util
import org.polyfrost.keyframe.playback.Keyframe
import org.polyfrost.keyframe.recording.Recorder
import org.polyfrost.keyframe.recording.ReplayFile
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

	/** This tick's changes that were written on a frame. They stay here for the whole tick because a slowed export can step back within it. */
	@Volatile
	private var timed = emptyList<ChannelChange>()

	@Volatile
	internal var frameTime = 0.0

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
		for ((id, sampler) in samplers) sample(id, sampler, null, write)
	}

	internal fun sample(id: String, partial: Float?, write: (ByteArray) -> Unit) {
		sample(id, samplers[id] ?: return, partial, write)
	}

	private fun sample(id: String, sampler: Supplier<String?>, partial: Float?, write: (ByteArray) -> Unit) {
		try {
			val value = sampler.get()
			if (written.containsKey(id) && written[id] == value) return
			write(encodeChannel(id, value, partial))
			written[id] = value
		} catch (e: Exception) {
			LOGGER.warn("Channel {} failed to sample, dropping it", id, e)
			samplers.remove(id)
		}
	}

	internal fun resetWritten() = written.clear()

	internal fun onRecord(record: ReplayRecord) {
		val change = readChannel(record) ?: return
		if (timed.any { it.time <= record.tick }) {
			timed.forEach { if (it.time <= record.tick) apply(it) }
			timed = timed.filter { it.time > record.tick }.ifEmpty { emptyList() }
		}
		// a world snapshot samples every channel again in the middle of a tick, and that value must not go under an older timed one
		val time = maxOf(change.time, timed.lastOrNull { it.id == change.id }?.time ?: 0.0)
		if (time > record.tick) timed += ChannelChange(change.id, change.value, time) else apply(change)
	}

	internal fun replayed(id: String): String? {
		val change = timed.lastOrNull { it.time <= frameTime && it.id == id } ?: return replayed[id]
		return change.value
	}

	internal fun save() = ChannelState(HashMap(replayed), timed)

	internal fun restore(state: ChannelState) {
		clearReplayed()
		replayed.putAll(state.replayed)
		timed = state.timed
	}

	private fun apply(change: ChannelChange) {
		if (change.value == null) replayed.remove(change.id) else replayed[change.id] = change.value
	}

	internal fun clearReplayed() {
		replayed.clear()
		timed = emptyList()
	}
}

internal class ChannelState(val replayed: Map<String, String>, val timed: List<ChannelChange>)

internal class ChannelChange(val id: String, val value: String?, val time: Double)

/** [partial] is how far into its tick the frame was that the value was written on, or null for one sampled once per tick. */
internal fun encodeChannel(id: String, value: String?, partial: Float? = null): ByteArray {
	val bytes = ByteArrayOutputStream()
	DataOutputStream(bytes).use {
		it.writeUTF(id)
		val bytes = value?.toByteArray(Charsets.UTF_8)
		it.writeInt(bytes?.size ?: -1)
		if (bytes != null) it.write(bytes)
		if (partial != null) it.writeFloat(partial)
	}
	return bytes.toByteArray()
}

internal fun decodeChannel(payload: ByteArray): Pair<String, String?>? =
	readChannel(ReplayRecord(ReplayFile.CHANNEL, 0, payload))?.let { it.id to it.value }

private fun readChannel(record: ReplayRecord): ChannelChange? = try {
	DataInputStream(ByteArrayInputStream(record.payload)).use {
		val id = it.readUTF()
		val length = it.readInt()
		val value = if (length < 0) null else String(it.readNBytes(length).also { bytes -> if (bytes.size != length) throw IOException("Truncated channel") }, Charsets.UTF_8)
		val partial = if (it.available() >= Float.SIZE_BYTES) it.readFloat() else 0f
		ChannelChange(id, value, record.tick + partial.toDouble())
	}
} catch (_: IOException) {
	null
}
