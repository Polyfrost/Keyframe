package org.polyfrost.keyframe.playback

//? if 1.8.9 {
/*import androidx.compose.ui.geometry.Offset
import net.minecraft.client.gui.GuiElement
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.widget.OptionSliderWidget
import net.minecraft.client.gui.screens.ChatScreen
import net.minecraft.client.gui.screen.game.inventory.CreativeInventoryScreen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screen.game.inventory.SurvivalInventoryScreen
import net.minecraft.client.gui.screen.game.inventory.VillagerScreen
import net.minecraft.client.gui.screen.game.SignEditScreen
import net.minecraft.block.entity.SignBlockEntity
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher
import net.minecraft.text.LiteralText
import net.minecraft.inventory.menu.TraderMenu
import net.minecraft.client.gui.screens.PauseScreen
import net.minecraft.client.gui.widget.ListWidget
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.render.Window
import com.mojang.renderpearl.api.pipeline.RenderTarget
import net.minecraft.client.render.platform.GLX
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.platform.Lighting
import net.minecraft.client.render.vertex.DefaultVertexFormat
import net.minecraft.client.render.vertex.Tesselator
import net.minecraft.item.CreativeModeTab
import io.netty.buffer.ByteBuf
import net.minecraft.client.gui.screen.game.CommandBlockScreen
import net.minecraft.client.gui.screen.menu.AchievementsScreen
import net.minecraft.client.gui.screen.menu.StatsListener
import net.minecraft.client.gui.screen.menu.StatsScreen
import net.minecraft.client.gui.screen.menu.options.SoundsScreen
import net.minecraft.core.BlockPos
import net.minecraft.server.command.source.CommandExecutor
import net.minecraft.world.entity.Entity
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import org.polyfrost.keyframe.compat.BetterScreensCompat
import org.polyfrost.keyframe.compat.mainRenderTarget
import org.lwjgl.BufferUtils
import org.lwjgl.input.Mouse
import org.lwjgl.opengl.GL11
import org.polyfrost.compose.minecraft.platform.McWindow
import org.polyfrost.compose.minecraft.screen.ComposeScreen
import kotlin.reflect.KMutableProperty0
*///?}

//? if >=1.21.1 {
import androidx.compose.ui.geometry.Offset
//? if >=1.21.11
import com.mojang.blaze3d.platform.cursor.CursorType
import net.minecraft.client.gui.GuiGraphicsExtractor
//? if >=1.21.11 {
import net.minecraft.client.gui.components.AbstractScrollArea
//?} else
//import net.minecraft.client.gui.components.AbstractSelectionList
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.components.events.ContainerEventHandler
import net.minecraft.client.gui.components.events.GuiEventListener
//? if >=26.4
import net.minecraft.client.gui.components.inventory.SlotWidget
import net.minecraft.client.gui.screens.ChatScreen
import net.minecraft.client.gui.screens.LevelLoadingScreen
import net.minecraft.client.gui.screens.PauseScreen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen
import net.minecraft.client.gui.screens.achievement.StatsScreen
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen
import net.minecraft.client.multiplayer.ClientAdvancements
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.client.gui.screens.inventory.MerchantScreen
//? if >=1.21.11 {
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.input.MouseButtonInfo
//?}
//? if >=1.21.11
import net.minecraft.client.gui.GuiPipeline
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.inventory.RecipeBookMenu
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.resources.Identifier
import net.minecraft.world.inventory.Slot
import net.minecraft.world.scores.DisplaySlot
import org.polyfrost.compose.minecraft.screen.ComposeScreen
//?}
import net.minecraft.client.player.LocalPlayer
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import org.polyfrost.keyframe.compat.ChattingCompat
import org.polyfrost.keyframe.KeyframeMod
import org.polyfrost.keyframe.compat.PolyPlusCompat
import org.polyfrost.keyframe.compat.profilerChart
//? if <1.21.1 {
/*import org.polyfrost.keyframe.compat.LevelLoadingScreen
import org.polyfrost.keyframe.compat.clientSideCloseContainer
import org.polyfrost.keyframe.compat.tick
*///?}
//? if <1.21.11 {
/*import org.polyfrost.keyframe.compat.debugEntries
*///?}
//? if <26.2 {
/*import org.polyfrost.keyframe.compat.hud
import org.polyfrost.keyframe.compat.isHidden
import org.polyfrost.keyframe.compat.screen
import org.polyfrost.keyframe.compat.setScreen
import org.polyfrost.keyframe.compat.toggle
*///?}
//? if >=1.21.1 {
import org.polyfrost.keyframe.compat.BetterScreensCompat
import org.polyfrost.keyframe.compat.heldMouseButtons
//?}
//? if >=1.21.1 <1.21.11 {
/*import org.polyfrost.keyframe.compat.init
import org.polyfrost.keyframe.compat.popMatrix
import org.polyfrost.keyframe.compat.pushMatrix
import org.polyfrost.keyframe.compat.scale
import org.polyfrost.keyframe.compat.translate
*///?}
//? if >=1.21.11 <26.2 {
/*import org.polyfrost.keyframe.compat.map
*///?}
import org.polyfrost.keyframe.editor.Editor
import org.polyfrost.keyframe.export.Export
import org.polyfrost.keyframe.export.PreviewFrame
import org.polyfrost.keyframe.recording.ReplayFile
import org.polyfrost.keyframe.recording.ReplayReader
import org.polyfrost.keyframe.recording.ReplayRecord
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyPressMode
import org.slf4j.LoggerFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException
import java.lang.reflect.Modifier
import java.nio.ByteBuffer
//? if 1.8.9
//import kotlin.math.ceil
import kotlin.math.floor

private const val CURSOR_PAYLOAD_LEN = 17
private const val LEGACY_CURSOR_PAYLOAD_LEN = 16
private const val REPLAYED_BUTTONS = 3
private const val DEBUG_OVERLAY = 1
private const val TAB_LIST = 2
private const val HIDE_GUI = 4
private const val PROFILER_CHART = 8
private const val CHAT_PEEK = 16
private const val HUDS_HIDDEN_BY_KEY = 32
private const val RECIPE_BOOK = 64
private const val UNRECORDED_SCREEN_GRACE_TICKS = 2
private const val STAGE_EXIT_TICKS = 20

class CursorSample(override val time: Double, val x: Float, val y: Float, val guiScale: Int, val buttons: Int = 0) : Timed {
    val mouseX: Int get() = floor(x).toInt()

    //? if >=1.21.1 {
    val mouseY: Int get() = floor(y).toInt()
    //?} else
    //val mouseY: Int get() = ceil(y).toInt()
}

internal fun encodeCursor(partial: Float, x: Float, y: Float, guiScale: Int, buttons: Int = 0): ByteArray =
    ByteBuffer.allocate(CURSOR_PAYLOAD_LEN).putFloat(partial).putFloat(x).putFloat(y).putInt(guiScale).put(buttons.toByte()).array()

