package org.polyfrost.keyframe.mixin.ornithe;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.render.GameRenderer;
import org.polyfrost.keyframe.playback.Puppet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = GameRenderer.class, priority = 1500)
abstract class Mixin_GameRenderer_FreeCamera {
	@ModifyExpressionValue(method = "transformCamera", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getEyeHeight()F"))
	private float keyframe$freeCameraEyeHeight(float eyeHeight) {
		return Puppet.freeCameraEyeHeight(eyeHeight);
	}
}
