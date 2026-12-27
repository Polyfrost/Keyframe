package org.polyfrost.keyframe.playback

import com.google.gson.GsonBuilder
import net.minecraft.client.Minecraft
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

private fun Property<*>.swap(to: Setting) {
	runCatching {
		val current = get()
		if (current is OneConfigKeybind && to.value is OneConfigKeybind) {
			// registered by identity
			current.mergeOverwrite(to.value)
			setAsSilently(current)
		} else setAsSilently(copy(to.value))
	}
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
		for ((property, was) in shown) {
			val setting = now[property] ?: continue
			if (!setting.differs(was)) continue
			live[property] = setting
			shown[property] = setting
		}
		return now
	}

	/** Runs [action] with the user's values in place, without telling the callbacks. */
	fun <T> withLiveValues(action: () -> T): T {
		val now = keepEdits()
		val replaced = live.toList().filter { (property, setting) -> now[property]?.differs(setting) == true }
		try {
			replaced.forEach { (property, setting) -> property.swap(setting) }
			return action()
		} finally {
			replaced.forEach { (property, _) -> property.swap(now.getValue(property)) }
		}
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
	private var applying = false
	@Volatile
	private var closing = false

	// added with the first replay, so it runs after OneConfig's compat snapshots and can correct them
	private val profileListener by lazy {
		object : ConfigManager.ProfileChangeListener {
			override fun onProfileChanged(newProfile: String) = Unit

			override fun onProfileSaving(profile: String) {
				if (profile == ConfigManager.activeProfile()) onClientThread { withLiveValues { CompatSnapshots.INSTANCE.onProfileSaving(profile) } }
			}

			override fun onProfileUnloading(profile: String) = onClientThread(::end)
		}.also(ConfigManager::addProfileChangeListener)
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
		profileListener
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
		applying {
			val before = live.values.associateWith(LiveConfig::keepEdits)
			applied = walkConfigChanges(changes, applied, tick) { id, code -> live[id]?.tree?.applyShareCode(code, PREFIX) }
			before.forEach(LiveConfig::shown)
		}
		// callbacks wrote the recorded values to the compat snapshots
		withLiveValues { live.values.forEach { CompatSnapshots.capture(it.tree) } }
	}

	/**
	 * Saves [tree] with the user's values, also while it shows recorded ones. Those are swapped on the client thread only,
	 * and other threads do not wait for it, as they may hold a lock that the client thread needs.
	 */
	@JvmStatic
	fun save(tree: Tree, save: BooleanSupplier): Boolean {
		val config = live[tree.id]
		if (config?.tree !== tree) return save.asBoolean
		if (closing) return config.withLiveValues(save::getAsBoolean)
		if (!Minecraft.getInstance().isSameThread) {
			Platform.screen().runOnUiThread { save(tree, save) }
			return true
		}
		// asked for by a callback of a recorded value, so the user changed nothing
		return applying || config.withLiveValues(save::getAsBoolean)
	}

	/** The JVM is shutting down, so the client thread runs nothing more. After a crash, [end] did not run either. */
	fun closing() {
		closing = true
	}

	fun end() {
		applying { live.values.forEach(LiveConfig::restore) }
		changes = emptyList()
		live = emptyMap()
		applied = 0
	}

	private fun withLiveValues(action: () -> Unit) = live.values.fold(action) { inner, config -> { config.withLiveValues(inner) } }()

	private inline fun applying(action: () -> Unit) {
		applying = true
		try {
			action()
		} finally {
			applying = false
		}
	}

	private fun onClientThread(action: Runnable) {
		if (live.isEmpty()) return
		ConfigManager.dispatchAndWait(Platform.screen()::runOnUiThread, action, TimeUnit.SECONDS.toNanos(30), "the replay to give back the settings")
	}
}
