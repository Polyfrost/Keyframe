package org.polyfrost.keyframe.mixin;

//? if >=26.2 {
import net.minecraft.client.gui.Hud;
//?} else
/*import net.minecraft.client.gui.Gui;*/
//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.gui.components.ChatComponent;
import org.objectweb.asm.Opcodes;
*///?}
import org.polyfrost.keyframe.KeyframeConfig;
import org.polyfrost.keyframe.export.Export;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=26.2 {
@Mixin(Hud.class)
//?} else
/*@Mixin(Gui.class)*/
abstract class Mixin_Hud_HideElements {
	//? if >1.8.9 {
	@Inject(method = "extractChat", at = @At("HEAD"), cancellable = true)
	private void keyframe$hideChat(CallbackInfo ci) {
		if (Export.hides(KeyframeConfig.INSTANCE.getShowChat())) ci.cancel();
	}

	@Inject(method = "extractScoreboardSidebar", at = @At("HEAD"), cancellable = true)
	private void keyframe$hideScoreboard(CallbackInfo ci) {
		if (Export.hides(KeyframeConfig.INSTANCE.getShowScoreboard())) ci.cancel();
	}

	@Inject(method = "extractTitle", at = @At("HEAD"), cancellable = true)
	private void keyframe$hideTitles(CallbackInfo ci) {
		if (Export.hides(KeyframeConfig.INSTANCE.getShowTitles())) ci.cancel();
	}

	@Inject(method = "extractOverlayMessage", at = @At("HEAD"), cancellable = true)
	private void keyframe$hideActionBar(CallbackInfo ci) {
		if (Export.hides(KeyframeConfig.INSTANCE.getShowActionBar())) ci.cancel();
	}

	@Inject(method = "extractHotbarAndDecorations", at = @At("HEAD"), cancellable = true)
	private void keyframe$hideHotbar(CallbackInfo ci) {
		if (Export.hides(KeyframeConfig.INSTANCE.getShowHotbar())) ci.cancel();
	}
	//?} else {
	/*@WrapWithCondition(
		method = "extractRenderState",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;render(I)V")
	)
	private boolean keyframe$hideChat(ChatComponent chat, int ticks) {
		return !Export.hides(KeyframeConfig.INSTANCE.getShowChat());
	}

	@Inject(method = "renderScoreboardObjective", at = @At("HEAD"), cancellable = true)
	private void keyframe$hideScoreboard(CallbackInfo ci) {
		if (Export.hides(KeyframeConfig.INSTANCE.getShowScoreboard())) ci.cancel();
	}

	@Inject(method = "renderBossBars", at = @At("HEAD"), cancellable = true)
	private void keyframe$hideBossBars(CallbackInfo ci) {
		if (Export.hides(KeyframeConfig.INSTANCE.getShowBossBars())) ci.cancel();
	}

	@ModifyExpressionValue(
		method = "extractRenderState",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/Gui;titleTime:I", opcode = Opcodes.GETFIELD, ordinal = 0)
	)
	private int keyframe$hideTitles(int titleTime) {
		return Export.hides(KeyframeConfig.INSTANCE.getShowTitles()) ? 0 : titleTime;
	}

	@ModifyExpressionValue(
		method = "extractRenderState",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/Gui;overlayMessageCooldown:I", opcode = Opcodes.GETFIELD, ordinal = 0)
	)
	private int keyframe$hideActionBar(int cooldown) {
		return Export.hides(KeyframeConfig.INSTANCE.getShowActionBar()) ? 0 : cooldown;
	}

	@Inject(method = {"renderHotbar", "renderStatusBars", "renderXpBar", "renderJumpBar", "extractSelectedItemName"}, at = @At("HEAD"), cancellable = true)
	private void keyframe$hideHotbar(CallbackInfo ci) {
		if (Export.hides(KeyframeConfig.INSTANCE.getShowHotbar())) ci.cancel();
	}
	*///?}
}
