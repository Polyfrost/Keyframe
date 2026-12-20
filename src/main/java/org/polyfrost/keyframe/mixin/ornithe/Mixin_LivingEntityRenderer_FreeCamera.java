package org.polyfrost.keyframe.mixin.ornithe;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.polyfrost.keyframe.playback.Puppet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
abstract class Mixin_LivingEntityRenderer_FreeCamera {
	@ModifyExpressionValue(
		method = "shouldRenderNameTag(Lnet/minecraft/entity/living/LivingEntity;)Z",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/render/entity/EntityRenderDispatcher;camera:Lnet/minecraft/entity/Entity;", opcode = Opcodes.GETFIELD)
	)
	private Entity keyframe$hideLocalNameTag(Entity camera) {
		return Puppet.viewedEntity(camera);
	}
}
