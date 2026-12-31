package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.compose.minecraft.screen.ComposeScreen;
import org.polyfrost.keyframe.playback.InputGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ComposeScreen.class)
abstract class Mixin_ComposeScreen_Core {
    @WrapOperation(method = "handleInputs", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Mouse;next()Z"))
    private boolean keyframe$gateMouse(Operation<Boolean> original) {
        return InputGate.mouse(original);
    }

    @WrapOperation(method = "handleInputs", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Keyboard;next()Z"))
    private boolean keyframe$gateKeyboard(Operation<Boolean> original) {
        return InputGate.keyboard(original);
    }
}
*///?}
