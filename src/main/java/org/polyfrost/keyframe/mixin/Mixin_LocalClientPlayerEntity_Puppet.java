package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import org.polyfrost.keyframe.playback.LocalEvents;
import org.polyfrost.keyframe.playback.Keyframe;
import org.polyfrost.keyframe.playback.Puppet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
abstract class Mixin_LocalClientPlayerEntity_Puppet {
    @Inject(method = "tick", at = @At("HEAD"))
    private void keyframe$beforeTick(CallbackInfo ci) {
        Puppet.beforeTick((LocalPlayer) (Object) this);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void keyframe$afterTick(CallbackInfo ci) {
        Puppet.afterTick((LocalPlayer) (Object) this);
    }

    @WrapWithCondition(
        method = "playSound",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;playSound(DDDLjava/lang/String;FFZ)V")
    )
    private boolean keyframe$recordOwnSound(Level world, double x, double y, double z, String sound, float volume, float pitch, boolean ignoreDistance) {
        LocalEvents.sound(x, y, z, sound, volume, pitch);
        return !Keyframe.INSTANCE.getActive();
    }
}
*///?}
