package org.polyfrost.keyframe.editor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PathOverlayTest {
    private fun key(tick: Int, x: Double, ease: KeyEase = KeyEase.AUTO) = CameraKey(tick, CameraPose(x, 64.0, 0.0, 0f, 0f), ease = ease)

    @Test
    fun linearPathHasEvenSpeed() {
        val run = pathRuns(listOf(key(0, 0.0), key(10, 10.0)), CameraEase.LINEAR).single()
        run.zipWithNext().forEach { (a, b) -> assertEquals(1.0, speed(a, b), 1e-9) }
    }

    @Test
    fun easeInSpeedsUp() {
        val run = pathRuns(listOf(key(0, 0.0, KeyEase.IN), key(10, 10.0)), CameraEase.LINEAR).single()
        val speeds = run.zipWithNext().map { (a, b) -> speed(a, b) }
        assertTrue(speeds.zipWithNext().all { (a, b) -> b > a })
    }

    @Test
    fun cutsSplitThePath() {
        val runs = pathRuns(listOf(key(0, 0.0), key(10, 10.0, KeyEase.HOLD), key(20, 50.0), key(30, 60.0)), CameraEase.LINEAR)
        assertEquals(2, runs.size)
    }

    @Test
    fun glidesIntoPlayerKey() {
        val player = key(10, 100.0).copy(player = true)
        val run = pathRuns(listOf(key(0, 0.0, KeyEase.IN_OUT), player), CameraEase.LINEAR).single()
        assertTrue(run.last().x > 90.0)
    }

    @Test
    fun projectsAheadToCenterAndHidesBehind() {
        val view = PathView(CameraPose(0.0, 0.0, 0.0, 0f, 0f), 200f, 100f)
        val ahead = view.point(0.0, 0.0, 5.0)!!
        assertEquals(100f, ahead.x, 1e-3f)
        assertEquals(50f, ahead.y, 1e-3f)
        assertTrue(view.point(-1.0, 1.0, 5.0)!!.let { it.x > 100f && it.y < 50f })
        assertNull(view.point(0.0, 0.0, -5.0))
    }
}
