package org.polyfrost.keyframe.mixin.polyplus;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.polyfrost.keyframe.export.Export;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.polyfrost.polyplus.client.utils.CosmeticClock", remap = false)
abstract class Mixin_CosmeticClock_Export {
    @ModifyExpressionValue(method = "seconds", at = @At(value = "INVOKE", target = "Ljava/lang/System;nanoTime()J"), require = 0)
    private static long keyframe$exportClock(long nanos) {
        return Export.nanos();
    }
}
