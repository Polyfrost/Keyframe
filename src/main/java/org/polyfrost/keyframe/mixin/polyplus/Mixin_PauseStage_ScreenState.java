package org.polyfrost.keyframe.mixin.polyplus;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.polyfrost.keyframe.compat.PolyPlusCompat;
import org.polyfrost.keyframe.export.Export;
import org.polyfrost.keyframe.playback.FreeCamera;
import org.polyfrost.keyframe.playback.Keyframe;
import org.polyfrost.keyframe.playback.ScreenReplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.polyfrost.polyplus.client.gui.pausescreen.PauseStage", remap = false)
abstract class Mixin_PauseStage_ScreenState {
    @ModifyExpressionValue(method = "frame", at = @At(value = "INVOKE", target = "Ljava/lang/System;nanoTime()J"), require = 0)
    private static long keyframe$replayClock(long nanos) {
        return Keyframe.INSTANCE.getActive() ? Export.nanos() + PolyPlusCompat.getSkippedNanos() : nanos;
    }

    @Inject(method = "enter", at = @At("RETURN"), require = 0)
    private void keyframe$catchUp(CallbackInfoReturnable<Boolean> cir) {
        if (Keyframe.INSTANCE.getActive() && cir.getReturnValueZ()) PolyPlusCompat.skip(ScreenReplay.INSTANCE.getScreenAge());
    }

    @Inject(method = "pose", at = @At("HEAD"), cancellable = true, require = 0)
    private static void keyframe$yieldCamera(CallbackInfoReturnable<Object> cir) {
        if (FreeCamera.INSTANCE.getCurrent() != null) cir.setReturnValue(null);
    }

    @Inject(method = "applyLegacyCamera", at = @At("HEAD"), cancellable = true, require = 0)
    private static void keyframe$yieldLegacyCamera(CallbackInfoReturnable<Boolean> cir) {
        if (FreeCamera.INSTANCE.getCurrent() != null) cir.setReturnValue(false);
    }

    @Inject(method = "fov", at = @At("HEAD"), cancellable = true, require = 0)
    private static void keyframe$yieldFov(float original, CallbackInfoReturnable<Float> cir) {
        if (FreeCamera.INSTANCE.getCurrent() != null) cir.setReturnValue(original);
    }
}
