package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
//? if <1.21.11 {
/*import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.polyfrost.keyframe.export.Export;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugScreenOverlay.class)
abstract class Mixin_DebugScreenOverlay_Export {
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true, order = 1100)
	private void keyframe$gateOverlay(CallbackInfo ci) {
		if (!Export.renderHud() || Keyframe.INSTANCE.getPreviewing()) ci.cancel();
	}
}
*///?}
//?}
