package org.polyfrost.keyframe.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
//? if >1.8.9 {
import org.polyfrost.keyframe.export.PreviewFrame;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
//?}
import org.polyfrost.keyframe.playback.Keyframe;
import org.polyfrost.keyframe.playback.ScreenReplay;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * OneConfig 1.13.0 and newer draw HUDs from the companion object. {@link Mixin_OneConfig_ScreenState} covers older versions.
 */
@Pseudo
@Mixin(targets = "org.polyfrost.oneconfig.internal.OneConfig$Companion", remap = false)
abstract class Mixin_OneConfigCompanion_ScreenState {
	@ModifyExpressionValue(
		method = "prepareHud",
		at = @At(value = "INVOKE", target = "Lorg/polyfrost/oneconfig/api/platform/v1/ScreenPlatform;current()Ljava/lang/Object;"),
		require = 0
	)
	private @Nullable Object keyframe$recordedScreen(@Nullable Object screen) {
		return Keyframe.INSTANCE.getPreviewing() ? ScreenReplay.INSTANCE.getPreviewed() : screen;
	}

	//? if >1.8.9 {
	@ModifyVariable(method = "submitHudLayer", at = @At("HEAD"), argsOnly = true, require = 0)
	private int keyframe$unfitHudLayer(int layer) {
		PreviewFrame.INSTANCE.unfit();
		return layer;
	}

	@ModifyVariable(method = "submitHudLayer", at = @At("RETURN"), argsOnly = true, require = 0)
	private int keyframe$refitHudLayer(int layer) {
		PreviewFrame.INSTANCE.refit();
		return layer;
	}
	//?}
}
