package org.polyfrost.keyframe.mixin;

import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
//? if >1.8.9 {
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.network.chat.Component;
//?} else {
/*import net.minecraft.network.protocol.Packet;
import org.polyfrost.keyframe.playback.PacketTap;
import org.spongepowered.asm.mixin.Shadow;
*///?}
import org.polyfrost.keyframe.playback.Keyframe;
import org.polyfrost.keyframe.recording.Recorder;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
abstract class Mixin_Connection_Core {
	//? if 1.8.9 {
	/*@Shadow
	public abstract boolean isLocal();

	@Inject(
		method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/Packet;handle(Lnet/minecraft/network/handler/PacketHandler;)V")
	)
	private void keyframe$tapHandled(ChannelHandlerContext ctx, Packet packet, CallbackInfo ci) {
		PacketTap.handled(packet, isLocal());
	}

	*///?}
	@Inject(
		//? if >=26.4 {
		method = "handleDisconnection(Z)V",
		//?} else
		//method = "handleDisconnection",
		//? if >1.8.9 {
		at = @At(value = "FIELD", target = "Lnet/minecraft/network/Connection;disconnectionHandled:Z", opcode = Opcodes.PUTFIELD)
		//?} else
		//at = @At(value = "FIELD", target = "Lnet/minecraft/network/Connection;disconnected:Z", opcode = Opcodes.PUTFIELD)
	)
	private void keyframe$closeRecording(CallbackInfo ci) {
		Recorder.INSTANCE.close((Connection) (Object) this);
	}

	//? if >1.8.9 {
	@WrapWithCondition(
		method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;disconnect(Lnet/minecraft/network/chat/Component;)V")
	)
	private boolean keyframe$keepOpenDuringReplay(Connection connection, Component reason) {
		return !Keyframe.INSTANCE.getActive();
	}

	//?}
	@Inject(method = "exceptionCaught", at = @At("HEAD"), cancellable = true, order = 1100)
	private void keyframe$logDuringKeyframe(ChannelHandlerContext ctx, Throwable cause, CallbackInfo ci) {
		if (Keyframe.INSTANCE.getActive()) {
			Keyframe.INSTANCE.onChannelException(cause);
			ci.cancel();
		}
	}
}
