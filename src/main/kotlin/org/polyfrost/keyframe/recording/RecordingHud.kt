package org.polyfrost.keyframe.recording

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import org.polyfrost.compose.composables.NodeCanvas
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.NodeMcText
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.NodeRow
import org.polyfrost.compose.composables.NodeText
import org.polyfrost.compose.composables.align
import org.polyfrost.compose.composables.padding
import org.polyfrost.compose.composables.size
import org.polyfrost.compose.layout.PolyAlign
import org.polyfrost.compose.layout.PolyInsets
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.compose.render.PolyShadow
import org.polyfrost.keyframe.KeyframeMod
import org.polyfrost.oneconfig.api.config.v1.annotations.Color
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.config.v1.annotations.Text
import org.polyfrost.oneconfig.api.config.v1.migrate.ConfigMigrations
import org.polyfrost.oneconfig.api.hud.v1.Font
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import java.util.function.BooleanSupplier
import kotlin.math.ceil
import kotlin.math.sqrt

private const val UNMEASURED = -1f
private const val POPPINS_SIZE = 8f
private const val BLINK_NANOS = 500_000_000L

internal fun pixelInsets(size: Float, radius: Float): IntArray {
    val cells = size.toInt()
    return IntArray(cells) { row ->
        val y = row + 0.5f
        val dy = when {
            y < radius -> radius - y
            y > cells - radius -> y - (cells - radius)
            else -> 0f
        }
        ceil(radius - 0.5f - sqrt(maxOf(0f, radius * radius - dy * dy))).toInt().coerceIn(0, cells / 2)
    }
}

class RecordingHud : Hud("keyframe_recording.json", "Recording", Category.INFO) {
    @Text(title = "Text")
    var text = "Recording"

    @Switch(title = "Show dot")
    var showCircle = true

    @Slider(title = "Dot size", min = 2f, max = 24f, step = 1f)
    var circleSize = 7f

    @Slider(title = "Corner radius", min = 0f, max = 12f, step = 0.5f)
    var circleRadius = 3.5f

    @Color(title = "Dot color")
    var circleColor = PolyColor(0xFFFF5555.toInt())

    @Switch(title = "Blink")
    var blink = false

    @Slider(title = "Glow", min = 0f, max = 12f, step = 0.5f)
    var glow = 0f

    @Switch(title = "Pixelated")
    var pixelated = false

    @Slider(title = "Gap", min = 0f, max = 12f, step = 0.5f)
    var gap = 3f

    private data class Look(val text: String, val size: Float, val radius: Float, val color: PolyColor, val gap: Float, val glow: Float, val pixelated: Boolean)

    @Transient
    private var look = mutableStateOf<Look?>(null)

    @Transient
    private var lit = mutableStateOf(true)

    init {
        padLeft = 4f
        padRight = 4f
        padTop = 4f
        padBottom = 4f
        staticWidth = false
        staticW = UNMEASURED
        staticH = UNMEASURED
    }

    override fun canMergeBackground(): Boolean = true

    override fun showByDefault(): Boolean = true

    override fun shouldShow(): Boolean = recording.asBoolean

    override val alwaysRedraw: Boolean
        get() = super.alwaysRedraw || (showCircle && circleColor.chroma)

    override fun updateFrequency(): Long = if (blink) BLINK_NANOS else -1L

    override fun update(): Boolean {
        val next = Look(
            when (caseType) {
                1 -> text.uppercase()
                2 -> text.lowercase()
                else -> text
            },
            if (showCircle) circleSize else 0f,
            minOf(circleRadius, circleSize / 2f),
            circleColor.withChroma(circleColor.chroma, circleColor.chromaSpeed),
            gap,
            glow,
            pixelated,
        )
        val current = look.value
        val on = !blink || (System.nanoTime() / BLINK_NANOS) % 2 == 0L
        if (current == next && lit.value == on) return true
        look.value = next
        lit.value = on
        contentChanged()
        return true
    }