internal fun decodeCursor(record: ReplayRecord): CursorSample? {
    if (record.type != ReplayFile.INPUT || (record.payload.size != CURSOR_PAYLOAD_LEN && record.payload.size != LEGACY_CURSOR_PAYLOAD_LEN)) return null
    val buffer = ByteBuffer.wrap(record.payload)
    val time = record.tick + buffer.getFloat().toDouble()
    val x = buffer.getFloat()
    val y = buffer.getFloat()
    val guiScale = buffer.getInt()
    return CursorSample(time, x, y, guiScale, if (buffer.hasRemaining()) buffer.get().toInt() else 0)
}

internal fun interpolateCursor(before: CursorSample, after: CursorSample, time: Double): CursorSample {
    val progress = progress(before, after, time)
    return CursorSample(time, before.x + (after.x - before.x) * progress, before.y + (after.y - before.y) * progress, after.guiScale, before.buttons)
}

data class ScreenState(
    val debugOverlay: Boolean,
    val tabList: Boolean,
    val hideGui: Boolean,
    val screen: String,
    val creativeTab: String,
    val creativeScroll: Float,
    val editBoxes: List<String>,
    val scrollAreas: List<Double>,
    val profilerChart: Boolean = false,
    val chatPeek: Boolean = false,
    val chatScroll: Int = 0,
    val hudsHiddenByKey: Boolean = false,
    val hudKeys: List<String> = emptyList(),
    val page: String = "",
    val dragMode: Int = -1,
    val dragSlots: List<Int> = emptyList(),
    val tradePage: Int = 0,
    val recipeBook: Boolean = false,
    val selectedList: Int = -1,
    val mapView: List<Double> = emptyList(),
    val buttons: List<String> = emptyList(),
    val sliders: List<Float> = emptyList(),
    val tradeScroll: Int = 0,
    val buttonIds: List<Int> = emptyList(),
)

internal fun encodeScreenState(state: ScreenState): ByteArray {
    val bytes = ByteArrayOutputStream()
    DataOutputStream(bytes).run {
        writeByte(
            (if (state.debugOverlay) DEBUG_OVERLAY else 0) or
                (if (state.tabList) TAB_LIST else 0) or
                (if (state.hideGui) HIDE_GUI else 0) or
                (if (state.profilerChart) PROFILER_CHART else 0) or
                (if (state.chatPeek) CHAT_PEEK else 0) or
                (if (state.hudsHiddenByKey) HUDS_HIDDEN_BY_KEY else 0) or
                (if (state.recipeBook) RECIPE_BOOK else 0),
        )
        writeText(state.screen)
        writeText(state.creativeTab)
        writeFloat(state.creativeScroll)
        writeInt(state.editBoxes.size)
        state.editBoxes.forEach { writeText(it) }
        writeInt(state.scrollAreas.size)
        state.scrollAreas.forEach { writeDouble(it) }
        writeInt(state.chatScroll)
        writeInt(state.hudKeys.size)
        state.hudKeys.forEach { writeText(it) }
        writeText(state.page)
        writeInt(state.dragMode)
        writeInt(state.dragSlots.size)
        state.dragSlots.forEach { writeInt(it) }
        writeInt(state.tradePage)
        writeInt(state.selectedList)
        writeInt(state.mapView.size)
        state.mapView.forEach { writeDouble(it) }
        writeInt(state.buttons.size)
        state.buttons.forEach { writeText(it) }
        writeInt(state.sliders.size)
        state.sliders.forEach { writeFloat(it) }
        writeInt(state.tradeScroll)
        writeInt(state.buttonIds.size)
        state.buttonIds.forEach { writeInt(it) }
    }
    return bytes.toByteArray()
}

internal fun decodeScreenState(payload: ByteArray): ScreenState? = try {
    DataInputStream(ByteArrayInputStream(payload)).run {
        val flags = readUnsignedByte()
        ScreenState(
            flags and DEBUG_OVERLAY != 0,
            flags and TAB_LIST != 0,
            flags and HIDE_GUI != 0,
            readText(),
            readText(),
            readFloat(),
            readList { readText() },
            readList { readDouble() },
            flags and PROFILER_CHART != 0,
            flags and CHAT_PEEK != 0,
            if (available() == 0) 0 else readInt(),
            flags and HUDS_HIDDEN_BY_KEY != 0,
            if (available() == 0) emptyList() else readList { readText() },
            if (available() == 0) "" else readText(),
            if (available() == 0) -1 else readInt(),
            if (available() == 0) emptyList() else readList { readInt() },
            if (available() == 0) 0 else readInt(),
            flags and RECIPE_BOOK != 0,
            if (available() == 0) -1 else readInt(),
            if (available() == 0) emptyList() else readList { readDouble() },
            if (available() == 0) emptyList() else readList { readText() },
            if (available() == 0) emptyList() else readList { readFloat() },
            if (available() == 0) 0 else readInt(),
            if (available() == 0) emptyList() else readList { readInt() },
        )
    }
} catch (_: IOException) {
    null
}

internal fun DataOutputStream.writeText(text: String) {
    val bytes = text.toByteArray(Charsets.UTF_8)
    writeInt(bytes.size)
    write(bytes)
}

internal fun DataInputStream.readText(): String {
    val length = readInt()
    if (length !in 0..available()) throw EOFException()
    return String(readNBytes(length), Charsets.UTF_8)
}

private fun <T> DataInputStream.readList(item: DataInputStream.() -> T): List<T> {
    val count = readInt()
    if (count !in 0..available()) throw EOFException()
    return List(count) { item() }
}

internal fun encodeTransition(screen: String, style: String?): ByteArray =
    (if (style == null) screen else "$screen\n$style").toByteArray(Charsets.UTF_8)

internal fun decodeTransition(payload: ByteArray): Pair<String, String?> {
    val parts = String(payload, Charsets.UTF_8).split('\n', limit = 2)
    return parts[0] to parts.getOrNull(1)
}

internal class ChangedPayload {
    private var last: ByteArray? = null

    fun changed(payload: ByteArray): Boolean {
        if (payload.contentEquals(last)) return false
        last = payload
        return true
    }

    fun reset() {
        last = null
    }
}

internal fun <N> flattened(nodes: List<N>, children: (N) -> List<N>): List<N> =
    nodes.flatMap { listOf(it) + flattened(children(it), children) }

private val AUTH_COMMANDS = setOf("login", "l", "log", "register", "reg", "changepassword", "changepw", "cp", "unregister", "unreg", "premium")

internal fun redactCommand(text: String): String {
    if (!text.startsWith("/")) return text
    val name = text.substring(1).substringBefore(' ')
    return if (name.lowercase().substringAfter(':') in AUTH_COMMANDS) text.substring(0, minOf(text.length, name.length + 2)) else text
}

internal fun construct(type: Class<*>, context: List<Any>, placeholder: (Class<*>) -> Any? = { null }): Any? {
    if (Modifier.isAbstract(type.modifiers)) return null
    for (constructor in type.constructors.sortedBy { it.parameterCount }) {
        val args = constructor.parameterTypes.map { param -> context.firstOrNull(param.kotlin.javaObjectType::isInstance) ?: placeholder(param) }
        if (null !in args) return constructor.newInstance(*args.toTypedArray())
    }
    return null
}

