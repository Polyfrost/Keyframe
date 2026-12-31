package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.KeyMapping;
import org.polyfrost.keyframe.playback.Puppet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KeyMapping.class)
abstract class Mixin_KeyMapping_Puppet {
    @ModifyReturnValue(method = "isDown", at = @At("RETURN"))
    private boolean keyframe$holdUseKey(boolean down) {
        return Puppet.INSTANCE.isDown((KeyMapping) (Object) this, down);
    }
}
//?}
