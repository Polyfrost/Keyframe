package org.polyfrost.keyframe.editor

import net.minecraft.client.Minecraft
//? if >=1.21.1 <1.21.11 {
/*import org.polyfrost.keyframe.compat.popMatrix
import org.polyfrost.keyframe.compat.pushMatrix
import org.polyfrost.keyframe.compat.scale
*///?}
//? if >=1.21.11 <26.2 {
/*import org.polyfrost.keyframe.compat.map
*///?}
import org.polyfrost.keyframe.export.Export
import org.polyfrost.keyframe.export.TitleSpan
import org.polyfrost.keyframe.playback.Keyframe
import kotlin.math.roundToInt
import kotlin.math.sqrt
//? if >=1.21.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor
//?} else {
/*import net.minecraft.client.gui.GuiElement
import net.minecraft.client.render.Window
import com.mojang.blaze3d.platform.GlStateManager
import org.polyfrost.keyframe.export.PreviewFrame
*///?}

private const val BACKDROP = 0x99000000.toInt()
private const val PAD = 3
private const val MAX_WIDTH = 0.9f

internal data class TitlePlacement(val x: Int, val y: Int, val scale: Float)

internal data class TitleBox(val left: Float, val top: Float, val width: Float, val height: Float, val scale: Float) {
    val right get() = left + width
    val bottom get() = top + height
    val centerX get() = left + width / 2
    val centerY get() = top + height / 2
}

internal fun titleBox(x: Float, y: Float, height: Float, aspect: Float, textWidth: Int, lineHeight: Int): TitleBox {
    val scale = minOf(height / lineHeight, aspect * MAX_WIDTH / (textWidth + PAD * 2))
    val width = (textWidth + PAD * 2) * scale / aspect
    val boxHeight = (lineHeight + PAD * 2) * scale
    return TitleBox(Math.clamp(x - width / 2, 0f, 1 - width), Math.clamp(y - boxHeight / 2, 0f, 1 - boxHeight), width, boxHeight, scale)
}

internal fun titleBox(title: TimelineTitle, aspect: Float): TitleBox {
    val (width, lineHeight) = titleMetrics(title.text)
    return titleBox(title.x, title.y, title.height, aspect, width, lineHeight)
}

internal fun titleMetrics(text: String): Pair<Int, Int> {
    val font = Minecraft.getInstance().font
    return font.width(text) to font.lineHeight
}

internal fun placeTitle(title: TitleSpan, guiWidth: Int, guiHeight: Int, textWidth: Int, lineHeight: Int): TitlePlacement {
    val box = titleBox(title.x, title.y, title.height, guiWidth.toFloat() / guiHeight, textWidth, lineHeight)
    val scale = box.scale * guiHeight
    return TitlePlacement((box.left * guiWidth / scale).toInt() + PAD, (box.top * guiHeight / scale).toInt() + PAD, scale)
}

internal fun backdrop(title: TitleSpan, place: TitlePlacement, textWidth: Int, lineHeight: Int, fill: (Int, Int, Int, Int) -> Unit) {
    if (title.background == TitleBackground.NONE) return
    val left = ((place.x - PAD) * place.scale).roundToInt()
    val top = ((place.y - PAD) * place.scale).roundToInt()
    val right = ((place.x + textWidth + PAD) * place.scale).roundToInt()
    val bottom = ((place.y + lineHeight + PAD - 1) * place.scale).roundToInt()
    val radius = if (title.background == TitleBackground.ROUNDED) (bottom - top) / 4 else 0
    for (row in 0 until radius) {
        val dy = radius - row - 0.5
        val inset = (radius - sqrt(radius * radius - dy * dy)).roundToInt()
        fill(left + inset, top + row, right - inset, top + row + 1)
        fill(left + inset, bottom - row - 1, right - inset, bottom - row)
    }
    fill(left, top + radius, right, bottom - radius)
}

object TitleOverlay {
    private fun shown(): List<TitleSpan> {
        if (Export.active) {
            val time = Export.titleSeconds() ?: return emptyList()
            return Export.titles.filter { it.text.isNotBlank() && time >= it.from && time < it.to }
        }
        if (!Keyframe.previewing) return emptyList()
        return titlesAt(Editor.titles, Editor.playhead).filter { it.text.isNotBlank() }.map { TitleSpan(it.text, 0f, 0f, it.x, it.y, it.height, it.background, it.color) }
    }

    //? if >=1.21.1 {
    @JvmStatic
    fun extract(graphics: GuiGraphicsExtractor) {
        val titles = shown()
        if (titles.isEmpty()) return
        val font = Minecraft.getInstance().font
        for (title in titles) {
            val textWidth = font.width(title.text)
            val place = placeTitle(title, graphics.guiWidth(), graphics.guiHeight(), textWidth, font.lineHeight)
            val (x, y, scale) = place
            backdrop(title, place, textWidth, font.lineHeight) { l, t, r, b -> graphics.fill(l, t, r, b, BACKDROP) }
            graphics.pose().pushMatrix().scale(scale)
            //? if >=26.1 {
            graphics.text(font, title.text, x, y, title.color, true)
            //?} else
            /*graphics.drawString(font, title.text, x, y, title.color, true)*/
            graphics.pose().popMatrix()
        }
    }
    //?} else {
    /*@JvmStatic
    fun draw() {
        val titles = shown()
        if (titles.isEmpty()) return
        val mc = Minecraft.getInstance()
        val window = Window(mc)
        val guiWidth = PreviewFrame.guiWidth.takeIf { it > 0 } ?: window.width
        val guiHeight = PreviewFrame.guiHeight.takeIf { it > 0 } ?: window.height
        val font = mc.font
        for (title in titles) {
            val textWidth = font.width(title.text)
            val place = placeTitle(title, guiWidth, guiHeight, textWidth, font.lineHeight)
            val (x, y, scale) = place
            backdrop(title, place, textWidth, font.lineHeight) { l, t, r, b -> GuiElement.fill(l, t, r, b, BACKDROP) }
            GlStateManager.pushMatrix()
            GlStateManager.scalef(scale, scale, 1f)
            font.drawWithShadow(title.text, x.toFloat(), y.toFloat(), title.color)
            GlStateManager.popMatrix()
        }
    }
    *///?}
}