abstract class ScreenReplayCore {
    protected val logger = LoggerFactory.getLogger(KeyframeMod.MOD_ID)

    private var reader: ReplayReader? = null
    private var track: SampleTrack<CursorSample>? = null
    private var pending: String? = null
    private var recorded: String? = null
    private var recordedStyle: String? = null
    private var recordedAt = 0
    private var mismatchSince = -1
    var previewed: Screen? = null
        protected set
    private var state: ScreenState? = null
    private var tabList = false
    private var ownDebugOverlay = false
    private var ownHideGui = false
    private var ownProfilerChart = false
    private var ownChatPeek = false

    val screenAge: Int
        get() = Keyframe.tick - recordedAt

    protected abstract fun applyToScreen(screen: Screen, state: ScreenState)

    internal abstract fun create(name: String, player: LocalPlayer?, current: Screen?): Screen?

    protected open fun placeholder(type: Class<*>): Any? = null

    protected abstract fun pauseScreen(): Screen

    protected abstract fun adopted(screen: Screen)

    protected abstract var chatScroll: Int

    protected abstract fun sendClick(screen: Screen, cursor: CursorSample, button: Int, pressed: Boolean)

    private var clickTarget: Screen? = null
    private var clickTime = Double.NEGATIVE_INFINITY
    private var heldButtons = 0

    var clicking = false
        private set

    val replayedButtonHeld: Boolean
        get() = heldButtons != 0

    protected fun click(screen: Screen, cursor: CursorSample) {
        if (screen !is ComposeScreen) return
        val resync = screen !== clickTarget || cursor.time < clickTime
        val changed = if (resync) 0 else heldButtons xor cursor.buttons
        clickTarget = screen
        clickTime = cursor.time
        heldButtons = cursor.buttons
        if (changed == 0) return
        clicking = true
        try {
            for (button in 0 until REPLAYED_BUTTONS) {
                val bit = 1 shl button
                if (changed and bit != 0) sendClick(screen, cursor, button, cursor.buttons and bit != 0)
            }
        } finally {
            clicking = false
        }
    }

    fun begin(reader: ReplayReader) {
        val mc = Minecraft.getInstance()
        ownDebugOverlay = mc.debugEntries.isOverlayVisible
        ownHideGui = mc.gui.hud.isHidden
        ownProfilerChart = mc.profilerChart
        ownChatPeek = ChattingCompat.peeking()
        this.reader = reader
        track = SampleTrack({ _, before, after, _, time -> interpolateCursor(before, after, time) }) { generateSequence(reader::next).firstNotNullOfOrNull(::decodeCursor) }
    }

    fun end() {
        adopt(null)
        PolyPlusCompat.skip(STAGE_EXIT_TICKS)
        reader?.close()
        reader = null
        track = null
        pending = null
        recorded = null
        recordedStyle = null
        recordedAt = 0
        mismatchSince = -1
        state = null
        tabList = false
        showOverlays(ownDebugOverlay, ownHideGui, ownProfilerChart, ownChatPeek)
        chatScroll = 0
        HudManager.resetVisibilityKeys()
        clickTarget = null
        clickTime = Double.NEGATIVE_INFINITY
        heldButtons = 0
    }

    fun onTransition(record: ReplayRecord) {
        val (screen, style) = decodeTransition(record.payload)
        pending = screen
        recorded = screen
        recordedStyle = style
        recordedAt = record.tick
        mismatchSince = -1
        flush()
    }

    fun onState(record: ReplayRecord) {
        state = decodeScreenState(record.payload) ?: return
        applyState()
    }

    fun flush() {
        switchScreen()
        closeUnrecorded()
        applyState()
    }

    private fun closeUnrecorded() {
        val name = recorded ?: return
        if (pending != null || Keyframe.rolling) return
        val current = if (Keyframe.previewing) previewed else Minecraft.getInstance().gui.screen()
        if (current == null || current.javaClass.name == name) {
            mismatchSince = -1
            return
        }
        val tick = Keyframe.tick
        if (mismatchSince !in 0..tick) {
            mismatchSince = tick
        } else if (tick - mismatchSince >= UNRECORDED_SCREEN_GRACE_TICKS) {
            recorded = null
            pending = name
            switchScreen()
        }
    }

    private fun switchScreen() {
        val name = pending ?: return
        val mc = Minecraft.getInstance()
        val player = mc.player
        if ((player == null && !Keyframe.inMenu) || mc.gui.screen() is LevelLoadingScreen || Keyframe.rolling) return
        val current = if (Keyframe.previewing) previewed else mc.gui.screen()
        pending = null
        if (current?.javaClass?.name == name.ifEmpty { null }) return
        if (current != null) player?.clientSideCloseContainer()
        val screen = create(name, player, current)
        try {
            if (Keyframe.previewing) adopt(screen) else if (screen != null || (player == null && name.isEmpty())) mc.gui.setScreen(screen)
        } catch (e: RuntimeException) {
            drop(e)
        }
        if (screen == null) PolyPlusCompat.skip(screenAge)
    }

    protected fun applyState() {
        val state = state ?: return
        if (Keyframe.rolling) return
        tabList = state.tabList
        showOverlays(state.debugOverlay, state.hideGui, state.profilerChart, state.chatPeek)
        chatScroll = state.chatScroll
        showHudKeys(state.hudsHiddenByKey, state.hudKeys)
        val screen = (if (Keyframe.previewing) previewed else Minecraft.getInstance().gui.screen()) ?: return
        if (screen.width == 0 || screen.javaClass.name != state.screen) return
        try {
            applyToScreen(screen, state)
            if (!Editor.away) OneConfigPages.show(screen, state.page)
        } catch (e: RuntimeException) {
            logger.warn("Could not apply replayed state to {}", state.screen, e)
            this.state = state.copy(screen = "")
        }
    }

    private fun showOverlays(debugOverlay: Boolean, hideGui: Boolean, profilerChart: Boolean, chatPeek: Boolean) {
        ChattingCompat.setPeeking(chatPeek)
        val mc = Minecraft.getInstance()
        mc.debugEntries.isOverlayVisible = debugOverlay
        mc.profilerChart = profilerChart
        if (mc.gui.hud.isHidden != hideGui) mc.gui.hud.toggle()
    }

    protected fun hudKeys(): List<String> = HudManager.activeInstances.filter { it.visibilityKeyActive }.mapNotNull { it.tree?.id }

    private fun showHudKeys(hiddenByKey: Boolean, ids: List<String>) {
        if (hiddenByKey != HudManager.allHudsHiddenByKey) {
            HudManager.resetAllHudsKey()
            if (hiddenByKey) HudManager.allHudsKeyInput(true, KeyPressMode.Held, 0)
        }
        for (hud in HudManager.activeInstances) {
            val active = hud.tree?.id in ids
            if (active == hud.visibilityKeyActive) continue
            hud.resetVisibilityKey()
            if (active) hud.visibilityKeyInput(true)
        }
    }

    fun tabListDown(down: Boolean): Boolean = if (Keyframe.active) tabList else down

