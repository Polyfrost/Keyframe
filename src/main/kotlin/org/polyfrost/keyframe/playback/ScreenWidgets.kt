package org.polyfrost.keyframe.playback

//? if 1.8.9 {
/*import net.minecraft.client.Minecraft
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
		val screen = initializing ?: Minecraft.getInstance().screen ?: return
		val widgets = screen.`keyframe$getWidgets`()
		if (widgets.none { it === widget }) widgets += widget
	}
}

internal fun notRebuilt(previous: List<Any>, current: List<Any>): List<Any> =
	previous.filter { old -> current.none { it.javaClass == old.javaClass } }
*///?}
