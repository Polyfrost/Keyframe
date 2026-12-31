package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
//~ if <1.21.11 'Matrix3x2fStack' -> 'Matrix4f'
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
    //~ if <1.21.11 'Matrix3x2fStack keyframe$unfitted = new Matrix3x2fStack(1)' -> 'Matrix4f keyframe$unfitted = new Matrix4f()'
    private static final Matrix3x2fStack keyframe$unfitted = new Matrix3x2fStack(1);

    @ModifyExpressionValue(
            method = "pose",
            //? if >=1.21.11 {
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;pose()Lorg/joml/Matrix3x2fStack;", remap = true),
            //?} else {
            /*at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;pose()Lorg/joml/Matrix4f;", remap = true),
            *///?}
            require = 0
    )
    //~ if <1.21.11 'Matrix3x2fStack' -> 'Matrix4f'
    private Matrix3x2fStack keyframe$unfitPreview(Matrix3x2fStack pose) {
        float scale = PreviewFrame.INSTANCE.getFitScale();
        if (scale == 0f) return pose;
        float x = PreviewFrame.INSTANCE.getFitX();
        //? if >=1.21.11 {
        keyframe$unfitted.set(pose.m00 / scale, pose.m01 / scale, pose.m10 / scale, pose.m11 / scale, (pose.m20 - x) / scale, pose.m21 / scale);
        return keyframe$unfitted;
        //?} else {
        /*return keyframe$unfitted.scaling(1f / scale, 1f / scale, 1f).translate(-x, 0f, 0f).mul(pose);
        *///?}
    }
}
//?}