    fun adopt(screen: Screen?) {
        if (screen === previewed) return
        previewed?.takeIf { it.width > 0 }?.removed()
        previewed = screen
        PolyPlusCompat.onScreen(screen)
        if (screen != null) adopted(screen)
    }

    fun tickPreview() {
        try {
            previewed?.takeIf { it.width > 0 }?.tick()
        } catch (e: RuntimeException) {
            drop(e)
        }
    }

    fun drop(cause: RuntimeException) {
        logger.warn("Dropping a replayed screen that failed", cause)
        pending = ""
    }

    internal fun reflect(name: String, player: LocalPlayer?, current: Screen?): Screen? {
        val mc = Minecraft.getInstance()
        return try {
            val type = Class.forName(name, false, javaClass.classLoader)
            if (!Screen::class.java.isAssignableFrom(type)) return null
            construct(type, listOfNotNull(current, pauseScreen(), mc.options, mc.languageManager, player, player?.stats, mc.level, mc, false, PolyPlusCompat.style(name, recordedStyle)), ::placeholder) as Screen?
        } catch (e: ReflectiveOperationException) {
            logger.warn("Could not rebuild screen {}", name, e)
            null
        } catch (e: LinkageError) {
            logger.warn("Could not rebuild screen {}", name, e)
            null
        }
    }

    protected fun sample(deltaTracker: DeltaTracker, width: Int, height: Int): CursorSample? {
        val sample = track?.at(Keyframe.tick + deltaTracker.getGameTimeDeltaPartialTick(true).toDouble()) ?: return null
        return CursorSample(sample.time, width / 2 + sample.x, height / 2 + sample.y, sample.guiScale)
    }
}

//? if >=1.21.1 {
object ScreenReplay : ScreenReplayCore() {
    var extractingPreview = false
        private set

    @JvmField
    var bookScale = 1f

    override fun applyToScreen(screen: Screen, state: ScreenState) {
        applyRecipeBook(screen, state.recipeBook)
        val creative = screen as? CreativeModeInventoryScreen
        if (creative != null) {
            Identifier.tryParse(state.creativeTab)?.let(BuiltInRegistries.CREATIVE_MODE_TAB::getValue)?.let(creative::setSelectedTab)
        }
        if (screen is StatsScreen && state.selectedList >= 0) selectStatsList(screen, state.selectedList)
        if (screen is AdvancementsScreen && state.mapView.size == 3) applyMapView(screen, state.mapView)
        val widgets = widgets(screen)
        var edited = false
        widgets.filterIsInstance<EditBox>().zip(state.editBoxes).forEach { (box, text) ->
            if (box.value != text) {
                setText(box, text)
                edited = true
            }
        }
        if (screen is AbstractSignEditScreen) state.editBoxes.take(screen.messages.size).forEachIndexed { row, text -> screen.messages[row] = text }
        //? if >=1.21.11 {
        widgets.filterIsInstance<AbstractScrollArea>().zip(state.scrollAreas).forEach { (area, amount) ->
            if (area.scrollAmount() != amount) area.setScrollAmount(amount)
        }
        //?} else {
        /*widgets.filterIsInstance<AbstractSelectionList<*>>().zip(state.scrollAreas).forEach { (area, amount) ->
            if (area.scrollAmount != amount) area.setScrollAmount(amount)
        }
        *///?}
        if (creative != null) {
            if (edited) creative.refreshSearchResults()
            if (creative.scrollOffs != state.creativeScroll) {
                creative.scrollOffs = state.creativeScroll
                creative.menu.scrollTo(state.creativeScroll)
            }
        }
        if (screen is AbstractContainerScreen<*>) applyDrag(screen, state)
        if (screen is MerchantScreen) applyTrade(screen, state)
    }

    //? if >=1.21.11 {
    private fun selectedList(screen: StatsScreen): Int = screen.tabNavigationBar?.tabs?.indexOf(screen.tabManager.currentTab) ?: -1

    private fun selectStatsList(screen: StatsScreen, index: Int) {
        val bar = screen.tabNavigationBar ?: return
        if (index < bar.tabs.size && index != selectedList(screen)) bar.selectTab(index, false)
    }
    //?} else {
    /*private fun statsLists(screen: StatsScreen) = listOf(screen.statsList, screen.itemStatsList, screen.mobsStatsList)

    private fun selectedList(screen: StatsScreen): Int = screen.activeList?.let(statsLists(screen)::indexOf) ?: -1

    private fun selectStatsList(screen: StatsScreen, index: Int) {
        statsLists(screen).getOrNull(index)?.takeIf { it !== screen.activeList }?.let(screen::setActiveList)
    }
    *///?}

    private fun mapView(screen: AdvancementsScreen): List<Double> {
        val tab = screen.selectedTab ?: return emptyList()
        return listOf(screen.tabs.values.indexOf(tab).toDouble(), tab.scrollX, tab.scrollY)
    }

    private fun applyMapView(screen: AdvancementsScreen, view: List<Double>) {
        val (index, x, y) = view
        val tab = screen.tabs.values.elementAtOrNull(index.toInt()) ?: return
        screen.selectedTab = tab
        tab.scrollX = x
        tab.scrollY = y
        tab.centered = true
    }

    //? if >=26.4 {
    private fun selectedTrade(screen: MerchantScreen) = screen.selectedOfferIndex

    // the trade list is a normal scroll area here, which is recorded with the others
    @Suppress("FunctionOnlyReturningConstant", "UnusedParameter")
    private fun tradeScroll(screen: MerchantScreen) = 0

    private fun applyTrade(screen: MerchantScreen, state: ScreenState) {
        if (screen.selectedOfferIndex == state.tradePage) return
        screen.selectedOfferIndex = state.tradePage
        screen.menu.setSelectionHint(state.tradePage)
    }
    //?} else {
    /*private fun selectedTrade(screen: MerchantScreen) = screen.shopItem

    private fun tradeScroll(screen: MerchantScreen) = screen.scrollOff

    private fun applyTrade(screen: MerchantScreen, state: ScreenState) {
        screen.scrollOff = state.tradeScroll
        if (screen.shopItem == state.tradePage) return
        screen.shopItem = state.tradePage
        screen.menu.setSelectionHint(state.tradePage)
    }
    *///?}

    //? if >=1.21.11 {
    private fun recipeBookMenu(screen: Screen?): RecipeBookMenu? = (screen as? AbstractContainerScreen<*>)?.menu as? RecipeBookMenu
    //?} else
    //private fun recipeBookMenu(screen: Screen?): RecipeBookMenu<*, *>? = (screen as? AbstractContainerScreen<*>)?.menu as? RecipeBookMenu<*, *>

    private fun recipeBookOpen(screen: Screen?): Boolean {
        val menu = recipeBookMenu(screen) ?: return false
        return Minecraft.getInstance().player?.recipeBook?.isOpen(menu.recipeBookType) == true
    }

