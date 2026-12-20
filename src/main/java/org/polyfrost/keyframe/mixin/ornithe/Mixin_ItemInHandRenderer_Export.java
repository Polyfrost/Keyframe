package org.polyfrost.keyframe.mixin.ornithe;

import net.minecraft.client.render.ItemInHandRenderer;
import org.polyfrost.keyframe.export.Export;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class Mixin_ItemInHandRenderer_Export {
	@Inject(method = "renderInFirstPerson", at = @At("HEAD"), cancellable = true)
	private void keyframe$hideHand(CallbackInfo ci) {
		if (!Export.renderHud()) ci.cancel();
	}
}
