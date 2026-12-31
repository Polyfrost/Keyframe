@file:OptIn(ExperimentalOneConfigUiApi::class)

package org.polyfrost.keyframe.editor

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.minecraft.client.Minecraft
//? if <1.21.11 {
/*import org.polyfrost.keyframe.compat.hasShiftDown
*///?}
import org.polyfrost.keyframe.recording.RecordingInfo
import org.polyfrost.keyframe.recording.dayLabel
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.components.Icon
import org.polyfrost.oneconfig.api.ui.v1.components.onClick
import org.polyfrost.oneconfig.api.ui.v1.components.rememberInteractionSource
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme
import java.time.LocalDate

private val CARD_WIDTH = 230.dp
private val FILTER_WIDTH = 520.dp
private val PAGE_PADDING = 24.dp

@Composable
internal fun ReplaysPage() {
	Column(Modifier.fillMaxSize().background(OneConfigTheme.current.pageBackground.copy(alpha = 1f)).releasesFocus()) {
		Bar {
			PanelIcon("left-arrow", "Close (Esc)") { Editor.close() }
			Label("Replays", Modifier.weight(1f).padding(horizontal = PANEL_GAP), size = 15.sp, weight = FontWeight.SemiBold)
			ActionButton("Open the editor", "scissors") { Editor.show(EditorPage.EDIT) }
			BarIcons()
		}
		HorizontalLine()
		LibraryFilters(Modifier.padding(start = PAGE_PADDING, top = PANEL_PADDING).widthIn(max = FILTER_WIDTH))
		val shown = Editor.shown(Editor.libraryTab)
		if (shown.isEmpty()) {
			Box(Modifier.fillMaxWidth().weight(1f).padding(PAGE_PADDING), contentAlignment = Alignment.Center) {
				Label(emptyLibrary(), color = muted(), size = 15.sp, wrap = true)
			}
			return@Column
		}
		val today = LocalDate.now()
		val grid = rememberLazyGridState()
		Box(Modifier.fillMaxWidth().weight(1f)) {
			LazyVerticalGrid(
				GridCells.Adaptive(CARD_WIDTH),
				state = grid,
				contentPadding = PaddingValues(start = PAGE_PADDING, end = PAGE_PADDING + LocalScrollbarStyle.current.thickness, bottom = PAGE_PADDING),
				horizontalArrangement = Arrangement.spacedBy(PANEL_PADDING),
				verticalArrangement = Arrangement.spacedBy(PANEL_PADDING),
			) {
				shown.groupBy { dayLabel(it.recordedAt?.toLocalDate(), today) }.forEach { (day, infos) ->
					item(key = "day:$day", span = { GridItemSpan(maxLineSpan) }) {
						Label(day, Modifier.padding(top = PANEL_GAP), muted(), 12.sp, FontWeight.Medium)
					}
					items(infos, key = { it.key }) { ReplayCard(it, Modifier.animateItem()) }
				}
			}
			VerticalScrollbar(rememberScrollbarAdapter(grid), Modifier.align(Alignment.CenterEnd).fillMaxHeight())
		}
	}
}

@Composable
private fun ReplayCard(info: RecordingInfo, modifier: Modifier = Modifier) {
	val theme = OneConfigTheme.current
	val card = rememberInteractionSource()
	val hovered by card.collectIsHoveredAsState()
	val background by animateColorAsState(if (hovered) theme.chipBackground else theme.componentBackground)
	val starred = info.key in Editor.starred
	var renaming by remember { mutableStateOf(false) }
	Column(Modifier.then(modifier).clip(theme.backgroundShape).drawBehind { drawRect(background) }.hoverable(card)) {
		Box(
			Modifier.fillMaxWidth().aspectRatio(16f / 9f).onClick(rememberInteractionSource(), true) { Editor.open(info, EditorPage.WATCH) },
			contentAlignment = Alignment.Center,
		) {
			RecordingPreview(info, Modifier.fillMaxSize())
			val play by animateFloatAsState(if (hovered || previewThumbnail(info) == null) 1f else 0f, tween(FADE_MILLIS))
			Box(
				Modifier.graphicsLayer { alpha = play }.size(44.dp).clip(theme.buttonShape).background(Color.Black.copy(alpha = 0.6f)),
				contentAlignment = Alignment.Center,
			) { Icon(PLAY_ICON, "Watch", Modifier.size(20.dp), Color.White) }
		}
		Column(Modifier.padding(PANEL_PADDING), verticalArrangement = Arrangement.spacedBy(PANEL_GAP)) {
			if (renaming) {
				TextInput(Editor.label(info), Modifier.fillMaxWidth(), focusNow = true, filter = { it.take(MAX_NAME_LENGTH) }) {
					Editor.rename(info, it)
					renaming = false
					Editor.label(info)
				}
			} else {
				Column {
					Label(Editor.label(info), weight = FontWeight.Medium)
					Label(recordingDetail(info), color = muted(), size = 11.sp)
				}
			}
			Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
				ActionButton("Watch", null, Modifier.weight(1f)) { Editor.open(info, EditorPage.WATCH) }
				ActionButton("Export", null, Modifier.weight(1f), primary = true) { Editor.open(info, EditorPage.EXPORT) }
			}
			Row(verticalAlignment = Alignment.CenterVertically) {
				PanelIcon("scissors", "Edit") { Editor.open(info, EditorPage.EDIT) }
				PanelIcon("text-input", "Rename") { renaming = true }
				PanelIcon(if (starred) "star-filled" else "star", if (starred) "Remove from favorites" else "Add to favorites") { Editor.toggleStar(info) }
				PanelIcon("folder", REVEAL_TIP) { Editor.reveal(info.path) }
				Box(Modifier.weight(1f))
				PanelIcon("trash", "Delete (Shift to skip confirmation)") {
					Editor.deleting = listOf(info)
					if (Minecraft.getInstance().hasShiftDown()) Editor.confirmDelete()
				}
			}
		}
	}
}
