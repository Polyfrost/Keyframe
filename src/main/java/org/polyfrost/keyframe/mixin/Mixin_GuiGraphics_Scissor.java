package org.polyfrost.keyframe.mixin;

//? if >=1.21.1 <1.21.11 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.polyfrost.keyframe.export.PreviewFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiGraphicsExtractor.class)
abstract class Mixin_GuiGraphics_Scissor {
	@Unique
	@ModifyExpressionValue(method = "applyScissor", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getHeight()I"))
	private int keyframe$windowScissorHeight(int height) {
		return PreviewFrame.scissorHeight(height);
	}
}
*///?}
