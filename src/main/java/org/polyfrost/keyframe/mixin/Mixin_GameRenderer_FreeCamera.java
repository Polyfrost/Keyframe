package org.polyfrost.keyframe.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.GameRenderer;
//? if >1.8.9 {
import org.polyfrost.keyframe.playback.FreeCamera;
//?} else
//import org.polyfrost.keyframe.playback.Puppet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if 1.8.9
//import org.spongepowered.asm.mixin.injection.ModifyVariable;

//? if >1.8.9 {
@Mixin(GameRenderer.class)
//?} else
//@Mixin(value = GameRenderer.class, priority = 1500)
abstract class Mixin_GameRenderer_FreeCamera {
    //? if >=26.3 {
    @ModifyExpressionValue(method = "renderLevel", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;nauseaEffectIntensity:F"))
    private float keyframe$steadyNausea(float intensity) {
        return FreeCamera.INSTANCE.getCurrent() == null ? intensity : 0f;
    }
    //?} elif >=1.21.11 {
    /*@ModifyExpressionValue(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getEffectBlendFactor(Lnet/minecraft/core/Holder;F)F"))
    private float keyframe$steadyNausea(float intensity) {
        return FreeCamera.INSTANCE.getCurrent() == null ? intensity : 0f;
    }
    *///?} elif >1.8.9 {
    /*@ModifyExpressionValue(
        method = "renderLevel",
        at = {
            @At(value = "FIELD", target = "Lnet/minecraft/client/player/LocalPlayer;spinningEffectIntensity:F"),
            @At(value = "FIELD", target = "Lnet/minecraft/client/player/LocalPlayer;oSpinningEffectIntensity:F")
        }
    )
    private float keyframe$steadyNausea(float intensity) {
        return FreeCamera.INSTANCE.getCurrent() == null ? intensity : 0f;
    }
    *///?} else {
    /*@ModifyVariable(method = "transformCamera", at = @At("STORE"), ordinal = 1)
    private float keyframe$freeCameraEyeHeight(float eyeHeight) {
        return Puppet.freeCameraEyeHeight(eyeHeight);
    }
    *///?}
}