    @Composable
    override fun Content() {
        val current = look.value ?: return
        val static = staticWidth && staticW > 0f && staticH > 0f
        val insets = PolyInsets(padLeft, padTop, padRight, padBottom)
        val outer = if (static) hudBackground().size(staticW, staticH).padding(insets) else hudBackground().padding(insets)

        NodeBox(modifier = outer) {
            NodeRow(
                gap = if (current.size > 0f && current.text.isNotEmpty()) current.gap else 0f,
                modifier = if (static) PolyModifier.align(alignment) else PolyModifier,
            ) {
                if (current.size > 0f) Dot(current)
                if (current.text.isNotEmpty()) Label(current.text)
            }
        }
    }

    @Composable
    private fun Dot(current: Look) {
        val size = current.size
        val radius = current.radius
        val color = if (lit.value) current.color else current.color.withAlpha(0)
        NodeCanvas(PolyModifier.size(size, size).align(PolyAlign.Center), live = color.chroma) { x, y, _, _ ->
            if (current.glow > 0f) shadow(x, y, size, size, radius, PolyShadow(color, current.glow, 0f, 0f, 0f))
            if (!current.pixelated) return@NodeCanvas rect(x, y, size, size, color, radius)
            val insets = pixelInsets(size, radius)
            for (row in insets.indices) {
                val inset = insets[row]
                rect(x + inset, y + row, size - inset * 2f, 1f, color)
            }
        }
    }

    @Composable
    private fun Label(text: String) {
        val color = PolyColor(textColor, textChroma, textChromaSpeed)
        val modifier = PolyModifier.align(PolyAlign.Center)
        if (font == Font.Minecraft) {
            val styled = buildString {
                if (textBold) append("§l")
                if (textItalic) append("§o")
                if (textUnderline) append("§n")
                append(text)
            }
            NodeMcText(
                styled,
                color = color,
                outlineColor = if (showShadow && fullShadow) PolyColor(shadowColor, shadowChroma, shadowChromaSpeed) else null,
                shadow = showShadow && !fullShadow,
                scale = textScale,
                modifier = modifier,
            )
        } else {
            NodeText(
                text,
                color = color,
                fontSize = POPPINS_SIZE * textScale,
                shadow = showShadow,
                shadowColor = PolyColor(shadowColor, shadowChroma, shadowChromaSpeed),
                shadowOffset = shadowOffsetX,
                font = getPoppinsFontName(),
                modifier = modifier,
            )
        }
    }

    override fun minimumSize(): Pair<Float, Float> = (padLeft + padRight + 2f) to (padTop + padBottom + 2f)

    override fun setup() {
        super.setup()
        if (isReal) {
            for (option in listOf("text", "showCircle", "circleSize", "circleRadius", "circleColor", "blink", "glow", "pixelated", "gap")) updateWhenChanged(option)
        }
        update()
        reseedStaticSizeIfNeeded()
        captureStaticSizeDefaults()
    }

    override fun clone(): Hud = (super.clone() as RecordingHud).also {
        it.look = mutableStateOf(null)
        it.lit = mutableStateOf(true)
    }

    companion object {
        @Volatile
        private var recording = BooleanSupplier { false }

        @JvmStatic
        fun register(configId: String, recording: BooleanSupplier) {
            this.recording = recording
            ConfigMigrations.register(KeyframeMod.MOD_ID, 1) {
                for (path in listFiles("huds", "*.json")) {
                    val json = readJson(path) ?: continue
                    if (json["hudClass"] != "org.polyfrost.keyframe.standalone.recording.RecordingHud") continue
                    json["hudClass"] = RecordingHud::class.java.name
                    writeJson(path, json)
                }
            }
            ConfigMigrations.register(KeyframeMod.MOD_ID, 2) {
                for (path in listFiles("huds", "*.json")) {
                    val json = readJson(path) ?: continue
                    if (json["hudClass"] != RecordingHud::class.java.name || "circleSize" in json) continue
                    val radius = json["circleRadius"] as? Number ?: continue
                    json["circleSize"] = radius.toFloat() * 2f
                    writeJson(path, json)
                }
            }
            HudManager.register(RecordingHud(), configId, "/assets/keyframe/icon.svg")
        }
    }
}
