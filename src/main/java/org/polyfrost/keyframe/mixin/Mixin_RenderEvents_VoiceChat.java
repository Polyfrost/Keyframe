package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.voice.client.RenderEvents", remap = false)
abstract class Mixin_RenderEvents_VoiceChat {
    @Inject(method = "renderIcon", at = @At("HEAD"), cancellable = true, require = 0)
    private void keyframe$hideOwnIcon(CallbackInfo ci) {
        if (Keyframe.INSTANCE.getActive()) ci.cancel();
    }
}
//?}
