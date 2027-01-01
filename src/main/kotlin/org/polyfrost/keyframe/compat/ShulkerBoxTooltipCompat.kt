package org.polyfrost.keyframe.compat

import net.fabricmc.loader.api.FabricLoader
import org.polyfrost.keyframe.KeyframeMod
import org.slf4j.LoggerFactory
import java.lang.reflect.Method

internal object ShulkerBoxTooltipCompat {
	private var updateKeys: Method? = if (FabricLoader.getInstance().isModLoaded("shulkerboxtooltip")) find() else null

	private fun find(): Method? = try {
		Class.forName("com.misterpemodder.shulkerboxtooltip.ShulkerBoxTooltipClient").getMethod("updatePreviewKeys")
	} catch (e: ReflectiveOperationException) {
		LoggerFactory.getLogger(KeyframeMod.MOD_ID).warn("Shulker box previews will follow your own keys in replays", e)
		null
	}

	fun refreshKeys() {
		try {
			updateKeys?.invoke(null)
		} catch (e: ReflectiveOperationException) {
			LoggerFactory.getLogger(KeyframeMod.MOD_ID).warn("Shulker box previews will follow your own keys in replays", e)
			updateKeys = null
		}
	}
}
