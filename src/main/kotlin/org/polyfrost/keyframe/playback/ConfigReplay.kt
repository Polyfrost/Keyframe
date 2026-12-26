package org.polyfrost.keyframe.playback

import com.google.gson.GsonBuilder
import org.polyfrost.keyframe.KeyframeMod
import org.polyfrost.keyframe.recording.Recorder
import org.polyfrost.keyframe.recording.ReplayFile
import org.polyfrost.keyframe.recording.ReplayReader
import org.polyfrost.keyframe.recording.ReplayRecord
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Node
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.TreeList
import org.polyfrost.oneconfig.api.config.v1.applyShareCode
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer
import org.polyfrost.oneconfig.api.config.v1.toShareCode
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.OptionWidgets
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.utils.v1.MHUtils
import org.polyfrost.oneconfig.utils.v1.WrappingUtils
import org.slf4j.LoggerFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.lang.reflect.Array
import java.nio.file.Path
import java.util.IdentityHashMap
import java.util.concurrent.TimeUnit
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

private val json = GsonBuilder().serializeNulls().serializeSpecialFloatingPointValues().create()

/** [plain] is what [value] serializes to, as values are changed in place and not every type can be compared. */
internal class Setting(val value: Any?, val plain: Any?)

/** By identity, as two properties with the same id and value are equal. */
internal typealias Settings = IdentityHashMap<Property<*>, Setting>

private fun Tree.settings(): Settings {
	val settings = Settings()
	fun read(tree: Tree) {
		tree.onAll { _, node ->
			if (node is Tree) read(node)
			else if (node is Property<*> && node.type != Void::class.java && node.type != Void.TYPE) {
				// a getter can fail while a recorded value is shown, which must not lose the other settings
				runCatching { node.get() }.onSuccess { settings[node] = Setting(copy(it), plain(node, it)) }
			}
		}
	}
	read(this)
	return settings
}

/** Setters may write into the object they hold instead of replacing it, one level deep. */
private fun copy(value: Any?): Any? = when {
	value == null || WrappingUtils.isSimpleObject(value) || value is Enum<*> || ObjectSerializer.isImmutable(value.javaClass) -> value
	value is OneConfigKeybind -> value.copyWith(value.keyCodes, value.mouseBtns, value.mods).also { it.mergeOverwrite(value) }
	else -> runCatching {
		val type = value.javaClass
		val empty = if (type.isArray) Array.newInstance(type.componentType, Array.getLength(value)) else MHUtils.instantiate(type, true).getOrThrow()
		ObjectSerializer.overwrite(empty, value)
	}.getOrDefault(value)
}

private fun plain(property: Property<*>, value: Any?): Any? =
	if (WrappingUtils.isSimpleObject(value) || value is Enum<*>) value
	else runCatching { json.toJsonTree(TreeList.of(property)?.encode(value!!) ?: ObjectSerializer.INSTANCE.serialize(value, true, true)) }.getOrDefault(value)

private fun Setting.differs(other: Setting?): Boolean = other == null || plain != other.plain

@OptIn(ExperimentalOneConfigUiApi::class)
private fun Property<*>.restore(value: Any?) {
	val current = runCatching { get() }.getOrNull()
	if (current is OneConfigKeybind && value is OneConfigKeybind) {
		current.mergeOverwrite(value)
		setAsReferential(current)
		KeybindManager.replace(current, current)
	} else {
		setAsReferential(value)
		// a recording that cleared the keybind also unregistered it
		if (value is OneConfigKeybind) (get() as? OneConfigKeybind)?.let(KeybindManager::register)
	}
	OptionWidgets.refresh(this)
}

/** Holds the user's values of the settings a replay has changed in [tree]. */
internal class LiveConfig(val tree: Tree) {
	private val live = Settings()
	private val shown = Settings()

	/** Call after applying recorded changes, with what [keepEdits] returned before them. */
	fun shown(before: Settings) {
		val after = tree.settings()
		for ((property, setting) in before) {
			if (property !in live && setting.differs(after[property])) live[property] = setting
		}
		shown.clear()
		live.keys.forEach { property -> after[property]?.let { shown[property] = it } }
	}

