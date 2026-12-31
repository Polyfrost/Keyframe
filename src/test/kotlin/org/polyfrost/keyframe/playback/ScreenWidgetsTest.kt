package org.polyfrost.keyframe.playback

//? if 1.8.9 {
/*import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.Screen
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenWidgetsTest {
    @Test
    fun `a screen that rebuilds its widgets drops the old ones`() {
        assertEquals(emptyList(), notRebuilt(listOf("old name", "old address"), listOf("name", "address")))
    }

    @Test
    fun `a screen that reuses a widget keeps it`() {
        assertEquals(listOf<Any>(1), notRebuilt(listOf("old name", 1), listOf("name")))
    }

    @Test
    fun `buttons are tracked whichever constructor made them`() {
        val screen = object : Screen() {}
        val buttons = mutableListOf<Button>()
        WidgetTracker.init(screen) {
            buttons += Button(0, 0, 0, "")
            buttons += Button(1, 0, 0, 150, 20, "")
        }
        assertEquals<List<Any>>(buttons, screen.`keyframe$getWidgets`())
    }

    @Test
    fun `labels follow their button when the replayed screen has other buttons`() {
        val (fov, realms, done) = buttons(0 to 150, 28 to 150, 200 to 200)
        val labels = recordedLabels(listOf(fov, realms, done), listOf("FOV: 110", "Difficulty: Easy", "Done"), listOf(0, 108, 200))
        assertEquals(listOf(fov to "FOV: 110", done to "Done"), labels)
    }

    @Test
    fun `buttons that share an id only get labels when none are missing`() {
        val (jump, invertMouse) = buttons(0 to 75, 0 to 150)
        val both = listOf(jump, invertMouse)
        assertEquals(both.zip(listOf("R", "Invert Mouse: ON")), recordedLabels(both, listOf("R", "Invert Mouse: ON"), listOf(0, 0)))
        assertEquals(emptyList(), recordedLabels(both, listOf("R", "G", "Invert Mouse: ON"), listOf(0, 0, 0)))
    }

    @Test
    fun `recordings without button ids only label the buttons they covered`() {
        val (options, quit) = buttons(0 to 98, 1 to 200)
        assertEquals(listOf(quit to "Save and Quit to Title"), recordedLabels(listOf(options, quit), listOf("Save and Quit to Title"), emptyList()))
        assertEquals(emptyList(), recordedLabels(listOf(options, quit), listOf("Save", "Quit"), emptyList()))
    }

    private fun buttons(vararg idsToWidths: Pair<Int, Int>): List<Button> {
        val buttons = mutableListOf<Button>()
        // buttons made outside a screen's init look up the running game, which tests don't have
        WidgetTracker.init(object : Screen() {}) { idsToWidths.mapTo(buttons) { (id, width) -> Button(id, 0, 0, width, 20, "") } }
        return buttons
    }
}
*///?}
