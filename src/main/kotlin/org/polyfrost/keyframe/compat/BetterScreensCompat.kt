package org.polyfrost.keyframe.compat

import net.fabricmc.loader.api.FabricLoader
//? if !1.21.1
import dev.microcontrollers.betterscreens.config.BetterScreensConfig

internal object BetterScreensCompat {
    private val loaded = FabricLoader.getInstance().isModLoaded("betterscreens")

    fun containerScale(): Int? {
        if (!loaded) return null
        return try {
            configuredScale()?.takeIf { it >= 0 }
        } catch (_: LinkageError) {
            null
        }
    }

    //? if >=1.21.11 {
    private fun configuredScale(): Int? = BetterScreensConfig.CONFIG.instance().let { if (it.enabled) it.containerScale else null }
    //?} elif 1.8.9 {
    /*private fun configuredScale(): Int? = if (BetterScreensConfig.enabled) BetterScreensConfig.containerScale else null
    *///?} else
    /*private fun configuredScale(): Int? = null*/
}
