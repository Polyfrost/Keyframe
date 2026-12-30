package org.polyfrost.keyframe.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.gson.Gson
import com.google.gson.JsonObject
import net.minecraft.client.Minecraft
import org.polyfrost.keyframe.KeyframeConfig
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal object RenderProfiles {
	const val DEFAULT = "Default"
	private val gson = Gson()
	private val file get() = Minecraft.getInstance().gameDirectory.toPath().resolve("keyframe/render-profiles.json")
	private val fields = listOf("sizeTarget", "motionBlur", "audio", "hud", "hand", "blurSamples", "shutterAngle",
		"container", "autoEncoder", "encoder", "quality", "colorFormat", "keyframeInterval", "preview",
		"normalizeGuiScale", "recordedGuiSize", "outputFolder", "extraArgs")

	internal data class State(val selected: String, val profiles: Map<String, JsonObject>)

	var state by mutableStateOf<State?>(null)
		private set

	fun load() {
		if (state != null) return
		state = if (Files.exists(file)) Files.newBufferedReader(file).use { gson.fromJson(it, State::class.java) }
		else State(DEFAULT, mapOf(DEFAULT to snapshot()))
	}

	fun select(name: String) {
		val current = checkNotNull(state)
		val profile = current.profiles.getValue(name)
		store(current.copy(selected = name))
		apply(profile)
	}

	fun save() {
		val current = checkNotNull(state)
		store(current.copy(profiles = current.profiles + (current.selected to snapshot())))
	}

	fun add(name: String) {
		val current = checkNotNull(state)
		val clean = newName(name, current)
		store(State(clean, current.profiles + (clean to snapshot())))
	}

	fun rename(name: String) {
		val current = checkNotNull(state)
		require(current.selected != DEFAULT)
		val clean = newName(name, current)
		store(State(clean, current.profiles - current.selected + (clean to current.profiles.getValue(current.selected))))
	}

	fun remove() {
		val current = checkNotNull(state)
		require(current.selected != DEFAULT)
		store(State(DEFAULT, current.profiles - current.selected))
		apply(current.profiles.getValue(DEFAULT))
	}

	private fun newName(name: String, current: State): String = name.trim().also { clean ->
		require(clean.isNotEmpty() && clean.length <= 40) { "Enter a profile name of 1 to 40 characters." }
		require(current.profiles.keys.none { it.equals(clean, ignoreCase = true) }) { "A profile already has that name." }
	}

	private fun snapshot() = JsonObject().apply {
		addProperty("width", Editor.exportWidth)
		addProperty("height", Editor.exportHeight)
		addProperty("fps", Editor.exportFps)
		val tree = KeyframeConfig.getTree()
		for (id in fields) add(id, gson.toJsonTree(tree.getProp(id).get()))
	}

	private fun apply(profile: JsonObject) {
		Editor.setFrame(profile.get("width").asInt, profile.get("height").asInt)
		Editor.setFrameRate(profile.get("fps").asInt)
		val tree = KeyframeConfig.getTree()
		for (id in fields) {
			val value = profile.get(id) ?: continue
			val property = tree.getProp(id)
			val current = property.get() ?: continue
			property.setAs(gson.fromJson(value, (current as? Enum<*>)?.declaringJavaClass ?: current.javaClass))
		}
		settingsVersion++
	}

	private fun store(next: State) {
		val target = file
		Files.createDirectories(target.parent)
		val temp = Files.createTempFile(target.parent, "render-profiles-", ".json")
		try {
			Files.newBufferedWriter(temp).use { gson.toJson(next, it) }
			try {
				Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
			} catch (_: AtomicMoveNotSupportedException) {
				Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING)
			}
			state = next
		} finally {
			Files.deleteIfExists(temp)
		}
	}
}
