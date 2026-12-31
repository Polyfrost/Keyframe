package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
//? if >=26.3 {
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.SDLEventHandler;
import net.minecraft.client.Minecraft;
import org.polyfrost.keyframe.playback.Keyframe;
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDL_Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(SDLEventHandler.class)
abstract class Mixin_SDLEventHandler_Core {
    @ModifyArg(
            method = "handleKeyEvent",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;execute(Ljava/lang/Runnable;)V")
    )
    private Runnable keyframe$gateKey(Runnable task, @Local(argsOnly = true) SDL_Event event) {
        if (!Keyframe.INSTANCE.getBlocksInput()) {
            return task;
        } else if (event.type() == SDLEvents.SDL_EVENT_KEY_DOWN && event.key().scancode() == InputConstants.KEY_ESCAPE) {
            return (Runnable) Keyframe.INSTANCE::stop;
        } else {
            return (Runnable) () -> {};
        }
    }

    @ModifyArg(
            method = {
                    "handleTextInputEvent",
                    "handleTextEditingEvent",
                    "handleMouseMotionEvent",
                    "handleMouseButtonEvent",
                    "handleMouseWheelEvent",
                    "handleDropCompleteEvent"
            },
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;execute(Ljava/lang/Runnable;)V")
    )
    private Runnable keyframe$gateInput(Runnable task) {
        return Keyframe.INSTANCE.getBlocksInput() ? (Runnable) () -> {} : task;
    }
}
//?}
//?}
