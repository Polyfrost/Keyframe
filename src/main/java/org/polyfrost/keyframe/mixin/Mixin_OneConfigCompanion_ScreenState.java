package org.polyfrost.keyframe.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
//? if >1.8.9 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.polyfrost.keyframe.export.Export;
import org.polyfrost.keyframe.export.PreviewFrame;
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
	@WrapMethod(method = "submitHud", require = 0)
	private void keyframe$submitHud(GuiGraphicsExtractor graphics, Operation<Void> original) {
		if (Export.renderHud()) PreviewFrame.INSTANCE.unfitted(() -> original.call(graphics));
	}

	@WrapMethod(method = "submitHudLayer", require = 0)
	private void keyframe$submitHudLayer(GuiGraphicsExtractor graphics, int layer, Operation<Void> original) {
		if (Export.renderHud()) PreviewFrame.INSTANCE.unfitted(() -> original.call(graphics, layer));
	}
	//?}
}
