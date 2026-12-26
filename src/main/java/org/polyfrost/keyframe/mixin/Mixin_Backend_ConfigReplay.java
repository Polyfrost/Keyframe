package org.polyfrost.keyframe.mixin;

import org.polyfrost.keyframe.playback.ConfigReplay;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.config.v1.backend.Backend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Backend.class, remap = false)
abstract class Mixin_Backend_ConfigReplay {
	@Inject(method = "save(Lorg/polyfrost/oneconfig/api/config/v1/Tree;)Z", at = @At("HEAD"), cancellable = true)
	private void keyframe$keepLiveValues(Tree tree, CallbackInfoReturnable<Boolean> cir) {
		if (ConfigReplay.replaces(tree.getID())) cir.setReturnValue(true);
	}
}
