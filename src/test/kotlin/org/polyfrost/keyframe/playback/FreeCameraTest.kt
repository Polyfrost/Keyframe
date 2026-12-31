package org.polyfrost.keyframe.playback

import kotlin.test.Test
import kotlin.test.assertEquals

class FreeCameraTest {
    @Test
    fun `look speed follows the vanilla sensitivity curve`() {
        assertEquals(0.0096f, lookDegreesPerPixel(0f), 1e-5f)
        assertEquals(0.15f, lookDegreesPerPixel(0.5f), 1e-5f)
        assertEquals(0.6144f, lookDegreesPerPixel(1f), 1e-5f)
    }
}
