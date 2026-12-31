package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.polyfrost.keyframe.playback.Puppet;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
abstract class Mixin_LivingEntityRenderer_FreeCamera {
    @ModifyExpressionValue(
        method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;)Z",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/render/entity/EntityRenderDispatcher;camera:Lnet/minecraft/world/entity/Entity;", opcode = Opcodes.GETFIELD)
    )
    private @Nullable Entity keyframe$hideLocalNameTag(@Nullable Entity camera) {
        return Puppet.viewedEntity(camera);
    }
}
*///?}
