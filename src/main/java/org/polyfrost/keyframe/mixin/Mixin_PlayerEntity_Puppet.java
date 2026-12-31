package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import net.minecraft.world.entity.player.Player;
import org.polyfrost.keyframe.playback.Puppet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class Mixin_PlayerEntity_Puppet {
    @Inject(method = "rideTick", at = @At("TAIL"))
    private void keyframe$afterRide(CallbackInfo ci) {
        Puppet.afterRide((Player) (Object) this);
    }
}
*///?}
