package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import net.minecraft.client.gui.screens.ConnectScreen;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConnectScreen.class)
abstract class Mixin_ConnectScreen_Core {
    @Inject(method = "startConnecting", at = @At("HEAD"), cancellable = true, order = 1100)
    private static void keyframe$gateConnect(CallbackInfo ci) {
        if (Keyframe.INSTANCE.getActive()) ci.cancel();
    }
}
//?}
