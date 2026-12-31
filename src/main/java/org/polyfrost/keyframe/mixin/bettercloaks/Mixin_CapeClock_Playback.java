package org.polyfrost.keyframe.mixin.bettercloaks;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {"dev.deftu.bettercloaks.source.SourcedCape", "dev.deftu.bettercloaks.render.CapeSimulation"}, remap = false)
abstract class Mixin_CapeClock_Playback {
    @ModifyExpressionValue(method = {"<clinit>", "frame", "step"}, at = @At(value = "INVOKE", target = "Ljava/lang/System;nanoTime()J"), require = 0)
    private static long keyframe$playbackClock(long nanos) {
        return Keyframe.INSTANCE.animationNanos();
    }
}
