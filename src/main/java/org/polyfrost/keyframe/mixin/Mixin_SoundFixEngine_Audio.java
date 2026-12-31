package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.polyfrost.keyframe.export.AudioCapture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "io.github.moehreag.soundfix.sounds.SoundEngine", remap = false)
abstract class Mixin_SoundFixEngine_Audio {
    @Inject(method = "tick", at = @At("TAIL"))
    private void keyframe$drainLoopback(boolean paused, CallbackInfo ci) {
        AudioCapture.tick();
    }

    @ModifyReturnValue(method = "shouldChangeDevice", at = @At("RETURN"))
    private boolean keyframe$holdLoopback(boolean change) {
        return change && !AudioCapture.getArmed();
    }
}
*///?}
