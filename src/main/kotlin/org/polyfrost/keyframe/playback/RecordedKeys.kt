package org.polyfrost.keyframe.playback

import org.polyfrost.keyframe.compat.MODIFIER_KEYS

object RecordedKeys {
	internal const val UNKNOWN = -1

	const val SHIFT = 3
	const val CONTROL = 12
	const val ALT = 48
	const val SUPER = 192

	internal var held = UNKNOWN
	private var reading = false

	fun read(action: Runnable) {
		val outer = reading
		reading = true
		try {
			action.run()
		} finally {
			reading = outer
		}
	}

	fun isDown(key: Int, down: Boolean): Boolean {
		if (!reading) return down
		val index = MODIFIER_KEYS.indexOf(key)
		return if (index < 0) down else anyDown(1 shl index, down)
	}

	fun anyDown(mask: Int, down: Boolean): Boolean = if (reading && held != UNKNOWN) held and mask != 0 else down
}
