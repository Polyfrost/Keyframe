package org.polyfrost.keyframe.playback

//? if >=1.21.11 {
/** The blur a replayed screen asks for, kept apart from the one blur per frame that the game allows and the editor uses. */
interface PreviewBlur {
	fun `keyframe$blurBeforeThisStratum`(): Unit = throw AssertionError()

	/** Runs [collect] for the strata below the blur, then [split], then [collect] for the rest. Without a blur it only runs [collect]. */
	fun `keyframe$collect`(collect: Runnable, split: Runnable): Unit = throw AssertionError()
}
//?}

fun <T> withoutFirst(items: MutableList<T>, count: Int, run: Runnable) {
	val first = items.subList(0, count)
	val hidden = first.toList()
	first.clear()
	try {
		run.run()
	} finally {
		items.addAll(0, hidden)
	}
}
