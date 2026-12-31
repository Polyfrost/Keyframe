package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
//? if >=1.21.11
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.polyfrost.keyframe.playback.Keyframe;
import org.polyfrost.keyframe.playback.LocalEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.21.11
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundManager.class)
abstract class Mixin_SoundManager_Audio {
    @Inject(method = "play", at = @At("RETURN"))
    //? if >=1.21.11 {
    private void keyframe$recordUiSound(SoundInstance instance, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (cir.getReturnValue() == SoundEngine.PlayResult.NOT_STARTED) return;
    //?} else {
    /*private void keyframe$recordUiSound(SoundInstance instance, CallbackInfo ci) {
    if (instance.getSound() == null) return;
    *///?}
        LocalEvents.uiSound(instance);
    }

    @Inject(method = "resume", at = @At("HEAD"), cancellable = true, order = 1100)
    private void keyframe$keepPaused(CallbackInfo ci) {
        if (Keyframe.INSTANCE.getActive() && Minecraft.getInstance().isPaused()) ci.cancel();
    }
}
//?}
