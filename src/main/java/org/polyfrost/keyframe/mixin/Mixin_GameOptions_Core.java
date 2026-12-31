package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import net.minecraft.client.Options;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
abstract class Mixin_GameOptions_Core {
    @Inject(method = "save", at = @At("HEAD"), cancellable = true, order = 1100)
    private void keyframe$gateSave(CallbackInfo ci) {
        if (Keyframe.INSTANCE.deferOptionsSave()) ci.cancel();
    }
}
*///?}