	/** Anything that differs from what the replay last showed was changed by the user, or by a mod for them. */
	fun keepEdits(): Settings {
		val now = tree.settings()
		for ((property, was) in shown) now[property]?.let { if (it.differs(was)) live[property] = it }
		return now
	}

	fun restore() {
		val wanted = keepEdits().apply { putAll(live) }
		// again for what the callbacks of the first pass changed
		repeat(2) {
			val now = tree.settings()
			for ((property, setting) in wanted) {
				if (setting.differs(now[property])) runCatching { property.restore(setting.value) }
			}
		}
	}
}

private fun tree(id: String?): Tree? = ConfigManager.active().trees().firstOrNull { it.id == id }

object ConfigReplay {
	private val logger = LoggerFactory.getLogger(KeyframeMod.MOD_ID)

	private var changes = emptyList<ConfigChange>()
	@Volatile
	private var live = emptyMap<String, LiveConfig>()
	private var applied = 0
	private var tick = Int.MIN_VALUE

	init {
		ConfigManager.addProfileChangeListener(object : ConfigManager.ProfileChangeListener {
			override fun onProfileChanged(newProfile: String) = Unit

			// also runs for exports and renames, after which the replay goes on
			override fun onProfileSaving(profile: String) {
				if (profile == ConfigManager.activeProfile()) onClientThread {
					val resumed = changes
					val at = tick
					end()
					try {
						// its own turn may have come before this one, and exports read the files right away
						CompatSnapshots.INSTANCE.onProfileSaving(profile)
					} finally {
						start(resumed)
						at(at)
					}
				}
			}

			// saved by then, and the folder may already have moved
			override fun onProfileUnloading(profile: String) = onClientThread { end(save = false) }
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
		start(try {
			ReplayReader(file, protocol).use { reader ->
				generateSequence { reader.next { type, _ -> type == ReplayFile.CONFIG_CHANGE } }
					.filter { it.type == ReplayFile.CONFIG_CHANGE }
					.mapNotNull(::decodeConfigChange)
					.toList()
			}
		} catch (e: IOException) {
			logger.warn("Could not read the recorded config changes", e)
			emptyList()
		})
	}

	private fun start(recorded: List<ConfigChange>) {
		changes = recorded
		live = changes.map { it.tree }.distinct().mapNotNull { id -> tree(id)?.let { id to LiveConfig(it) } }.toMap()
		applied = changes.size
		at(Int.MIN_VALUE)
	}

	fun at(tick: Int) {
		this.tick = tick
		if (walkConfigChanges(changes, applied, tick) { _, _ -> } == applied) return
		val before = live.values.associateWith(LiveConfig::keepEdits)
		applied = walkConfigChanges(changes, applied, tick) { id, code -> live[id]?.tree?.applyShareCode(code, PREFIX) }
		before.forEach(LiveConfig::shown)
	}

	/** Whether the config holds recorded values, which must not be saved. [end] saves it with the user's values. */
	@JvmStatic
	fun replaces(id: String?): Boolean = id in live

	@JvmOverloads
	fun end(save: Boolean = true) {
		val configs = live.values
		configs.forEach(LiveConfig::restore)
		changes = emptyList()
		live = emptyMap()
		applied = 0
		if (!save) return
		for (config in configs) {
			// saving would bring back a HUD deleted during the replay
			if (tree(config.tree.id) !== config.tree) continue
			try {
				CompatSnapshots.capture(config.tree)
				ConfigManager.active().save(config.tree)
			} catch (e: RuntimeException) {
				logger.warn("Could not save {} after a replay", config.tree.id, e)
			}
		}
	}

	private fun onClientThread(action: Runnable) {
		if (live.isEmpty()) return
		ConfigManager.dispatchAndWait(Platform.screen()::runOnUiThread, action, TimeUnit.SECONDS.toNanos(30), "the replay to give back the settings")
	}
}
