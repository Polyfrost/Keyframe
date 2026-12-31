// OneConfig has no stable way to read its open page
@file:OptIn(ExperimentalOneConfigUiApi::class)

package org.polyfrost.keyframe.playback

import net.minecraft.client.gui.screens.Screen
import org.polyfrost.keyframe.KeyframeMod
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI
import org.polyfrost.oneconfig.internal.ui.navigation.pageRoute
import org.polyfrost.oneconfig.internal.ui.navigation.registeredPages
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute
import org.polyfrost.oneconfig.internal.ui.shell.ShellController
import org.slf4j.LoggerFactory

private const val SEPARATOR = '\u0000'

internal data class ModPage(val id: String, val submenu: String?, val category: String?)

internal fun encodeModPage(page: ModPage): String = listOf(page.id, page.submenu.orEmpty(), page.category.orEmpty()).joinToString(SEPARATOR.toString())

internal fun decodeModPage(page: String): ModPage? {
    val fields = page.split(SEPARATOR)
    if (fields.size != 3) return null
    return ModPage(fields[0], fields[1].ifEmpty { null }, fields[2].ifEmpty { null })
}

internal object OneConfigPages {
    private val LOGGER = LoggerFactory.getLogger(KeyframeMod.MOD_ID)

    private var supported = true

    fun sample(screen: Screen?): String = guarded(screen) {
        val shell = ShellController.shared
        if (shell.layout.minimal) return@guarded ""
        val navigation = shell.navigation
        when (val route = navigation.lastRoute) {
            null -> ""
            is ModConfigRoute -> encodeModPage(ModPage(route.id, route.submenu, navigation.selectedCategory(route.pageKey) ?: route.category))
            else -> registeredPages().firstOrNull { pageRoute(it) == route }?.id.orEmpty()
        }
    }.orEmpty()

    fun show(screen: Screen, page: String) {
        if (page.isEmpty()) return
        guarded(screen) {
            val shell = ShellController.shared
            val navigation = shell.navigation
            if (!navigation.isReady || shell.transitions.awaitingInitialRoute) return@guarded
            val mod = decodeModPage(page)
            if (mod == null) {
                val route = registeredPages().firstOrNull { it.id == page }?.let(::pageRoute) ?: return@guarded
                if (route != navigation.currentRoute) navigation.navigate(route)
                return@guarded
            }
            val route = ModConfigRoute(mod.id, mod.category, mod.submenu)
            val current = navigation.currentRoute as? ModConfigRoute
            if (current?.pageKey != route.pageKey) navigation.navigate(route)
            else mod.category?.let { navigation.selectCategory(route.pageKey, it) }
        }
    }

    private fun <T> guarded(screen: Screen?, block: () -> T): T? {
        if (!supported || screen == null) return null
        return try {
            if (OneConfigUI.isOneConfigScreen(screen)) block() else null
        } catch (e: LinkageError) {
            supported = false
            LOGGER.warn("This OneConfig version does not expose its open page, replays will not follow it", e)
            null
        }
    }
}
