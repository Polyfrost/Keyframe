package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
//?} else {
/*import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}
import net.minecraft.client.renderer.entity.EntityRenderer;
import org.polyfrost.keyframe.KeyframeConfig;
import org.polyfrost.keyframe.export.Export;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
abstract class Mixin_EntityRenderer_HideNameTags {
	//? if >1.8.9 {
	@ModifyExpressionValue(
		//? if >=26.2 {
		method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;shouldShowName(Lnet/minecraft/world/entity/Entity;D)Z")
		//?} elif >=1.21.11 {
		/*method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;shouldShowName(Lnet/minecraft/world/entity/Entity;D)Z")
		*///?} else {
		/*method = "render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;shouldShowName(Lnet/minecraft/world/entity/Entity;)Z")
		*///?}
	)
	private boolean keyframe$hideNameTags(boolean shown) {
		return shown && !Export.hides(KeyframeConfig.INSTANCE.getShowNameTags());
	}
	//?} else {
	/*@Inject(method = "renderNameTag(Lnet/minecraft/world/entity/Entity;Ljava/lang/String;DDDI)V", at = @At("HEAD"), cancellable = true)
	private void keyframe$hideNameTags(CallbackInfo ci) {
		if (Export.hides(KeyframeConfig.INSTANCE.getShowNameTags())) ci.cancel();
	}
	*///?}
}
