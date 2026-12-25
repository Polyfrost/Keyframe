package org.polyfrost.keyframe.playback

import org.polyfrost.keyframe.KeyframeMod
import org.polyfrost.keyframe.recording.Recorder
import org.polyfrost.keyframe.recording.ReplayFile
import org.polyfrost.keyframe.recording.ReplayReader
import org.polyfrost.keyframe.recording.ReplayRecord
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Node
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.applyShareCode
import org.polyfrost.oneconfig.api.config.v1.toShareCode
import org.slf4j.LoggerFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.nio.file.Path
import java.util.function.BooleanSupplier

private const val PREFIX = ""

internal class ConfigChange(val tick: Int, val tree: String, val before: String, val after: String)

internal fun encodeConfigChange(tree: String, before: String, after: String): ByteArray {
	val bytes = ByteArrayOutputStream()
	DataOutputStream(bytes).run {
		writeText(tree)
		writeText(before)
		writeText(after)
	}
	return bytes.toByteArray()
}

internal fun decodeConfigChange(record: ReplayRecord): ConfigChange? = try {
	DataInputStream(ByteArrayInputStream(record.payload)).run { ConfigChange(record.tick, readText(), readText(), readText()) }
} catch (_: IOException) {
	null
}

private fun Tree.holds(node: Node): Boolean {
	var found = false
	onAll { _, child -> if (!found && (child === node || (child is Tree && child.holds(node)))) found = true }
	return found
}

internal fun walkConfigChanges(changes: List<ConfigChange>, applied: Int, tick: Int, apply: (tree: String, code: String) -> Unit): Int {
	var at = applied
	while (at < changes.size && changes[at].tick <= tick) changes[at++].let { apply(it.tree, it.after) }
	while (at > 0 && changes[at - 1].tick > tick) changes[--at].let { apply(it.tree, it.before) }
	return at
}

private fun tree(id: String): Tree? = ConfigManager.active().trees().firstOrNull { it.id == id }

object ConfigReplay {
	private val logger = LoggerFactory.getLogger(KeyframeMod.MOD_ID)

	private var changes = emptyList<ConfigChange>()
	private var live = emptyMap<String, String>()
	private var applied = 0

	@JvmStatic
	fun record(property: Property<*>, set: BooleanSupplier): Boolean {
		if (ScreenReplay.clicking) return true
		if (!Recorder.writing) return set.asBoolean
		val tree = ConfigManager.active().trees().firstOrNull { it.holds(property) }
		val id = tree?.id ?: return set.asBoolean
		val only: (Property<*>) -> Boolean = { it === property }
		val before = tree.toShareCode(PREFIX, only)
		val cancelled = set.asBoolean
		val after = tree.toShareCode(PREFIX, only)
		if (before != after) Recorder.writeConfigChange(encodeConfigChange(id, before, after))
		return cancelled
	}

	fun begin(file: Path, protocol: Int) {
		changes = try {
			ReplayReader(file, protocol).use { reader ->
				generateSequence { reader.next { type, _ -> type == ReplayFile.CONFIG_CHANGE } }
					.filter { it.type == ReplayFile.CONFIG_CHANGE }
					.mapNotNull(::decodeConfigChange)
					.toList()
			}
		} catch (e: IOException) {
			logger.warn("Could not read the recorded config changes", e)
			emptyList()
		}
		live = changes.map { it.tree }.distinct().mapNotNull { id -> tree(id)?.let { id to it.toShareCode(PREFIX) } }.toMap()
		applied = changes.size
		at(Int.MIN_VALUE)
	}

	fun at(tick: Int) {
		applied = walkConfigChanges(changes, applied, tick, ::apply)
	}

	fun end() {
		live.forEach(::apply)
		changes = emptyList()
		live = emptyMap()
		applied = 0
	}

	private fun apply(id: String, code: String) {
		tree(id)?.applyShareCode(code, PREFIX)
	}
}
