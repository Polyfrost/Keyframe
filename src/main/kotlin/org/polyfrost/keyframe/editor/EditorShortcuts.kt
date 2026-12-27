@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.keyframe.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.mojang.blaze3d.platform.InputConstants
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.Shortcut
import org.polyfrost.design.ui.components.ShortcutGroup
import org.polyfrost.design.ui.components.ShortcutInput
import org.polyfrost.design.ui.components.ShortcutSheetDialog
import org.polyfrost.oneconfig.api.platform.v1.DesktopHelper
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind

private fun keys(vararg labels: String): List<ShortcutInput> = labels.map { ShortcutInput.Key(it) }

private fun keysAt(vararg positions: Int): List<ShortcutInput> = positions.map { ShortcutInput.Key(OneConfigKeybind.keyName(it)) }

internal fun flyKeyNames(): List<String> =
	listOf(InputConstants.KEY_W, InputConstants.KEY_A, InputConstants.KEY_S, InputConstants.KEY_D).map(OneConfigKeybind::keyName)

private val SHORTCUT_KEYS = ('A'..'Z').associateWith { InputConstants.KEY_A + (it - 'A') } + mapOf(
	',' to InputConstants.KEY_COMMA,
	'.' to InputConstants.KEY_PERIOD,
	'[' to InputConstants.KEY_LBRACKET,
	']' to InputConstants.KEY_RBRACKET,
	'-' to InputConstants.KEY_MINUS,
	'=' to InputConstants.KEY_EQUALS,
	'\\' to InputConstants.KEY_BACKSLASH,
)

internal val PRINTING_KEYS = SHORTCUT_KEYS.values + (InputConstants.KEY_1..InputConstants.KEY_9) +
	listOf(InputConstants.KEY_0, InputConstants.KEY_SEMICOLON, InputConstants.KEY_APOSTROPHE, InputConstants.KEY_SLASH, InputConstants.KEY_GRAVE)

/** Finds the key for each US shortcut on the current layout, so that every shortcut has exactly one key. */
internal class EditorKeys(private val nameOf: (Int) -> String = OneConfigKeybind::keyName) {
	private val shortcuts = HashMap<Int, Int>()
	private val positions = HashMap<Int, Int>()

	init {
		for (key in PRINTING_KEYS) {
			val shortcut = SHORTCUT_KEYS[nameOf(key).singleOrNull()] ?: continue
			if (positions.putIfAbsent(shortcut, key) == null) shortcuts[key] = shortcut
		}
		// one that no key prints keeps its US position, or moves to where the shortcut printed there would have been
		val printed = shortcuts.toMap()
		for (shortcut in SHORTCUT_KEYS.values - positions.keys) {
			val key = generateSequence(shortcut) { printed[it] }.last()
			shortcuts[key] = shortcut
			positions[shortcut] = key
		}
	}

	fun shortcut(key: Int): Int = shortcuts[key] ?: if (key in PRINTING_KEYS) InputConstants.UNKNOWN.value else key

	/** While [taken] keys do something else, a shortcut printed on one of them is on its US position. */
	fun shortcut(key: Int, taken: Set<Int>): Int = if (key !in taken && positions[key] in taken) key else shortcut(key)

	fun label(shortcut: Char): String {
		val key = SHORTCUT_KEYS.getValue(shortcut)
		val position = positions.getValue(key)
		return if (shortcut.isLetter() && position == key) shortcut.toString() else nameOf(position)
	}
}

@Composable
internal fun rememberEditorKeys(): EditorKeys = remember { EditorKeys() }

private fun shortcutGroups(): List<ShortcutGroup> {
	val layout = EditorKeys()
	fun shortcuts(vararg keys: Char): List<ShortcutInput> = keys(*keys.map(layout::label).toTypedArray())
	val action = if (DesktopHelper.isMac) "Cmd" else "Ctrl"
	val playback = ShortcutGroup(
		"Playback",
		listOf(
			Shortcut("Play or pause", keys("Space")),
			Shortcut("Play backward or forward, again to speed up", shortcuts('J', 'L')),
			Shortcut("Step one tick", keys("Left", "Right")),
			Shortcut("Step one second", keys("Shift", "Left", "Right")),
			Shortcut("Jump to the previous or next edit", keys("Up", "Down")),
		),
	)
	val timeline = ShortcutGroup(
		"Timeline",
		listOf(
			Shortcut("Split at the playhead", shortcuts('S')),
			Shortcut("Blade tool", shortcuts('B')),
			Shortcut("Select tool", shortcuts('A')),
			Shortcut("Trim the start or end to the playhead", shortcuts('Q', 'W')),
			Shortcut("Set the export in or out point", keys("Shift") + shortcuts('I', 'O')),
			Shortcut("Clear the export in and out points", keys("Shift") + shortcuts('X')),
			Shortcut("Delete the selection", keys("Delete")),
			Shortcut("Zoom in or out", shortcuts('=', '-')),
			Shortcut("Reset the zoom", shortcuts('\\')),
		),
	)
	val editing = ShortcutGroup(
		"Editing",
		listOf(
			Shortcut("Undo", keys(action) + shortcuts('Z')),
			Shortcut("Redo", keys(action, "Shift") + shortcuts('Z')),
			Shortcut("Cut, copy or paste", keys(action) + shortcuts('X', 'C', 'V')),
			Shortcut("Add a title at the playhead", shortcuts('T')),
			Shortcut("Export", keys(action) + shortcuts('E')),
			Shortcut("Show these shortcuts", keys("?")),
		),
	)
	val camera = ShortcutGroup(
		"Camera",
		listOf(
			Shortcut("Start or stop the free camera", shortcuts('F')),
			Shortcut("Add a camera keyframe", shortcuts('I')),
			Shortcut("Jump to the previous or next keyframe", shortcuts('[', ']')),
			Shortcut("Fly", keys(*flyKeyNames().toTypedArray())),
			Shortcut("Rise or sink", keys("Space", "Shift")),
			Shortcut("Fly faster", keys("Ctrl")),
			Shortcut("Change fly speed", keys("Scroll")),
			Shortcut("Tilt", keysAt(InputConstants.KEY_Q, InputConstants.KEY_E)),
			Shortcut("Zoom", keysAt(InputConstants.KEY_Z, InputConstants.KEY_X)),
			Shortcut("Level the view", shortcuts('R')),
			Shortcut("Free the mouse", keys("Esc")),
		),
	)
	return listOf(playback, timeline, editing, camera)
}

@Composable
internal fun ShortcutsDialog(onDismiss: () -> Unit) {
	val groups = remember { shortcutGroups() }
	ShortcutSheetDialog(groups, onDismiss)
}
