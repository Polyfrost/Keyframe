package org.polyfrost.keyframe.export

import java.util.function.Consumer
import java.util.function.Function

/** The FREX "Flawless Frames" entrypoint, through which renderers like Sodium let a mod ask for frames with every chunk rebuild finished. */
object FlawlessFrames : Consumer<Function<String, Consumer<Boolean>>> {
	private val renderers = mutableListOf<Consumer<Boolean>>()

	override fun accept(provider: Function<String, Consumer<Boolean>>) {
		renderers += provider.apply("keyframe")
	}

	internal fun request(active: Boolean) = renderers.forEach { it.accept(active) }
}
