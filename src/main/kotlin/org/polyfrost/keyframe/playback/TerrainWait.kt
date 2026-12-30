package org.polyfrost.keyframe.playback

import java.util.concurrent.TimeUnit
import kotlin.math.abs

private const val READY_FRAMES = 5
private const val SETTLE_FRAMES = 10
private const val SHORT_JUMP_TICKS = 20
private val READY_NANOS = TimeUnit.MILLISECONDS.toNanos(250)
private val SETTLE_NANOS = TimeUnit.MILLISECONDS.toNanos(500)
private val TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(30)

internal class TerrainWait {
	private var started = 0L
	private var readyFrames = 0
	private var readySince = 0L
	var active = false
		private set

	var settling = false
		private set

	fun jump(from: Int, to: Int) {
		if (abs(to - from) > SHORT_JUMP_TICKS) begin()
	}

	fun begin() {
		active = true
		started = 0L
		readyFrames = 0
		settling = false
	}

	fun end() {
		active = false
	}

	fun frame(ready: Boolean, now: Long) {
		if (!active) return
		if (started == 0L) started = now
		val counts = ready || settling
		if (counts && readyFrames == 0) readySince = now
		readyFrames = if (counts) readyFrames + 1 else 0
		if (now - started >= TIMEOUT_NANOS) return end()
		if (settling) {
			if (readyFrames >= SETTLE_FRAMES && now - readySince >= SETTLE_NANOS) end()
			return
		}
		if (readyFrames < READY_FRAMES || now - readySince < READY_NANOS) return
		settling = true
		readyFrames = 0
	}
}
