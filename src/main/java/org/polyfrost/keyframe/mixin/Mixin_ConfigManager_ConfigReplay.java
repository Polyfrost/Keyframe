package org.polyfrost.keyframe.mixin;

import org.polyfrost.keyframe.playback.ConfigReplay;
import org.polyfrost.oneconfig.api.config.v1.ConfigManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ConfigManager.class, remap = false)
abstract class Mixin_ConfigManager_ConfigReplay {
	@Inject(method = "onClose", at = @At("HEAD"))
	private void keyframe$saveInPlace(CallbackInfo ci) {
		ConfigReplay.INSTANCE.closing();
	}
}