    private fun applyRecipeBook(screen: Screen, open: Boolean) {
        val menu = recipeBookMenu(screen) ?: return
        val book = Minecraft.getInstance().player?.recipeBook ?: return
        if (book.isOpen(menu.recipeBookType) == open) return
        book.setOpen(menu.recipeBookType, open)
        screen.init(screen.width, screen.height)
    }

    private fun applyDrag(screen: AbstractContainerScreen<*>, state: ScreenState) {
        val slots = screen.quickCraftSlots
        slots.clear()
        val entries = slotEntries(screen).associateBy(::slotOf)
        state.dragSlots.mapNotNullTo(slots) { screen.menu.slots.getOrNull(it)?.let(entries::get) }
        screen.isQuickCrafting = state.dragMode >= 0
        if (state.dragMode < 0) return
        screen.quickCraftingType = state.dragMode
        screen.recalculateQuickCraftRemaining()
    }

    private fun dragMode(screen: Screen?): Int {
        val container = screen as? AbstractContainerScreen<*> ?: return -1
        return if (container.isQuickCrafting) container.quickCraftingType else -1
    }

    private fun dragSlots(screen: Screen?): List<Int> {
        if (dragMode(screen) < 0) return emptyList()
        val container = screen as AbstractContainerScreen<*>
        return container.quickCraftSlots.map { container.menu.slots.indexOf(slotOf(it)) }
    }

    //? if >=26.4 {
    private fun slotEntries(screen: AbstractContainerScreen<*>): List<SlotWidget> = widgets(screen).filterIsInstance<SlotWidget>()

    private fun slotOf(entry: SlotWidget): Slot = entry.slot()
    //?} else {
    /*private fun slotEntries(screen: AbstractContainerScreen<*>): List<Slot> = screen.menu.slots

    private fun slotOf(entry: Slot): Slot = entry
    *///?}

    // Searchables filters its list from the responder, so it has to run
    private val searchablesBox: Class<*>? = try {
        Class.forName("com.blamejared.searchables.api.autcomplete.AutoCompletingEditBox", false, javaClass.classLoader)
    } catch (_: ClassNotFoundException) {
        null
    }

    private fun setText(box: EditBox, text: String) {
        val responder = box.responder
        if (searchablesBox?.isInstance(box) != true) box.responder = null
        box.setValue(text)
        box.responder = responder
    }

    private fun widgets(screen: Screen): List<GuiEventListener> =
        flattened(screen.children()) { (it as? ContainerEventHandler)?.children().orEmpty() }

    val typing: Boolean
        get() = Minecraft.getInstance().gui.screen()?.let(::widgets).orEmpty().any { it is EditBox && it.isFocused }

    fun sampleState(): ByteArray {
        val mc = Minecraft.getInstance()
        val screen = mc.gui.screen()
        val creative = screen as? CreativeModeInventoryScreen
        val widgets = screen?.let(::widgets).orEmpty()
        return encodeScreenState(
            ScreenState(
                mc.debugEntries.isOverlayVisible,
                tabListShown(mc),
                mc.gui.hud.isHidden,
                screen?.javaClass?.name.orEmpty(),
                creative?.let { BuiltInRegistries.CREATIVE_MODE_TAB.getKey(it.getSelectedTab())?.toString() }.orEmpty(),
                creative?.scrollOffs ?: 0f,
                (screen as? AbstractSignEditScreen)?.messages?.toList() ?: widgets.filterIsInstance<EditBox>().map { redactCommand(it.value) },
                //? if >=1.21.11 {
                widgets.filterIsInstance<AbstractScrollArea>().map { it.scrollAmount() },
                //?} else
                //widgets.filterIsInstance<AbstractSelectionList<*>>().map { it.scrollAmount },
                mc.profilerChart,
                ChattingCompat.peeking(),
                chatScroll,
                HudManager.allHudsHiddenByKey,
                hudKeys(),
                OneConfigPages.sample(screen),
                dragMode(screen),
                dragSlots(screen),
                tradePage = (screen as? MerchantScreen)?.let(::selectedTrade) ?: 0,
                recipeBook = recipeBookOpen(screen),
                tradeScroll = (screen as? MerchantScreen)?.let(::tradeScroll) ?: 0,
                selectedList = (screen as? StatsScreen)?.let(::selectedList) ?: -1,
                mapView = (screen as? AdvancementsScreen)?.let(::mapView).orEmpty(),
            ),
        )
    }

    private fun tabListShown(mc: Minecraft): Boolean {
        val level = mc.level ?: return false
        val player = mc.player ?: return false
        return mc.options.keyPlayerList.isDown &&
            (!mc.isLocalServer || player.connection.listedOnlinePlayers.size > 1 || level.scoreboard.getDisplayObjective(DisplaySlot.LIST) != null)
    }

    override fun adopted(screen: Screen) {
        screen.added()
    }

    override var chatScroll: Int
        get() = Minecraft.getInstance().gui.hud.chat.chatScrollbarPos
        set(value) {
            Minecraft.getInstance().gui.hud.chat.chatScrollbarPos = value
        }

    fun previewsChat(): Boolean = previewed is ChatScreen

    fun extractPreview(graphics: GuiGraphicsExtractor, deltaTracker: DeltaTracker) {
        if (FreeCamera.current != null) return
        val screen = previewed ?: return
        val containerScale = if (screen is AbstractContainerScreen<*>) BetterScreensCompat.containerScale() else null
        PreviewFrame.fitGui(graphics, containerScale) {
            val cursor = sample(deltaTracker, graphics)
            extractingPreview = true
            try {
                if (screen.width != graphics.guiWidth() || screen.height != graphics.guiHeight()) {
                    screen.init(graphics.guiWidth(), graphics.guiHeight())
                    (screen as? StatsScreen)?.onStatsUpdated()
                    //? if >=26.4 {
                    if (screen is MerchantScreen) screen.resize(graphics.guiWidth(), graphics.guiHeight())
                    //?}
                }
                if (cursor != null) aim(screen, graphics, cursor)
                //? if >=26.4 {
                withMouse(graphics, cursor?.mouseX ?: -1, cursor?.mouseY ?: -1) { screen.extractRenderStateWithTooltipAndSubtitles(graphics) }
                //?} else
                //screen.extractRenderStateWithTooltipAndSubtitles(graphics, cursor?.mouseX ?: -1, cursor?.mouseY ?: -1, deltaTracker.getGameTimeDeltaTicks())
                if (cursor != null) drawCursor(graphics, cursor)
            } catch (e: RuntimeException) {
                drop(e)
            } finally {
                extractingPreview = false
            }
            //? if >=1.21.11
            graphics.requestCursor(CursorType.DEFAULT)
        }
    }

    //? if >=26.4 {
    fun withMouse(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, extract: Runnable) {
        val realX = graphics.mouseX
        val realY = graphics.mouseY
        graphics.mouseX = mouseX
        graphics.mouseY = mouseY
        try {
            extract.run()
        } finally {
            graphics.mouseX = realX
            graphics.mouseY = realY
        }
    }
    //?}

