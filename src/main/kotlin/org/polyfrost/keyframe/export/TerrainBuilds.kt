package org.polyfrost.keyframe.export

/** Sodium hands out a few section builds per frame, so its build queue can be empty while sections are still missing. */
object TerrainBuilds {
	internal var scheduled = 0
		private set
	private var seen = 0

	@JvmStatic
	fun schedule() {
		scheduled++
	}

	internal fun noneSinceLastFrame(): Boolean = (scheduled == seen).also { seen = scheduled }
}
