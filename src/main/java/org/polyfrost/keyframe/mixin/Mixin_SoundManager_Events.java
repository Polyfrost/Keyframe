package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import org.polyfrost.keyframe.playback.Keyframe;
import org.polyfrost.keyframe.playback.LocalEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundManager.class)
abstract class Mixin_SoundManager_Events {
	@Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)V", at = @At("RETURN"))
	private void keyframe$recordUiSound(SoundInstance instance, CallbackInfo ci) {
		LocalEvents.uiSound(instance);
	}

	@WrapMethod(method = "resume")
	private void keyframe$keepPaused(Operation<Void> original) {
		if (!Keyframe.INSTANCE.getActive() || !Minecraft.getInstance().isPaused()) {
			original.call();
		}
	}
}
*///?}
