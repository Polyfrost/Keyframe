package org.polyfrost.keyframe.playback

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen

interface ScreenWidgets {
	fun `keyframe$getWidgets`(): MutableList<Any>
}

object WidgetTracker {
	private var initializing: Screen? = null

	@JvmStatic
	fun init(screen: Screen, init: Runnable) {
		val widgets = (screen as ScreenWidgets).`keyframe$getWidgets`()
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
		(screen as ScreenWidgets).`keyframe$getWidgets`() += widget
	}
}

internal fun notRebuilt(previous: List<Any>, current: List<Any>): List<Any> =
	previous.filter { old -> current.none { it.javaClass == old.javaClass } }
