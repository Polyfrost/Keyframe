package org.polyfrost.keyframe.mixin.ornithe;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.render.entity.PlayerRenderer;
import net.minecraft.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.polyfrost.keyframe.playback.Puppet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerRenderer.class)
abstract class Mixin_PlayerRenderer_FreeCamera {
	@ModifyExpressionValue(
		method = "render(Lnet/minecraft/client/entity/living/player/ClientPlayerEntity;DDDFF)V",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/render/entity/EntityRenderDispatcher;camera:Lnet/minecraft/entity/Entity;", opcode = Opcodes.GETFIELD)
	)
	private Entity keyframe$showLocalPlayer(Entity camera) {
		return Puppet.viewedEntity(camera);
	}
}
