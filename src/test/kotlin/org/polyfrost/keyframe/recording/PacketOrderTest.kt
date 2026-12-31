package org.polyfrost.keyframe.recording

//? if >=1.21.11 {
import net.minecraft.network.PacketProcessor
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals

class PacketOrderTest {
    @Test
    fun `a task runs between the packets queued before and after it`() {
        val processor = PacketProcessor(Thread.currentThread())
        val order = mutableListOf<String>()
        thread {
            for (name in listOf("before", "snapshot", "trigger")) processor.runInOrder { order += name }
        }.join()
        assertEquals(emptyList(), order)
        processor.processQueuedPackets()
        assertEquals(listOf("before", "snapshot", "trigger"), order)
    }
}
//?}
