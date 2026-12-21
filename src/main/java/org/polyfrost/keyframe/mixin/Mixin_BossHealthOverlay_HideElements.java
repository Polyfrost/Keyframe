package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.polyfrost.keyframe.KeyframeConfig;
import org.polyfrost.keyframe.export.Export;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BossHealthOverlay.class)
abstract class Mixin_BossHealthOverlay_HideElements {
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void keyframe$hideBossBars(CallbackInfo ci) {
		if (Export.hides(KeyframeConfig.INSTANCE.getShowBossBars())) ci.cancel();
	}
}
//?}
