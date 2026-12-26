package org.polyfrost.keyframe.playback

import com.google.gson.Gson
import com.google.gson.JsonObject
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
import java.util.Base64
import java.util.function.BooleanSupplier
import java.util.zip.GZIPInputStream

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

private fun Tree.changed(from: JsonObject, to: JsonObject): List<Property<*>> = buildList {
	onAll { key, node ->
		if (node is Tree) addAll(node.changed(from.getAsJsonObject(key) ?: JsonObject(), to.getAsJsonObject(key) ?: JsonObject()))
		else if (node is Property<*> && from[key] != to[key]) add(node)
	}
}

private fun values(code: String): JsonObject =
	Gson().fromJson(GZIPInputStream(ByteArrayInputStream(Base64.getDecoder().decode(code))).reader(), JsonObject::class.java)

internal class LiveConfig(val tree: Tree) {
	private var shown = tree.toShareCode(PREFIX)
	private val codes = arrayListOf(shown)

	@Volatile
	var unsaved = false

	/** Anything that differs from what the replay last showed was changed by the user, or by a mod for them. */
	fun keepEdits() {
		val now = tree.toShareCode(PREFIX)
		if (now == shown) return
		val edited = tree.changed(values(shown), values(now))
		codes += tree.toShareCode(PREFIX) { property -> edited.any { it === property } }
		shown = now
	}

	fun show(code: String) {
		tree.applyShareCode(code, PREFIX)
	}

	fun shown() {
		shown = tree.toShareCode(PREFIX)
	}

	fun restore() {
		keepEdits()
		codes.forEach(::show)
	}
}

private fun tree(id: String): Tree? = ConfigManager.active().trees().firstOrNull { it.id == id }

object ConfigReplay {
	private val logger = LoggerFactory.getLogger(KeyframeMod.MOD_ID)

	private var changes = emptyList<ConfigChange>()
	@Volatile
	private var live = emptyMap<String, LiveConfig>()
	private var applied = 0

	init {
		ConfigManager.addProfileChangeListener(object : ConfigManager.ProfileChangeListener {
			override fun onProfileChanged(newProfile: String) = Unit

			// the live values belong to the profile being left, and must reach its files before they are moved or replaced
			override fun onProfileSaving(profile: String) = end()

			override fun onProfileUnloading(profile: String) = end()
		})
	}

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
		live = changes.map { it.tree }.distinct().mapNotNull { id -> tree(id)?.let { id to LiveConfig(it) } }.toMap()
		applied = changes.size
		at(Int.MIN_VALUE)
	}

	fun at(tick: Int) {
		if (walkConfigChanges(changes, applied, tick) { _, _ -> } == applied) return
		live.values.forEach(LiveConfig::keepEdits)
		applied = walkConfigChanges(changes, applied, tick) { id, code -> live[id]?.show(code) }
		live.values.forEach(LiveConfig::shown)
	}

	/** Saving now would write recorded values, so [end] saves the config once the live ones are back. */
	@JvmStatic
	fun deferSave(tree: Tree): Boolean {
		val config = live.values.firstOrNull { it.tree === tree } ?: return false
		config.unsaved = true
		return true
	}

	fun end() {
		val configs = live.values
		configs.forEach(LiveConfig::restore)
		changes = emptyList()
		live = emptyMap()
		applied = 0
		configs.filter { it.unsaved }.forEach { ConfigManager.active().save(it.tree) }
	}
}
