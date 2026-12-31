package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
//? if <1.21.11 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
*///?}
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.audio.Library;
import java.nio.IntBuffer;
import org.polyfrost.keyframe.export.AudioCapture;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Library.class)
abstract class Mixin_Library_Audio {
    @Inject(method = "openDeviceOrFallback", at = @At("HEAD"), cancellable = true, order = 1100)
    private static void keyframe$openLoopback(CallbackInfoReturnable<Long> cir) {
        if (AudioCapture.getArmed()) cir.setReturnValue(AudioCapture.openDevice());
    }

    @ModifyReturnValue(method = "isCurrentDeviceDisconnected", at = @At("RETURN"))
    private boolean keyframe$forceReopen(boolean disconnected) {
        return disconnected || AudioCapture.getSwitching();
    }

    //? if >=1.21.11 {
    @ModifyReturnValue(method = "createAttributes", at = @At("RETURN"))
    private IntBuffer keyframe$loopbackFormat(IntBuffer attributes, @Local(argsOnly = true) MemoryStack stack) {
        return AudioCapture.getArmed() ? AudioCapture.attributes(stack, attributes) : attributes;
    }
    //?} else {
    /*@WrapOperation(
        method = "init",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/openal/ALC10;alcCreateContext(JLjava/nio/IntBuffer;)J")
    )
    private long keyframe$loopbackFormat(long device, IntBuffer attributes, Operation<Long> original) {
        if (!AudioCapture.getArmed()) return original.call(device, attributes);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            return original.call(device, AudioCapture.attributes(stack, attributes));
        }
    }
    *///?}
}
//?}
