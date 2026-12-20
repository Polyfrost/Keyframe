package org.polyfrost.keyframe.export

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import org.polyfrost.keyframe.compat.*
import org.polyfrost.keyframe.editor.Editor
import org.polyfrost.keyframe.editor.hudArea
import org.polyfrost.keyframe.mixin.Mixin_Window_Editor
import org.polyfrost.keyframe.playback.Keyframe
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.HudViewport
import kotlin.math.ceil

private const val BLACK = 0xFF000000.toInt()

object PreviewFrame {
	var fitX = 0f
		private set

	var fitScale = 0f
		private set

	private var windowGuiWidth = 0
	private var windowGuiHeight = 0

	fun draw(graphics: GuiGraphicsExtractor) {
		val area = PreviewTexture.bounds ?: return
		if (!Keyframe.previewing && !Editor.frozen) return
		val view = PreviewTexture.target() ?: return
		val mc = Minecraft.getInstance()
		val window = mc.window
		val left = (area.left * window.width).toInt()
		val top = (area.top * window.height).toInt()
		val right = (area.right * window.width).toInt()
		val bottom = (area.bottom * window.height).toInt()
		graphics.pose().pushMatrix().scale(1f / window.guiScale)
		graphics.fill(left, top, right, bottom, BLACK)
		graphics.blitPreview(view, left, top, right, bottom, PreviewTexture.crop.u0, PreviewTexture.crop.u1, 1f, 0f)
		graphics.pose().popMatrix()
	}

	@JvmOverloads
	fun fitGui(graphics: GuiGraphicsExtractor, screenScale: Int? = null, extract: Runnable) {
		if (!Keyframe.previewing || Editor.away || PreviewTexture.bounds == null) {
			HudManager.viewport = null
			return extract.run()
		}
		val mc = Minecraft.getInstance()
		val window = mc.window
		val guiWidth = window.guiScaledWidth
		val guiHeight = window.guiScaledHeight
		val area = hudArea(guiWidth, guiHeight, PreviewTexture.crop, exportGuiHeight(screenScale ?: mc.options.guiScale().get()))
		val pixels = window.guiScale.toFloat()
		if (screenScale == null) HudManager.viewport = HudViewport(area.x * pixels, 0f, area.width.toFloat(), area.height.toFloat(), area.scale * pixels)
		@Suppress("CAST_NEVER_SUCCEEDS")
		val sizes = window as Mixin_Window_Editor
		graphics.pose().pushMatrix().translate(area.x, 0f).scale(area.scale)
		sizes.`keyframe$setGuiScaledWidth`(area.width)
		sizes.`keyframe$setGuiScaledHeight`(area.height)
		fitX = area.x
		fitScale = area.scale
		windowGuiWidth = guiWidth
		windowGuiHeight = guiHeight
		try {
			extract.run()
		} finally {
			fitScale = 0f
			sizes.`keyframe$setGuiScaledWidth`(guiWidth)
			sizes.`keyframe$setGuiScaledHeight`(guiHeight)
			graphics.pose().popMatrix()
		}
	}

	fun unfitted(draw: Runnable) {
		if (fitScale == 0f) return draw.run()
		val window = Minecraft.getInstance().window
		@Suppress("CAST_NEVER_SUCCEEDS")
		val sizes = window as Mixin_Window_Editor
		val fitWidth = window.guiScaledWidth
		val fitHeight = window.guiScaledHeight
		sizes.`keyframe$setGuiScaledWidth`(windowGuiWidth)
		sizes.`keyframe$setGuiScaledHeight`(windowGuiHeight)
		try {
			draw.run()
		} finally {
			sizes.`keyframe$setGuiScaledWidth`(fitWidth)
			sizes.`keyframe$setGuiScaledHeight`(fitHeight)
		}
	}

	private fun exportGuiHeight(guiScale: Int): Int {
		val mc = Minecraft.getInstance()
		val window = mc.window
		val width = window.width
		val height = window.height
		window.width = Editor.exportWidth
		window.height = Editor.exportHeight
		val scale = window.calculateScale(guiScale, mc.isEnforceUnicode)
		window.width = width
		window.height = height
		return ceil(Editor.exportHeight.toDouble() / scale).toInt()
	}
}
