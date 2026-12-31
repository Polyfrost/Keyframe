package org.polyfrost.keyframe.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import net.minecraft.client.Minecraft
//? if <1.21.11 {
/*import org.polyfrost.keyframe.compat.hasShiftDown
*///?}
//? if >=1.21.11 <26.2 {
/*import org.polyfrost.keyframe.compat.map
*///?}
import org.polyfrost.keyframe.playback.Keyframe
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.theme.PolyTheme
import kotlin.math.abs

private val SNAP_REACH = 6.dp
private val CORNER_GRAB = 8.dp
private val CORNER_SIZE = 5.dp
private val FRAME_GUIDES = listOf(0f, 0.5f, 1f)

private fun shownTitles(): List<Int> = Editor.titles.indices.filter {
    val title = Editor.titles[it]
    title.text.isNotBlank() && Editor.playhead >= title.start && Editor.playhead < title.end
}

private fun TitleBox.corners() = listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))

private fun snap(center: Float, half: Float, targets: List<Float>, reach: Float): Pair<Float, Float?> {
    var shift = 0f
    var guide: Float? = null
    for (target in targets) for (edge in listOf(-half, 0f, half)) {
        val gap = target - (center + edge)
        if (abs(gap) <= reach && (guide == null || abs(gap) < abs(shift))) {
            shift = gap
            guide = target
        }
    }
    return center + shift to guide
}

// PolyDesign marks its theme as experimental
@OptIn(ExperimentalDesignUiApi::class)
@Composable
internal fun TitleHandles(aspect: Float, modifier: Modifier = Modifier) {
    if (!Editor.live || !Keyframe.previewing || Editor.flying) return
    val accent = PolyTheme.accent
    var hovered by remember { mutableStateOf<Int?>(null) }
    var guideX by remember { mutableStateOf<Float?>(null) }
    var guideY by remember { mutableStateOf<Float?>(null) }
    Canvas(
        modifier
            .pointerInput(aspect) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val at = event.changes.firstOrNull()?.position
                        hovered = if (event.type == PointerEventType.Exit || at == null) null
                        else shownTitles().lastOrNull { titleBox(Editor.titles[it], aspect).let { box -> at.x / size.width in box.left..box.right && at.y / size.height in box.top..box.bottom } }
                    }
                }
            }
            .pointerInput(aspect) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val width = size.width.toFloat()
                    val height = size.height.toFloat()
                    val start = Offset(down.position.x / width, down.position.y / height)
                    val grab = CORNER_GRAB.toPx()
                    fun nearCorner(box: TitleBox) = box.corners().any { abs(it.x - start.x) * width <= grab && abs(it.y - start.y) * height <= grab }
                    val shown = shownTitles()
                    val selected = Editor.selectedTitle?.takeIf { it in shown && nearCorner(titleBox(Editor.titles[it], aspect)) }
                    val index = selected ?: shown.lastOrNull {
                        val box = titleBox(Editor.titles[it], aspect)
                        start.x in box.left..box.right && start.y in box.top..box.bottom
                    } ?: return@awaitEachGesture
                    down.consume()
                    Editor.selectedTitle = index
                    val before = Editor.titles
                    val title = before[index]
                    val box = titleBox(title, aspect)
                    val resizing = selected != null
                    val others = (shown - index).map { titleBox(before[it], aspect) }
                    val targetsX = FRAME_GUIDES + others.flatMap { listOf(it.left, it.centerX, it.right) }
                    val targetsY = FRAME_GUIDES + others.flatMap { listOf(it.top, it.centerY, it.bottom) }
                    val startReach = (Offset((start.x - box.centerX) * width, (start.y - box.centerY) * height)).getDistance()
                    drag(down.id) { change ->
                        val at = Offset(change.position.x / width, change.position.y / height)
                        val next = if (resizing) {
                            val reach = Offset((at.x - box.centerX) * width, (at.y - box.centerY) * height).getDistance()
                            title.copy(height = (title.height * reach / maxOf(startReach, 1f)).coerceIn(TITLE_HEIGHTS))
                        } else {
                            val free = Minecraft.getInstance().hasShiftDown()
                            val (x, snapX) = snap(box.centerX + at.x - start.x, box.width / 2, targetsX, if (free) 0f else SNAP_REACH.toPx() / width)
                            val (y, snapY) = snap(box.centerY + at.y - start.y, box.height / 2, targetsY, if (free) 0f else SNAP_REACH.toPx() / height)
                            guideX = snapX
                            guideY = snapY
                            title.copy(x = Math.clamp(x, box.width / 2, 1 - box.width / 2), y = Math.clamp(y, box.height / 2, 1 - box.height / 2))
                        }
                        Editor.previewTitles(before.toMutableList().apply { set(index, next) })
                        change.consume()
                    }
                    guideX = null
                    guideY = null
                    Editor.finishTitleEdit(before)
                }
            },
    ) {
        val line = 1.dp.toPx()
        val corner = CORNER_SIZE.toPx()
        for (index in shownTitles()) {
            val selected = index == Editor.selectedTitle
            if (!selected && index != hovered) continue
            val box = titleBox(Editor.titles[index], aspect)
            val topLeft = Offset(box.left * size.width, box.top * size.height)
            drawRect(if (selected) accent else accent.copy(alpha = 0.5f), topLeft, Size(box.width * size.width, box.height * size.height), style = Stroke(line))
            if (selected) box.corners().forEach { drawRect(accent, Offset(it.x * size.width - corner / 2, it.y * size.height - corner / 2), Size(corner, corner)) }
        }
        guideX?.let { drawLine(accent, Offset(it * size.width, 0f), Offset(it * size.width, size.height), line) }
        guideY?.let { drawLine(accent, Offset(0f, it * size.height), Offset(size.width, it * size.height), line) }
    }
}