    fun extractPreviewDebugOverlay(graphics: GuiGraphicsExtractor) {
        //? if >=1.21.11 {
        if (!Keyframe.previewing || !Export.renderHud()) return
        PreviewFrame.fitGui(graphics) { withPreviewedScreen { Minecraft.getInstance().gui.hud.extractDebugOverlay(graphics) } }
        //?}
    }

    //? if >=1.21.11 {
    private fun withPreviewedScreen(extract: () -> Unit) {
        //? if >=26.2 {
        val holder = Minecraft.getInstance().gui
        //?} else
        //val holder = Minecraft.getInstance()
        val editor = holder.screen
        holder.screen = previewed
        try {
            extract()
        } finally {
            holder.screen = editor
        }
    }
    //?}

    var extractedPreviewToasts = false

    fun extractPreviewToasts(graphics: GuiGraphicsExtractor) {
        if (!Keyframe.previewing) return
        extractedPreviewToasts = true
        if (!Export.renderHud()) return
        val mc = Minecraft.getInstance()
        PreviewFrame.fitGui(graphics) {
            //? if >=26.2 {
            mc.gui.toastManager().extractRenderState(graphics)
            //?} elif >=26.1 {
            /*mc.toastManager.extractRenderState(graphics)
            *///?} elif >=1.21.11 {
            /*mc.toastManager.render(graphics)
            *///?} else
            //mc.toasts.render(graphics)
        }
        //? if >=1.21.11
        graphics.nextStratum()
    }

    override fun pauseScreen() = PauseScreen(true)

    override fun create(name: String, player: LocalPlayer?, current: Screen?): Screen? = when (name) {
        InventoryScreen::class.java.name -> player?.let { InventoryScreen(it) }

        CreativeModeInventoryScreen::class.java.name -> player?.let {
            CreativeModeInventoryScreen(
                it,
                it.connection.enabledFeatures(),
                Minecraft.getInstance().options.operatorItemsTab().get(),
            )
        }

        PauseScreen::class.java.name -> PauseScreen(true)

        //? if >=1.21.11 {
        ChatScreen::class.java.name -> ChatScreen("", false)

        //?} else
        //ChatScreen::class.java.name -> ChatScreen("")
        "" -> null

        else -> reflect(name, player, current)
    }

    override fun placeholder(type: Class<*>): Any? {
        if (type == ClientAdvancements::class.java) return Minecraft.getInstance().player?.connection?.advancements
        if (!BlockEntity::class.java.isAssignableFrom(type)) return null
        return BuiltInRegistries.BLOCK.firstNotNullOfOrNull { block ->
            (block as? EntityBlock)?.newBlockEntity(BlockPos.ZERO, block.defaultBlockState())?.takeIf(type::isInstance)
        }
    }

    fun sampleCursor(deltaTracker: DeltaTracker): ByteArray {
        val mc = Minecraft.getInstance()
        val window = mc.window
        val mouse = mc.mouseHandler
        return encodeCursor(
            deltaTracker.getGameTimeDeltaPartialTick(true),
            (mouse.xpos * window.guiScaledWidth / window.screenWidth - window.guiScaledWidth / 2).toFloat(),
            (mouse.ypos * window.guiScaledHeight / window.screenHeight - window.guiScaledHeight / 2).toFloat(),
            //? if >=1.21.11 {
            window.guiScale,
            //?} else
            //window.guiScale.toInt(),
            heldMouseButtons(),
        )
    }

    fun cursor(deltaTracker: DeltaTracker, graphics: GuiGraphicsExtractor): CursorSample? =
        if (Keyframe.previewing) null else sample(deltaTracker, graphics)

    fun aim(screen: Screen, graphics: GuiGraphicsExtractor, cursor: CursorSample) {
        if (screen !is ComposeScreen) return
        val window = Minecraft.getInstance().window
        screen.testPointer = Offset(cursor.x * window.screenWidth / graphics.guiWidth(), cursor.y * window.screenHeight / graphics.guiHeight())
        click(screen, cursor)
    }

    override fun sendClick(screen: Screen, cursor: CursorSample, button: Int, pressed: Boolean) {
        //? if >=1.21.11 {
        val event = MouseButtonEvent(cursor.x.toDouble(), cursor.y.toDouble(), MouseButtonInfo(button, 0))
        if (pressed) screen.mouseClicked(event, false) else screen.mouseReleased(event)
        //?} else {
        /*if (pressed) screen.mouseClicked(cursor.x.toDouble(), cursor.y.toDouble(), button)
        else screen.mouseReleased(cursor.x.toDouble(), cursor.y.toDouble(), button)
        *///?}
    }

    fun showsReplayedScreen(): Boolean = Keyframe.previewing || FreeCamera.current == null

    private fun sample(deltaTracker: DeltaTracker, graphics: GuiGraphicsExtractor): CursorSample? =
        sample(deltaTracker, graphics.guiWidth(), graphics.guiHeight())

    fun drawCursor(graphics: GuiGraphicsExtractor, cursor: CursorSample) {
        if (!showsReplayedScreen()) return
        val image = SystemCursor.get() ?: return
        graphics.pose().pushMatrix().translate(cursor.x, cursor.y).scale(image.scale / cursor.guiScale)
        //? if >=1.21.11 {
        graphics.blit(GuiPipeline.TEXTURED, image.texture, -image.hotX, -image.hotY, 0f, 0f, image.width, image.height, image.width, image.height)
        //?} else
        //graphics.blit(image.texture, -image.hotX, -image.hotY, 0f, 0f, image.width, image.height, image.width, image.height)
        graphics.pose().popMatrix()
    }
}
//?}

