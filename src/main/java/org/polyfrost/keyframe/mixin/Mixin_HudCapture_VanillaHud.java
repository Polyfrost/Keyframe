package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
//? if >=1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.joml.Matrix3x2fStack;
import org.polyfrost.keyframe.export.PreviewFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.polyfrost.vanillahud.render.HudCapture", remap = false)
abstract class Mixin_HudCapture_VanillaHud {
	@Unique
	private static final Matrix3x2fStack keyframe$unfitted = new Matrix3x2fStack(1);

	@ModifyExpressionValue(
		method = "pose",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;pose()Lorg/joml/Matrix3x2fStack;", remap = true),
		require = 0
	)
	private Matrix3x2fStack keyframe$unfitPreview(Matrix3x2fStack pose) {
		float scale = PreviewFrame.INSTANCE.getFitScale();
		if (scale == 0f) return pose;
		float x = PreviewFrame.INSTANCE.getFitX();
		keyframe$unfitted.set(pose.m00 / scale, pose.m01 / scale, pose.m10 / scale, pose.m11 / scale, (pose.m20 - x) / scale, pose.m21 / scale);
		return keyframe$unfitted;
	}
}
//?} else {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.joml.Matrix4f;
import org.polyfrost.keyframe.export.PreviewFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.polyfrost.vanillahud.render.HudCapture", remap = false)
abstract class Mixin_HudCapture_VanillaHud {
	@Unique
	private static final Matrix4f keyframe$unfitted = new Matrix4f();

	@ModifyExpressionValue(
		method = "pose",
		at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;pose()Lorg/joml/Matrix4f;", remap = true),
		require = 0
	)
	private Matrix4f keyframe$unfitPreview(Matrix4f pose) {
		float scale = PreviewFrame.INSTANCE.getFitScale();
		if (scale == 0f) return pose;
		float x = PreviewFrame.INSTANCE.getFitX();
		return keyframe$unfitted.scaling(1f / scale, 1f / scale, 1f).translate(-x, 0f, 0f).mul(pose);
	}
}
*///?}
//?}
