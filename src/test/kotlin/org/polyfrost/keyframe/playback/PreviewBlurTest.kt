package org.polyfrost.keyframe.playback

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class PreviewBlurTest {
	@Test
	fun hidesTheFirstItemsOnlyWhileRunning() {
		val strata = mutableListOf("world", "hud", "screen", "editor")
		var seen = emptyList<String>()
		withoutFirst(strata, 2) { seen = strata.toList() }
		assertEquals(listOf("screen", "editor"), seen)
		assertEquals(listOf("world", "hud", "screen", "editor"), strata)
	}

	@Test
	fun restoresTheItemsWhenRunningFails() {
		val strata = mutableListOf("hud", "screen")
		assertThrows(IllegalStateException::class.java) { withoutFirst(strata, 1) { error("failed") } }
		assertEquals(listOf("hud", "screen"), strata)
	}
}
