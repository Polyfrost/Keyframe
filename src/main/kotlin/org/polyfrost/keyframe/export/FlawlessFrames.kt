package org.polyfrost.keyframe.export

import java.util.function.Consumer
import java.util.function.Function

object FlawlessFrames : Consumer<Function<String, Consumer<Boolean>>> {
	private var toggle: Consumer<Boolean>? = null

	internal var active = false
		set(value) {
			if (field != value) toggle?.accept(value)
			field = value
		}

	override fun accept(provider: Function<String, Consumer<Boolean>>) {
		toggle = provider.apply("keyframe")
	}
}
