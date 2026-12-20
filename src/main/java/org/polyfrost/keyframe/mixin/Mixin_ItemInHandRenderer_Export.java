package org.polyfrost.keyframe.mixin;

//? if >=26.3 {
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
//?} else
/*import net.minecraft.client.renderer.ItemInHandRenderer;*/
import org.polyfrost.keyframe.export.Export;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=26.3 {
@Mixin(FirstPersonHandsAndItemsRenderer.class)
//?} else
/*@Mixin(ItemInHandRenderer.class)*/
abstract class Mixin_ItemInHandRenderer_Export {
	//? if >=26.2 {
	@Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
	//?} else
	/*@Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)*/
	private void keyframe$hideHand(CallbackInfo ci) {
		if (!Export.renderHud()) ci.cancel();
	}
}
