package org.polyfrost.keyframe.recording

//? if >=1.21.11 {
import net.minecraft.network.ConnectionProtocol
import net.minecraft.network.DisconnectionDetails
import net.minecraft.network.PacketListener
import net.minecraft.network.PacketProcessor
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.PacketFlow
import net.minecraft.network.protocol.PacketType
import net.minecraft.resources.Identifier

/** Runs [task] on the processor's thread after every packet queued so far and before any packet queued later. */
internal fun PacketProcessor.runInOrder(task: Runnable) = scheduleIfPossible(TaskListener, TaskPacket(task))

private val TASK_TYPE = PacketType<TaskPacket>(PacketFlow.CLIENTBOUND, Identifier.fromNamespaceAndPath("keyframe", "task"))

private class TaskPacket(private val task: Runnable) : Packet<PacketListener> {
    override fun type() = TASK_TYPE

    override fun handle(listener: PacketListener) = task.run()
}

// The connection's own listener drops queued packets after a disconnect, which would leave the reserved slot open.
private object TaskListener : PacketListener /*? if >=26.4 {*/, PacketProcessor.Handler /*?}*/ {
    override fun flow() = PacketFlow.CLIENTBOUND

    override fun protocol() = ConnectionProtocol.PLAY

    override fun onDisconnect(details: DisconnectionDetails) {}

    override fun isAcceptingMessages() = true

    //? if >=26.4
    override fun onPacketError(packet: Packet<*>, error: Exception) = throw error
}
//?}
