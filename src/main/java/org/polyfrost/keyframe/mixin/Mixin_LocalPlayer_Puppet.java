package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import net.minecraft.client.player.LocalPlayer;
import org.polyfrost.keyframe.playback.Puppet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
abstract class Mixin_LocalPlayer_Puppet {
    @Inject(method = "tick", at = @At("HEAD"))
    private void keyframe$beforeTick(CallbackInfo ci) {
        Puppet.INSTANCE.beforeTick((LocalPlayer) (Object) this);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void keyframe$afterTick(CallbackInfo ci) {
        Puppet.INSTANCE.afterTick((LocalPlayer) (Object) this);
    }

    @Inject(method = "rideTick", at = @At("TAIL"))
    private void keyframe$afterRide(CallbackInfo ci) {
        Puppet.INSTANCE.afterRide((LocalPlayer) (Object) this);
    }
}
//?}
