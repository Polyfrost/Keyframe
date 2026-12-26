package org.polyfrost.keyframe.mixin;

import org.polyfrost.keyframe.playback.ConfigReplay;
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshotStore;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CompatSnapshotStore.class, remap = false)
abstract class Mixin_CompatSnapshotStore_ConfigReplay {
	@Inject(method = "putValue(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/Object;Z)V", at = @At("HEAD"), cancellable = true)
	private void keyframe$keepLiveValues(String profile, String tree, String key, Object value, boolean schedule, CallbackInfo ci) {
		if (ConfigReplay.replaces(tree)) ci.cancel();
	}
}
