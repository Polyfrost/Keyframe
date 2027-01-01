package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import net.minecraft.client.multiplayer.chat.ChatListener;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatListener.class)
abstract class Mixin_ChatListener_Replay {
	@Inject(method = {"logPlayerMessage", "logSystemMessage"}, at = @At("HEAD"), cancellable = true)
	private void keyframe$skipReportLog(CallbackInfo ci) {
		if (Keyframe.INSTANCE.getActive()) ci.cancel();
	}
}
//?}
