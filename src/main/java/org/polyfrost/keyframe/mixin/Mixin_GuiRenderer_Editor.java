package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
//? if >=1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.textures.GpuTexture;
//? if <26.2 {
/*import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import org.polyfrost.keyframe.export.PreviewTexture;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Supplier;

@Mixin(GuiRenderer.class)
abstract class Mixin_GuiRenderer_Editor {
	//? if >=26.2 {
	@Unique private static final double FARTHEST_DEPTH = 0.0;

	@Shadow @Final private List<?> draws;
	//?} else {
	/*@Unique private static final double FARTHEST_DEPTH = 1.0;

	@Shadow @Final private List<?> meshesToDraw;
	*///?}

	@Unique private static final Identifier keyframe$BLUR = Identifier.withDefaultNamespace("blur");

	@Shadow @Final GuiRenderState renderState;

	@Unique private int keyframe$previewBlurDraw = -1;

	@WrapOperation(
		method = "prepare",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;addElementsToMeshes(Lnet/minecraft/client/renderer/state/gui/GuiRenderState$TraverseRange;)V", ordinal = 0)
	)
	private void keyframe$splitAtPreviewBlur(GuiRenderer renderer, GuiRenderState.TraverseRange range, Operation<Void> original) {
		this.keyframe$previewBlurDraw = -1;
		this.renderState.keyframe$collect(
			() -> original.call(renderer, range),
			//? if >=26.2 {
			() -> this.keyframe$previewBlurDraw = this.draws.size()
			//?} else
			//() -> this.keyframe$previewBlurDraw = this.meshesToDraw.size()
		);
	}

	//? if >=26.2 {
	@AllowInjector.OriginalCall(reason = "The draws are split in two so the blur can run between them")
	@WrapOperation(
		method = "draw",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;executeDrawRange(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;II)V", ordinal = 0)
	)
	private void keyframe$blurPreview(GuiRenderer renderer, Supplier<String> label, RenderTarget target, GpuBufferSlice transforms, int start, int end, Operation<Void> original) {
		int blur = this.keyframe$previewBlurDraw;
		if (blur < 0 || blur >= end) {
			original.call(renderer, label, target, transforms, start, end);
			return;
		}
		if (blur > start) original.call(renderer, label, target, transforms, start, blur);
		keyframe$blur(target);
		original.call(renderer, label, target, transforms, blur, end);
	}
	//?} else {
	/*@AllowInjector.OriginalCall(reason = "The draws are split in two so the blur can run between them")
	@WrapOperation(
		method = "draw",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;executeDrawRange(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lcom/mojang/blaze3d/buffers/GpuBuffer;Lcom/mojang/blaze3d/vertex/VertexFormat$IndexType;II)V", ordinal = 0)
	)
	private void keyframe$blurPreview(GuiRenderer renderer, Supplier<String> label, RenderTarget target, GpuBufferSlice fog, GpuBufferSlice transforms, GpuBuffer indices, VertexFormat.IndexType indexType, int start, int end, Operation<Void> original) {
		int blur = this.keyframe$previewBlurDraw;
		if (blur < 0 || blur >= end) {
			original.call(renderer, label, target, fog, transforms, indices, indexType, start, end);
			return;
		}
		if (blur > start) original.call(renderer, label, target, fog, transforms, indices, indexType, start, blur);
		keyframe$blur(target);
		original.call(renderer, label, target, fog, transforms, indices, indexType, blur, end);
	}
	*///?}

	@Unique
	private static void keyframe$blur(RenderTarget target) {
		GpuTexture depth = target.getDepthTexture();
		if (depth != null) RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(depth, FARTHEST_DEPTH);
		GameRenderer renderer = Minecraft.getInstance().gameRenderer;
		PostChain chain = Minecraft.getInstance().getShaderManager().getPostChain(keyframe$BLUR, LevelTargetBundle.MAIN_TARGETS);
		if (chain != null) chain.process(target, renderer.resourcePool);
	}

	@Inject(
		method = "draw",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;processBlurEffect()V")
	)
	private void keyframe$capturePreview(CallbackInfo ci) {
		PreviewTexture.capture();
	}
}
//?}
//?}
