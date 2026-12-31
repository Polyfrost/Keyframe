package org.polyfrost.keyframe.recording

import kotlin.test.Test
import kotlin.test.assertContentEquals

class RecordingHudTest {
    @Test
    fun pixelDotFollowsCornerRadius() {
        assertContentEquals(intArrayOf(2, 1, 0, 0, 0, 1, 2), pixelInsets(7f, 3.5f))
        assertContentEquals(intArrayOf(1, 0, 0, 0, 0, 1), pixelInsets(6f, 2f))
        assertContentEquals(intArrayOf(0, 0, 0, 0), pixelInsets(4f, 0f))
    }
}
