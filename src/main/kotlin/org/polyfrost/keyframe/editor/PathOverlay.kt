package org.polyfrost.keyframe.editor

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.polyfrost.keyframe.playback.FreeCamera
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.math.tan

private const val NEAR = 0.05
private const val LOOK_LENGTH = 1.0
private const val MAX_STEPS = 200

internal data class PathPoint(val x: Double, val y: Double, val z: Double, val time: Double)

internal fun pathRuns(keys: List<CameraKey>, ease: CameraEase): List<List<PathPoint>> {
    val runs = mutableListOf<List<PathPoint>>()
    var run = mutableListOf<PathPoint>()
    fun flush() {
        if (run.size > 1) runs += run
        run = mutableListOf()
    }
    val players = keys.filter { it.player }
    for ((a, b) in keys.zipWithNext()) {
        if (a.ease == KeyEase.HOLD) {
            flush()
            continue
        }
        val steps = ((b.tick - a.tick) * 2).coerceIn(4, MAX_STEPS)
        for (i in (if (run.isEmpty()) 0 else 1)..steps) {
            val time = a.tick + (b.tick - a.tick) * i / steps.toDouble()
            val pose = cameraPose(keys, ease, time, players.minByOrNull { abs(it.tick - time) }?.pose)
            if (pose == null) flush() else run += PathPoint(pose.x, pose.y, pose.z, time)
        }
    }
    flush()
    return runs
}

internal fun speed(a: PathPoint, b: PathPoint): Double {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val dz = b.z - a.z
    return sqrt(dx * dx + dy * dy + dz * dz) / (b.time - a.time)
}

internal class PathView(eye: CameraPose, private val width: Float, private val height: Float) {
    private val ex = eye.x
    private val ey = eye.y
    private val ez = eye.z
    private val f: FloatArray
    private val u: FloatArray
    private val r: FloatArray
    private val scale = height / 2 / tan(Math.toRadians(eye.fov / 2.0))

    init {
        val o = eye.listenerOrientation()
        f = floatArrayOf(o[0], o[1], o[2])
        u = floatArrayOf(o[3], o[4], o[5])
        r = floatArrayOf(f[1] * u[2] - f[2] * u[1], f[2] * u[0] - f[0] * u[2], f[0] * u[1] - f[1] * u[0])
    }

    private fun camera(x: Double, y: Double, z: Double): DoubleArray {
        val dx = x - ex
        val dy = y - ey
        val dz = z - ez
        fun dot(v: FloatArray) = dx * v[0] + dy * v[1] + dz * v[2]
        return doubleArrayOf(dot(r), dot(u), dot(f))
    }

    private fun screen(c: DoubleArray) = Offset((width / 2 + c[0] / c[2] * scale).toFloat(), (height / 2 - c[1] / c[2] * scale).toFloat())

    fun point(x: Double, y: Double, z: Double): Offset? = camera(x, y, z).takeIf { it[2] > NEAR }?.let(::screen)

    fun line(ax: Double, ay: Double, az: Double, bx: Double, by: Double, bz: Double): Pair<Offset, Offset>? {
        var a = camera(ax, ay, az)
        var b = camera(bx, by, bz)
        if (a[2] <= NEAR && b[2] <= NEAR) return null
        fun clip(behind: DoubleArray, front: DoubleArray): DoubleArray {
            val t = (NEAR - behind[2]) / (front[2] - behind[2])
            return DoubleArray(3) { behind[it] + (front[it] - behind[it]) * t }
        }
        if (a[2] <= NEAR) a = clip(a, b)
        if (b[2] <= NEAR) b = clip(b, a)
        return screen(a) to screen(b)
    }
}

internal fun speedColor(fraction: Double): Color = Color.hsv(((1 - fraction.coerceIn(0.0, 1.0)) * 240).toFloat(), 0.85f, 1f)

private var cachedFor: Pair<List<CameraKey>, CameraEase>? = null
private var cachedRuns: List<List<PathPoint>> = emptyList()

private fun runsFor(keys: List<CameraKey>, ease: CameraEase): List<List<PathPoint>> {
    val key = keys to ease
    if (cachedFor != key) {
        cachedFor = key
        cachedRuns = pathRuns(keys, ease)
    }
    return cachedRuns
}

@Composable
internal fun PathOverlay(modifier: Modifier = Modifier) {
    val frame by produceState(0L) { while (true) withFrameNanos { value = it } }
    Canvas(modifier.clipToBounds()) {
        frame
        val eye = FreeCamera.seen ?: return@Canvas
        if (FreeCamera.current != null && FreeCamera.fly == null) return@Canvas
        val keys = FreeCamera.keys
        val ease = FreeCamera.ease
        val runs = runsFor(keys, ease)
        val view = PathView(eye, size.width, size.height)
        val fastest = runs.maxOfOrNull { run -> run.zipWithNext().maxOf { (a, b) -> speed(a, b) } } ?: 0.0
        val width = 2.dp.toPx()
        for (run in runs) for ((a, b) in run.zipWithNext()) {
            val (from, to) = view.line(a.x, a.y, a.z, b.x, b.y, b.z) ?: continue
            drawLine(speedColor(if (fastest > 0) speed(a, b) / fastest else 0.0), from, to, width, StrokeCap.Round)
        }
        val mark = 5.dp.toPx()
        for (key in keys) {
            if (key.player) continue
            val pose = key.pose
            val o = pose.listenerOrientation()
            view.line(pose.x, pose.y, pose.z, pose.x + o[0] * LOOK_LENGTH, pose.y + o[1] * LOOK_LENGTH, pose.z + o[2] * LOOK_LENGTH)
                ?.let { (from, to) -> drawLine(Color.White, from, to, width, StrokeCap.Round) }
            val at = view.point(pose.x, pose.y, pose.z) ?: continue
            val diamond = Path().apply {
                moveTo(at.x, at.y - mark)
                lineTo(at.x + mark, at.y)
                lineTo(at.x, at.y + mark)
                lineTo(at.x - mark, at.y)
                close()
            }
            drawPath(diamond, Color.White)
            drawPath(diamond, Color.Black, style = Stroke(1.dp.toPx()))
        }
        if (FreeCamera.fly == null) return@Canvas
        val now = cameraPose(keys, ease, FreeCamera.time) ?: return@Canvas
        val at = view.point(now.x, now.y, now.z) ?: return@Canvas
        drawCircle(Color.White, mark * 0.8f, at)
        drawCircle(Color.Black, mark * 0.8f, at, style = Stroke(1.dp.toPx()))
    }
}
