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

private fun symbolKeys(vararg symbols: Int): List<ShortcutInput>? =
	symbols.map { ShortcutInput.Key(symbolLabel(it) ?: return null) }

internal fun flyKeyNames(): List<String> =
	listOf(InputConstants.KEY_W, InputConstants.KEY_A, InputConstants.KEY_S, InputConstants.KEY_D).map(OneConfigKeybind::keyName)

private val SYMBOLS = mapOf(
	',' to InputConstants.KEY_COMMA,
	'.' to InputConstants.KEY_PERIOD,
	'[' to InputConstants.KEY_LBRACKET,
	']' to InputConstants.KEY_RBRACKET,
	'-' to InputConstants.KEY_MINUS,
	'=' to InputConstants.KEY_EQUALS,
	'\\' to InputConstants.KEY_BACKSLASH,
)

private val PRINTING_KEYS = (InputConstants.KEY_A..InputConstants.KEY_Z) + (InputConstants.KEY_1..InputConstants.KEY_9) + SYMBOLS.values +
	listOf(InputConstants.KEY_0, InputConstants.KEY_SEMICOLON, InputConstants.KEY_APOSTROPHE, InputConstants.KEY_SLASH, InputConstants.KEY_GRAVE)

internal fun printedKey(key: Int, name: String = OneConfigKeybind.keyName(key)): Int {
	val char = name.singleOrNull()?.takeIf { key in PRINTING_KEYS } ?: return key
	return when {
		char in 'A'..'Z' -> InputConstants.KEY_A + (char - 'A')
		char in SYMBOLS -> SYMBOLS.getValue(char)
		key in InputConstants.KEY_A..InputConstants.KEY_Z && char.code < 128 -> InputConstants.UNKNOWN.value
		else -> key
	}
}

internal fun symbolLabel(symbol: Int, nameOf: (Int) -> String = OneConfigKeybind::keyName): String? {
	val printed = SYMBOLS.entries.first { it.value == symbol }.key.toString()
	if (PRINTING_KEYS.any { nameOf(it) == printed }) return printed
	return nameOf(symbol).takeIf { printedKey(symbol, it) == symbol }
}

internal fun bracketsPrinted(): Boolean = symbolLabel(InputConstants.KEY_LBRACKET) != null && symbolLabel(InputConstants.KEY_RBRACKET) != null

@Composable
internal fun rememberSymbolLabels(first: Int, second: Int, fallback: String): String = remember(first, second) {
	val labels = listOfNotNull(symbolLabel(first), symbolLabel(second))
	if (labels.size == 2) labels.joinToString(" and ") else fallback
}

@Composable
internal fun rememberSymbolHint(symbol: Int): String = remember(symbol) { symbolLabel(symbol)?.let { " ($it)" }.orEmpty() }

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
		listOfNotNull(
			Shortcut("Split at the playhead", keys("S")),
			Shortcut("Blade tool", keys("B")),
			Shortcut("Select tool", keys("A")),
			Shortcut("Trim the start or end to the playhead", keys("Q", "W")),
			Shortcut("Set the export in or out point", keys("Shift", "I", "O")),
			Shortcut("Clear the export in and out points", keys("Shift", "X")),
			Shortcut("Delete the selection", keys("Delete")),
			symbolKeys(InputConstants.KEY_EQUALS, InputConstants.KEY_MINUS)?.let { Shortcut("Zoom in or out", it) },
			Shortcut("Reset the zoom", symbolKeys(InputConstants.KEY_BACKSLASH) ?: keys("Shift", "Z")),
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
			Shortcut("Jump to the previous or next keyframe", symbolKeys(InputConstants.KEY_LBRACKET, InputConstants.KEY_RBRACKET) ?: keys("Page Up", "Page Down")),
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
