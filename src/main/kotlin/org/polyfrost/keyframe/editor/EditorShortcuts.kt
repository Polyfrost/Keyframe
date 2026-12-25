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

@Composable
internal fun keyLabel(key: Int): String = remember(key) { OneConfigKeybind.keyName(key) }

internal fun printedKey(key: Int, name: String = OneConfigKeybind.keyName(key)): Int {
	val char = name.singleOrNull() ?: return key
	return when {
		char in 'A'..'Z' -> InputConstants.KEY_A + (char - 'A')
		key in InputConstants.KEY_A..InputConstants.KEY_Z && char.code < 128 -> InputConstants.UNKNOWN.value
		else -> key
	}
}

private fun shortcutGroups(): List<ShortcutGroup> {
	val action = if (DesktopHelper.isMac) "Cmd" else "Ctrl"
	val playback = ShortcutGroup(
		"Playback",
		listOf(
			Shortcut("Play or pause", keys("Space")),
			Shortcut("Play backward or forward, again to speed up", keys("J", "L")),
			Shortcut("Step one tick", keys("Left", "Right")),
			Shortcut("Step one second", keys("Shift", "Left", "Right")),
			Shortcut("Jump to the previous or next edit", keys("Up", "Down")),
		),
	)
	val timeline = ShortcutGroup(
		"Timeline",
		listOf(
			Shortcut("Split at the playhead", keys("S")),
			Shortcut("Blade tool", keys("B")),
			Shortcut("Select tool", keys("A")),
			Shortcut("Trim the start or end to the playhead", keys("Q", "W")),
			Shortcut("Set the export in or out point", keys("Shift", "I", "O")),
			Shortcut("Clear the export in and out points", keys("Shift", "X")),
			Shortcut("Delete the selection", keys("Delete")),
			Shortcut("Zoom in or out", keysAt(InputConstants.KEY_EQUALS, InputConstants.KEY_MINUS)),
			Shortcut("Reset the zoom", keysAt(InputConstants.KEY_BACKSLASH)),
		),
	)
	val editing = ShortcutGroup(
		"Editing",
		listOf(
			Shortcut("Undo", keys(action, "Z")),
			Shortcut("Redo", keys(action, "Shift", "Z")),
			Shortcut("Cut, copy or paste", keys(action) + keys("X", "C", "V")),
			Shortcut("Add a title at the playhead", keys("T")),
			Shortcut("Export", keys(action, "E")),
			Shortcut("Show these shortcuts", keys("?")),
		),
	)
	val camera = ShortcutGroup(
		"Camera",
		listOf(
			Shortcut("Start or stop the free camera", keys("F")),
			Shortcut("Add a camera keyframe", keys("I")),
			Shortcut("Jump to the previous or next keyframe", keysAt(InputConstants.KEY_LBRACKET, InputConstants.KEY_RBRACKET)),
			Shortcut("Fly", keys(*flyKeyNames().toTypedArray())),
			Shortcut("Rise or sink", keys("Space", "Shift")),
			Shortcut("Fly faster", keys("Ctrl")),
			Shortcut("Change fly speed", keys("Scroll")),
			Shortcut("Tilt", keysAt(InputConstants.KEY_Q, InputConstants.KEY_E)),
			Shortcut("Zoom", keysAt(InputConstants.KEY_Z, InputConstants.KEY_X)),
			Shortcut("Level the view", keys("R")),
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
