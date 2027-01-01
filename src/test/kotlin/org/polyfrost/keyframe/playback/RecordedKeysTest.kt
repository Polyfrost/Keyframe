package org.polyfrost.keyframe.playback

import org.polyfrost.keyframe.compat.MODIFIER_KEYS
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RecordedKeysTest {
	@AfterTest
	fun reset() {
		RecordedKeys.held = RecordedKeys.UNKNOWN
	}

	@Test
	fun recordedKeysReplaceLiveKeysOnlyWhileReading() {
		RecordedKeys.held = 1
		assertFalse(RecordedKeys.anyDown(RecordedKeys.SHIFT, false))
		RecordedKeys.read {
			assertTrue(RecordedKeys.anyDown(RecordedKeys.SHIFT, false))
			assertFalse(RecordedKeys.anyDown(RecordedKeys.CONTROL, true))
		}
		assertTrue(RecordedKeys.anyDown(RecordedKeys.CONTROL, true))
	}

	@Test
	fun leftAndRightKeysAreSeparate() {
		RecordedKeys.held = 1
		RecordedKeys.read {
			assertTrue(RecordedKeys.isDown(MODIFIER_KEYS[0], false))
			assertFalse(RecordedKeys.isDown(MODIFIER_KEYS[1], true))
			assertTrue(RecordedKeys.isDown(-1, true))
		}
	}

	@Test
	fun oldRecordingsKeepLiveKeys() {
		RecordedKeys.read {
			assertTrue(RecordedKeys.anyDown(RecordedKeys.ALT, true))
			assertFalse(RecordedKeys.anyDown(RecordedKeys.ALT, false))
		}
	}
}
