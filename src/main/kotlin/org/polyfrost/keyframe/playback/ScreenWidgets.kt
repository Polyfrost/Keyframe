package org.polyfrost.keyframe.playback

//? if 1.8.9 {
/*import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.Screen

interface ScreenWidgets {
    fun `keyframe$getWidgets`(): MutableList<Any> = throw AssertionError()
}

object WidgetTracker {
    private var initializing: Screen? = null

    @JvmStatic
    fun init(screen: Screen, init: Runnable) {
        val widgets = screen.`keyframe$getWidgets`()
        val previous = widgets.toList()
        val outer = initializing
        widgets.clear()
        initializing = screen
        try {
            init.run()
        } finally {
            initializing = outer
            widgets.addAll(0, notRebuilt(previous, widgets))
        }
    }

    @JvmStatic
    fun created(widget: Any) {
        val screen = initializing ?: (if (Keyframe.previewing) ScreenReplay.previewed else Minecraft.getInstance().screen) ?: return
        val widgets = screen.`keyframe$getWidgets`()
        if (widgets.none { it === widget }) widgets += widget
    }
}

internal fun notRebuilt(previous: List<Any>, current: List<Any>): List<Any> =
    previous.filter { old -> current.none { it.javaClass == old.javaClass } }

internal fun recordedLabels(buttons: List<Button>, labels: List<String>, ids: List<Int>): List<Pair<Button, String>> {
    if (ids.isEmpty()) {
        // recordings made by 1.0.2 and older have no ids and only cover buttons created with the default width
        val covered = buttons.filter { it.width == 200 }
        return if (covered.size == labels.size) covered.zip(labels) else emptyList()
    }
    val recorded = ids.zip(labels).groupBy({ it.first }, { it.second })
    // every key bind shares ID 0 with Invert Mouse, so a missing or extra one would shift all labels after it
    return buttons.groupBy { it.id }.flatMap { (id, sameId) ->
        recorded[id]?.takeIf { it.size == sameId.size }?.let(sameId::zip).orEmpty()
    }
}
*///?}
