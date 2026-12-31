// PolyDesign has no stable shortcut display
@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.keyframe.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.Shortcut
import org.polyfrost.design.ui.components.ShortcutGroup
import org.polyfrost.design.ui.components.ShortcutInput
import org.polyfrost.design.ui.components.ShortcutSheetDialog
import org.polyfrost.oneconfig.api.platform.v1.DesktopHelper

private fun keys(vararg labels: String): List<ShortcutInput> = labels.map { ShortcutInput.Key(it) }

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
            Shortcut("Zoom in or out", keys("=", "-")),
            Shortcut("Reset the zoom", keys("\\")),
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
            Shortcut("Jump to the previous or next keyframe", keys("[", "]")),
            Shortcut("Fly", keys("W", "A", "S", "D")),
            Shortcut("Rise or sink", keys("Space", "Shift")),
            Shortcut("Fly faster", keys("Ctrl")),
            Shortcut("Change fly speed", keys("Scroll")),
            Shortcut("Tilt", keys("Q", "E")),
            Shortcut("Zoom", keys("Z", "X")),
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
