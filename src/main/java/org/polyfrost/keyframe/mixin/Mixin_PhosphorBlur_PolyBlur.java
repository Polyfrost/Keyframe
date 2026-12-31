package org.polyfrost.keyframe.mixin;

import org.polyfrost.keyframe.export.Export;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
        "org.polyfrost.polyblur.client.blur.phosphor.PhosphorBlur",
        "org.polyfrost.polyblur.client.blur.phosphor.HybridHandPhosphor",
        "org.polyfrost.polyblur.client.blur.motion.MotionBlur",
        "org.polyfrost.polyblur.client.blur.motion.MotionVelocityPass",
        "org.polyfrost.polyblur.client.blur.motion.WorldCamera"
}, remap = false)
abstract class Mixin_PhosphorBlur_PolyBlur {
    // PolyBlur's own method is called render on every version, so keep the global replacement away from it
    //~ if >=26.1 'method = {"render"' -> 'method = {"render"'
    @Inject(method = {"render", "run", "capture"}, at = @At("HEAD"), cancellable = true, require = 0)
    private static void keyframe$skipDiscardedFrame(CallbackInfo ci) {
        if (Export.discardsFrame()) ci.cancel();
    }
}
