package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
abstract class Mixin_ClientCommonPacketListenerImpl_Core {
	@Inject(method = "onPacketError", at = @At("HEAD"), cancellable = true, order = 1100)
	private void keyframe$logPacketErrorDuringReplay(Packet<?> packet, Exception exception, CallbackInfo ci) {
		if (Keyframe.INSTANCE.getActive()) {
			Keyframe.INSTANCE.onChannelException(exception);
			ci.cancel();
		}
	}
}
//?}
