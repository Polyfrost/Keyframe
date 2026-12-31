package org.polyfrost.keyframe.compat

object ChattingCompat {
    interface Peek {
        fun `keyframe$peeking`(): Boolean

        fun `keyframe$setPeeking`(peeking: Boolean)
    }

    @JvmField
    var chatting: Peek? = null

    fun peeking(): Boolean = chatting?.`keyframe$peeking`() == true

    fun setPeeking(peeking: Boolean) {
        chatting?.`keyframe$setPeeking`(peeking)
    }
}
