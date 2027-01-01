package org.polyfrost.keyframe.compat

import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.gui.screens.Screen
import org.polyfrost.keyframe.KeyframeMod
import org.slf4j.LoggerFactory
import java.lang.reflect.Method

private const val PAUSE_PACKAGE = "org.polyfrost.polyplus.client.gui.pausescreen"
private const val PAUSE_SCREEN = "$PAUSE_PACKAGE.OneClientPauseScreen"
private const val REPLAY_PROVIDERS = "org.polyfrost.polyplus.compat.replay.ReplayProviders"
private const val IDLE_VIEW = "$PAUSE_PACKAGE.IdleView"
private const val STEP_TICKS = 2
private const val STEP_NANOS = 100_000_000L
private const val MAX_STEPS = 150

object PolyPlusCompat {
	private val LOGGER = LoggerFactory.getLogger(KeyframeMod.MOD_ID)

	@JvmStatic
	var skippedNanos = 0L
		private set

	private class Stage(type: Class<*>) {
		val onScreen: Method = type.methods.single { it.name == "onScreen" }
		val frame: Method = type.getMethod("frame")
		val animating: Method = type.getMethod("animating")
		val hidesHud: Method = type.getMethod("hidesHud")
	}

	private val stage by lazy {
		if (!FabricLoader.getInstance().isModLoaded("polyplus")) return@lazy null
		attempt { Stage(Class.forName("$PAUSE_PACKAGE.PauseStage")) }
	}

	val staging: Boolean
		get() = stage?.let { it.animating.invoke(null) == true || it.hidesHud.invoke(null) == true } == true

	fun onScreen(screen: Screen?) {
		stage?.let { attempt { it.onScreen.invoke(null, screen) } }
	}

	@JvmStatic
	fun skip(ticks: Int) {
		val stage = stage ?: return
		repeat(minOf(ticks / STEP_TICKS, MAX_STEPS)) {
			skippedNanos += STEP_NANOS
			attempt { stage.frame.invoke(null) }
		}
	}

	fun styleOf(screen: Screen?): String? {
		if (screen?.javaClass?.name != PAUSE_SCREEN) return null
		return attempt { (screen.javaClass.getDeclaredField("style").apply { isAccessible = true }.get(screen) as Enum<*>).name }
	}

	fun style(screen: String, recorded: String?): Any? {
		if (screen != PAUSE_SCREEN) return null
		return attempt {
			Class.forName("$PAUSE_PACKAGE.PauseScreenStyle").enumConstants.firstOrNull { (it as Enum<*>).name == recorded }
				?: Class.forName("org.polyfrost.polyplus.client.PolyPlusPauseConfig").getMethod("getPauseScreenStyle").invoke(null)
		}
	}

	private val recordingIdleView by lazy {
		if (!FabricLoader.getInstance().isModLoaded("polyplus")) return@lazy null
		attempt {
			val providers = Class.forName(REPLAY_PROVIDERS)
			val available = providers.getMethod("getAvailable").invoke(providers.getField("INSTANCE").get(null)) as List<*>
			val starters = available.filter { provider ->
				provider != null && runCatching { provider.javaClass.getMethod("getId").invoke(provider) as? String }.getOrNull() == "keyframe"
			}
			if (starters.isEmpty()) return@attempt null
			val constructor = Class.forName(IDLE_VIEW).getDeclaredConstructor(List::class.java).apply { isAccessible = true }
			constructor.newInstance(starters)
		}
	}

	/**
	 * PolyPlus hides its recording widget while a replay is active. Keyframe replays recorded pause
	 * screens, so hand PolyPlus the idle recording view it would have shown while recording.
	 */
	fun replayRecordingView(): Any? = if (!FabricLoader.getInstance().isModLoaded("polyplus")) null else recordingIdleView

	private fun <T> attempt(call: () -> T): T? = try {
		call()
	} catch (e: ReflectiveOperationException) {
		LOGGER.warn("Could not reach the PolyPlus pause screen", e)
		null
	} catch (e: LinkageError) {
		LOGGER.warn("Could not reach the PolyPlus pause screen", e)
		null
	} catch (e: NoSuchElementException) {
		LOGGER.warn("Could not reach the PolyPlus pause screen", e)
		null
	}
}
