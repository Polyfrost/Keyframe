package org.polyfrost.keyframe.playback

import java.util.concurrent.TimeUnit
import kotlin.math.abs

/** Finding out which sections are visible runs in the background, so a single finished frame can come before more builds. */
internal const val STEADY_FRAMES = 10
private const val SHORT_JUMP_TICKS = 20
private val TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(30)

internal class TerrainWait {
	private var started = 0L
	private var steadyFrames = 0
	var active = false
		private set

	fun jump(from: Int, to: Int) {
		if (abs(to - from) > SHORT_JUMP_TICKS) begin()
	}

	fun begin() {
		active = true
		started = 0L
		steadyFrames = 0
	}

	fun end() {
		active = false
	}

	fun frame(finished: Boolean, now: Long) {
		if (!active) return
		if (started == 0L) started = now
		steadyFrames = if (finished) steadyFrames + 1 else 0
		if (steadyFrames >= STEADY_FRAMES || now - started >= TIMEOUT_NANOS) end()
	}
}
