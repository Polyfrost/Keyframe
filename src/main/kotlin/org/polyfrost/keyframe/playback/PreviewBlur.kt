package org.polyfrost.keyframe.playback

//? if >=1.21.11 {
interface PreviewBlur {
	fun `keyframe$blurBeforeThisStratum`(): Unit = throw AssertionError()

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
