package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.keyframe.editor.CameraPose;
import org.polyfrost.keyframe.playback.FreeCamera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "io.github.moehreag.soundfix.b3d_audio.Listener", remap = false)
abstract class Mixin_SoundFixListener_Audio {
    @WrapOperation(method = "setTransform", at = @At(value = "INVOKE", target = "Lorg/lwjgl/openal/AL10;alListener3f(IFFF)V"))
    private void keyframe$hearAtFreeCamera(int param, float x, float y, float z, Operation<Void> original) {
        CameraPose pose = FreeCamera.INSTANCE.getCurrent();
        if (pose == null) original.call(param, x, y, z);
        else original.call(param, (float) pose.getX(), (float) pose.getY(), (float) pose.getZ());
    }

    @WrapOperation(method = "setTransform", at = @At(value = "INVOKE", target = "Lorg/lwjgl/openal/AL10;alListenerfv(I[F)V"))
    private void keyframe$faceFreeCamera(int param, float[] orientation, Operation<Void> original) {
        CameraPose pose = FreeCamera.INSTANCE.getCurrent();
        original.call(param, pose == null ? orientation : pose.listenerOrientation());
    }
}
*///?}
