package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Camera;
import org.objectweb.asm.Opcodes;
import org.polyfrost.keyframe.playback.Puppet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Camera.class)
abstract class Mixin_Camera_FreeCamera {
    @ModifyExpressionValue(method = "setup", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Player;yRot:F", opcode = Opcodes.GETFIELD))
    private static float keyframe$billboardYaw(float yaw) {
        return Puppet.billboardYaw(yaw);
    }

    @ModifyExpressionValue(method = "setup", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Player;xRot:F", opcode = Opcodes.GETFIELD))
    private static float keyframe$billboardPitch(float pitch) {
        return Puppet.billboardPitch(pitch);
    }
}
*///?}
