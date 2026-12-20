package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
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
//? if >=1.21.11 {
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?} else
/*import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;*/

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

	@WrapMethod(method = "resume")
	private void keyframe$keepPaused(Operation<Void> original) {
		if (!Keyframe.INSTANCE.getActive() || !Minecraft.getInstance().isPaused()) {
			original.call();
		}
	}
}
//?}
