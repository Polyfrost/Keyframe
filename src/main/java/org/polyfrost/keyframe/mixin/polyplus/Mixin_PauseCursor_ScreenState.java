package org.polyfrost.keyframe.mixin.polyplus;

import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.polyfrost.polyplus.client.gui.pausescreen.PauseCursor", remap = false)
abstract class Mixin_PauseCursor_ScreenState {
    @Inject(method = "claim", at = @At("HEAD"), cancellable = true, require = 0)
    private void keyframe$leaveCursor(CallbackInfoReturnable<Boolean> cir) {
        if (Keyframe.INSTANCE.getActive()) cir.setReturnValue(false);
    }
}
