package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.polyfrost.keyframe.playback.Puppet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderDispatcher.class)
abstract class Mixin_EntityRenderDispatcher_Puppet {
    @Shadow public Entity camera;

    @ModifyExpressionValue(
        method = "prepare",
        at = {
            @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;yRot:F", opcode = Opcodes.GETFIELD),
            @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;yRotO:F", opcode = Opcodes.GETFIELD)
        }
    )
    private float keyframe$cameraYaw(float yaw) {
        return Puppet.cameraLastYaw(camera, yaw);
    }

    @ModifyExpressionValue(
        method = "prepare",
        at = {
            @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;xRot:F", opcode = Opcodes.GETFIELD),
            @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;xRotO:F", opcode = Opcodes.GETFIELD)
        }
    )
    private float keyframe$cameraPitch(float pitch) {
        return Puppet.cameraLastPitch(camera, pitch);
    }
}
*///?}
