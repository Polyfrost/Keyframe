package org.polyfrost.keyframe.mixin.polyplus;

import org.polyfrost.keyframe.compat.PolyPlusCompat;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.polyfrost.polyplus.client.gui.pausescreen.PauseRecordingKt", remap = false)
abstract class Mixin_PauseRecording_Replay {
	@Inject(method = "readView", at = @At("HEAD"), cancellable = true, require = 0)
	private static void keyframe$showRecording(CallbackInfoReturnable<Object> cir) {
		if (!Keyframe.INSTANCE.getActive()) return;
		Object view = PolyPlusCompat.INSTANCE.replayRecordingView();
		if (view != null) cir.setReturnValue(view);
	}
}
