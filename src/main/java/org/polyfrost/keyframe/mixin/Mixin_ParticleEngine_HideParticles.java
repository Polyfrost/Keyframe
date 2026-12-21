package org.polyfrost.keyframe.mixin;

import net.minecraft.client.particle.ParticleEngine;
import org.polyfrost.keyframe.KeyframeConfig;
import org.polyfrost.keyframe.export.Export;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
abstract class Mixin_ParticleEngine_HideParticles {
	@Inject(method = "add(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true)
	private void keyframe$hideParticles(CallbackInfo ci) {
		if (Export.hides(KeyframeConfig.INSTANCE.getShowParticles())) ci.cancel();
	}
}