//? if 1.8.9 {
/*object ScreenReplay : ScreenReplayCore() {
    @JvmStatic
    var drawingPreview: Screen? = null
        private set

    private var detachedTarget: RenderTarget? = null

    private var cursorOverCompose: CursorSample? = null

    private val viewport = BufferUtils.createIntBuffer(16)

    override fun applyToScreen(screen: Screen, state: ScreenState) {
        val creative = screen as? CreativeInventoryScreen
        state.creativeTab.toIntOrNull()?.let { CreativeModeTab.ALL.getOrNull(it) }?.let { creative?.setSelectedTab(it) }
        var edited = false
        widgets<EditBox>(screen).zip(state.editBoxes).forEach { (box, text) ->
            if (box.value != text) {
                box.value = text
                edited = true
            }
        }
        if (edited) creative?.search()
        if (screen is SignEditScreen) applySign(screen, state.editBoxes)
        widgets<ListWidget>(screen).zip(state.scrollAreas).forEach { (list, amount) ->
            list.scrollAmount = amount.toFloat()
        }
        recordedLabels(widgets<Button>(screen), state.buttons, state.buttonIds).forEach { (button, text) -> button.message = text }
        sliders(screen).zip(state.sliders).forEach { (slider, value) -> slider.set(value) }
        if (creative != null && creative.scrollPosition != state.creativeScroll) {
            creative.scrollPosition = state.creativeScroll
            (creative.menu as CreativeInventoryScreen.CreativePlayerMenu).scrollItems(state.creativeScroll)
        }
        if (screen is VillagerScreen && screen.currentPage != state.tradePage) {
            screen.currentPage = state.tradePage
            (screen.menu as TraderMenu).setRecipeIndex(state.tradePage)
        }
        if (screen is AbstractContainerScreen) applyDrag(screen, state)
        if (screen is StatsScreen) widgets<ListWidget>(screen).getOrNull(state.selectedList)?.let { screen.selectedStatsList = it }
        if (screen is AchievementsScreen && state.mapView.size == 3) applyMapView(screen, state.mapView)
    }

    private fun applySign(screen: SignEditScreen, lines: List<String>) {
        val sign = screen.sign
        lines.forEachIndexed { row, text ->
            if (row < sign.lines.size && sign.lines[row].string != text) sign.lines[row] = LiteralText(text)
        }
    }

    private fun applyMapView(screen: AchievementsScreen, view: List<Double>) {
        val (x, y, scale) = view
        if (screen.scaledMouseDx != x || screen.scaledMouseDy != y) {
            screen.mouseX = screen.scaledMouseDx
            screen.mouseY = screen.scaledMouseDy
            screen.scaledMouseDx = x
            screen.scaledMouseDy = y
        }
        screen.scrollX = x
        screen.scrollY = y
        screen.scale = scale.toFloat()
    }

    private fun mapView(screen: Screen?): List<Double> {
        val achievements = screen as? AchievementsScreen ?: return emptyList()
        return listOf(achievements.scaledMouseDx, achievements.scaledMouseDy, achievements.scale.toDouble())
    }

    private fun selectedList(screen: Screen?): Int {
        val stats = screen as? StatsScreen ?: return -1
        return widgets<ListWidget>(stats).indexOf(stats.selectedStatsList)
    }

    private fun applyDrag(screen: AbstractContainerScreen, state: ScreenState) {
        val slots = screen.draggedInvSlots
        slots.clear()
        state.dragSlots.mapNotNullTo(slots, screen.menu.slots::getOrNull)
        screen.isDraggingItem = state.dragMode >= 0
        if (state.dragMode < 0) return
        screen.clickDragMode = state.dragMode
        screen.updateDraggedStackRemainder()
    }

    private fun dragMode(screen: Screen?): Int {
        val container = screen as? AbstractContainerScreen ?: return -1
        return if (container.isDraggingItem) container.clickDragMode else -1
    }

    private fun dragSlots(screen: Screen?): List<Int> {
        if (dragMode(screen) < 0) return emptyList()
        val container = screen as AbstractContainerScreen
        return container.draggedInvSlots.map(container.menu.slots::indexOf)
    }

    private inline fun <reified T> widgets(screen: Screen): List<T> = screen.`keyframe$getWidgets`().filterIsInstance<T>()

    private fun sliders(screen: Screen): List<KMutableProperty0<Float>> = widgets<Button>(screen).mapNotNull {
        when (it) {
            is OptionSliderWidget -> it::value
            is SoundsScreen.SoundSliderWidget -> it::sliderButtonPos
            else -> null
        }
    }

    val typing: Boolean
        get() = Minecraft.getInstance().screen?.let { widgets<EditBox>(it) }.orEmpty().any { it.isFocused }

    fun sampleState(): ByteArray {
        val mc = Minecraft.getInstance()
        val screen = mc.screen
        val creative = screen as? CreativeInventoryScreen
        return encodeScreenState(
            ScreenState(
                mc.options.debugEnabled,
                tabListShown(mc),
                mc.options.hideGui,
                screen?.javaClass?.name.orEmpty(),
                if (creative != null) CreativeInventoryScreen.selectedTab.toString() else "",
                creative?.scrollPosition ?: 0f,
                (screen as? SignEditScreen)?.sign?.lines?.map { it.string }
                    ?: screen?.let { widgets<EditBox>(it) }.orEmpty().map { redactCommand(it.value) },
                screen?.let { widgets<ListWidget>(it) }.orEmpty().map { it.scrollAmount.toDouble() },
                mc.profilerChart,
                ChattingCompat.peeking(),
                chatScroll,
                HudManager.allHudsHiddenByKey,
                hudKeys(),
                OneConfigPages.sample(screen),
                dragMode(screen),
                dragSlots(screen),
                (screen as? VillagerScreen)?.currentPage ?: 0,
                selectedList = selectedList(screen),
                mapView = mapView(screen),
                buttons = screen?.let { widgets<Button>(it) }.orEmpty().map { it.message },
                buttonIds = screen?.let { widgets<Button>(it) }.orEmpty().map { it.id },
                sliders = screen?.let(::sliders).orEmpty().map { it.get() },
            ),
        )
    }

    private fun tabListShown(mc: Minecraft): Boolean {
        val world = mc.level ?: return false
        val player = mc.player ?: return false
        return mc.options.keyPlayerList.isDown &&
            (!mc.isIntegratedServerRunning || player.networkHandler.onlinePlayers.size > 1 || world.scoreboard.getDisplayObjective(0) != null)
    }

    override fun adopted(screen: Screen) {
        try {
            val mc = Minecraft.getInstance()
            val window = Window(mc)
            init(screen, mc, window.width, window.height)
        } catch (e: RuntimeException) {
            previewed = null
            drop(e)
        }
    }

    private fun init(screen: Screen, mc: Minecraft, width: Int, height: Int) {
        screen.init(mc, width, height)
        (screen as? StatsListener)?.onStatsReady()
    }

    override var chatScroll: Int
        get() = Minecraft.getInstance().gui.chat.chatScrollbarPos
        set(value) {
            Minecraft.getInstance().gui.chat.chatScrollbarPos = value
        }

    fun previewsChat(): Boolean = previewed is ChatScreen

    @JvmStatic
    fun drawPreview(deltaTracker: DeltaTracker) {
        if (FreeCamera.current != null) return
        val screen = previewed ?: return
        val containerScale = if (screen is AbstractContainerScreen) BetterScreensCompat.containerScale() else null
        val mc = Minecraft.getInstance()
        var cursor: CursorSample? = null
        var guiWidth = 0
        PreviewFrame.fitGui {
            val window = Window(mc)
            cursor = sample(deltaTracker, window)
            guiWidth = window.width
        }
        PreviewFrame.fitGui(containerScale) {
            val window = Window(mc)
            val scale = window.width.toFloat() / guiWidth
            val pointer = cursor?.let { CursorSample(it.time, it.x * scale, it.y * scale, it.guiScale) }
            try {
                if (screen.width != window.width || screen.height != window.height) {
                    init(screen, mc, window.width, window.height)
                    applyState()
                }
                drawingPreview = screen
                BlockEntityRenderDispatcher.INSTANCE.let { if (it.textRenderer == null) it.textRenderer = mc.font }
                try {
                    pointer?.let { aim(screen, it) }
                    if (!drawDetached(screen, pointer)) screen.render(pointer?.mouseX ?: -1, pointer?.mouseY ?: -1, deltaTracker.getGameTimeDeltaTicks())
                } finally {
                    drawingPreview = null
                    Lighting.turnOff()
                }
            } catch (e: RuntimeException) {
                drop(e)
            }
        }
        cursor?.let { PreviewFrame.fitGui { drawCursor(it) } }
    }

    @JvmStatic
    var drewPreviewToasts = false

    @JvmStatic
    fun drawPreviewToasts() {
        if (!Keyframe.previewing) return
        drewPreviewToasts = true
        if (Export.renderHud()) PreviewFrame.fitGui { Minecraft.getInstance().toast.render() }
    }

    private fun drawDetached(screen: Screen, cursor: CursorSample?): Boolean {
        if (screen !is ComposeScreen || !GLX.useFbo()) return false
        val mc = Minecraft.getInstance()
        val window = Window(mc)
        GL11.glGetInteger(GL11.GL_VIEWPORT, viewport)
        val x = viewport.get(0)
        val y = viewport.get(1)
        val width = viewport.get(2)
        val height = viewport.get(3)
        if (width <= 0 || height <= 0) return false
        val target = detachedTarget ?: RenderTarget(width, height, false).also {
            it.setClearColor(0f, 0f, 0f, 0f)
            detachedTarget = it
        }
        if (target.viewWidth != width || target.viewHeight != height) target.resize(width, height)
        target.clear()
        val pointerX = cursor?.let { it.x * width / window.width } ?: Float.NaN
        val pointerY = cursor?.let { it.y * height / window.height } ?: Float.NaN
        screen.drawDetached(target.frameBufferId, width, height, width.toFloat() / mc.width, pointerX, pointerY)
        mc.mainRenderTarget.bindWrite(false)
        GlStateManager.viewport(x, y, width, height)
        blit(target.colorTextureId, window.width.toDouble(), window.height.toDouble())
        return true
    }

    private fun blit(texture: Int, width: Double, height: Double) {
        GlStateManager.enableTexture()
        GlStateManager.enableBlend()
        GlStateManager.blendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA)
        GlStateManager.disableAlphaTest()
        GlStateManager.color4f(1f, 1f, 1f, 1f)
        GlStateManager.bindTexture(texture)
        val tesselator = Tesselator.getInstance()
        val buffer = tesselator.buffer
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_TEX)
        buffer.vertex(0.0, 0.0, 0.0).texture(0.0, 1.0).nextVertex()
        buffer.vertex(0.0, height, 0.0).texture(0.0, 0.0).nextVertex()
        buffer.vertex(width, height, 0.0).texture(1.0, 0.0).nextVertex()
        buffer.vertex(width, 0.0, 0.0).texture(1.0, 1.0).nextVertex()
        tesselator.end()
        GlStateManager.enableAlphaTest()
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO)
        GlStateManager.disableBlend()
    }

    override fun pauseScreen() = PauseScreen()

    override fun create(name: String, player: LocalPlayer?, current: Screen?): Screen? = when (name) {
        SurvivalInventoryScreen::class.java.name -> player?.let { SurvivalInventoryScreen(it) }
        CreativeInventoryScreen::class.java.name -> player?.let { CreativeInventoryScreen(it) }
        PauseScreen::class.java.name -> PauseScreen()
        ChatScreen::class.java.name -> ChatScreen()
        CommandBlockScreen::class.java.name -> CommandBlockScreen(ReplayedCommandBlock())
        SignEditScreen::class.java.name -> SignEditScreen(SignBlockEntity().apply { setWorld(Minecraft.getInstance().level) })
        "" -> null
        else -> reflect(name, player, current)
    }

    private class ReplayedCommandBlock : CommandExecutor() {
        override fun markDirty() {}
        override fun getType() = 0
        override fun writeInfo(buf: ByteBuf) {}
        override fun getCommandSourceBlockPos(): BlockPos? = null
        override fun getCommandSourcePos(): Vec3? = null
        override fun getCommandSourceWorld(): Level? = Minecraft.getInstance().level
        override fun asEntity(): Entity? = null
    }

    fun sampleCursor(deltaTracker: DeltaTracker): ByteArray {
        val mc = Minecraft.getInstance()
        val window = Window(mc)
        val x = Mouse.getX().toDouble() * window.scaledWidth / mc.width
        val y = window.scaledHeight - Mouse.getY().toDouble() * window.scaledHeight / mc.height - 1
        return encodeCursor(
            deltaTracker.getGameTimeDeltaPartialTick(true),
            (x - window.width / 2).toFloat(),
            (y - window.height / 2).toFloat(),
            window.scale,
            (0 until REPLAYED_BUTTONS).sumOf { if (Mouse.isButtonDown(it)) 1 shl it else 0 },
        )
    }

    @JvmStatic
    fun cursor(deltaTracker: DeltaTracker): CursorSample? =
        if (Keyframe.previewing) null else sample(deltaTracker, Window(Minecraft.getInstance()))

    @JvmStatic
    fun showsReplayedScreen(): Boolean = Keyframe.previewing || FreeCamera.current == null

    private fun sample(deltaTracker: DeltaTracker, window: Window): CursorSample? = sample(deltaTracker, window.width, window.height)

    @JvmStatic
    fun aim(screen: Screen, cursor: CursorSample) {
        if (screen !is ComposeScreen) return
        val mc = Minecraft.getInstance()
        val window = Window(mc)
        val ratio = McWindow.pixelRatio()
        screen.testPointer = Offset(cursor.x * mc.width / window.width / ratio, cursor.y * mc.height / window.height / ratio)
        click(screen, cursor)
    }

    override fun sendClick(screen: Screen, cursor: CursorSample, button: Int, pressed: Boolean) {
        if (pressed) screen.mouseClicked(cursor.mouseX, cursor.mouseY, button) else screen.mouseReleased(cursor.mouseX, cursor.mouseY, button)
    }

    @JvmStatic
    fun drawCursorOver(screen: Screen, cursor: CursorSample) {
        if (screen is ComposeScreen) cursorOverCompose = cursor else drawCursor(cursor)
    }

    @JvmStatic
    fun drawCursorOverCompose() {
        val cursor = cursorOverCompose ?: return
        cursorOverCompose = null
        val mc = Minecraft.getInstance()
        mc.mainRenderTarget.bindWrite(true)
        mc.gameRenderer.setupGuiState()
        GlStateManager.enableTexture()
        GlStateManager.disableDepthTest()
        drawCursor(cursor)
        GlStateManager.enableDepthTest()
        mc.mainRenderTarget.unbindWrite()
    }

    @JvmStatic
    fun drawCursor(cursor: CursorSample) {
        if (!showsReplayedScreen()) return
        val image = SystemCursor.get() ?: return
        val scale = image.scale / cursor.guiScale
        GlStateManager.pushMatrix()
        GlStateManager.translatef(cursor.x, cursor.y, 0f)
        GlStateManager.scalef(scale, scale, 1f)
        GlStateManager.enableBlend()
        GlStateManager.color4f(1f, 1f, 1f, 1f)
        Minecraft.getInstance().textureManager.bind(image.texture)
        GuiElement.drawTexture(-image.hotX, -image.hotY, 0f, 0f, image.width, image.height, image.width.toFloat(), image.height.toFloat())
        GlStateManager.popMatrix()
    }
}
*///?}
