package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.DeltaTracker;
//? if >=26.2 {
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.Screen;
//?} else {
/*import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GameRenderer;
*///?}
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=1.21.11 {
import net.minecraft.client.gui.components.toasts.ToastManager;
//?} else
/*import net.minecraft.client.gui.components.toasts.ToastComponent;*/
import org.polyfrost.keyframe.export.Export;
import org.polyfrost.keyframe.playback.Keyframe;
import org.polyfrost.keyframe.playback.ScreenReplay;
import org.polyfrost.keyframe.export.PreviewFrame;
import org.polyfrost.keyframe.editor.TitleOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if <1.21.11
/*import org.polyfrost.keyframe.export.PreviewTexture;*/
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=26.2 {
@Mixin(Gui.class)
//?} else
/*@Mixin(GameRenderer.class)*/
abstract class Mixin_Gui_Editor {
    //? if >=26.2 {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true, order = 900)
    private void keyframe$gateScreen(Screen screen, CallbackInfo ci) {
        if (!Keyframe.INSTANCE.allowsScreen(screen)) ci.cancel();
    }

    //?}
    //? if >=26.2 {
    // OneConfig's prepareHud runs at this call and reads the hidden flag, so this has to run first
    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/DeltaTracker;ZZ)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"),
            order = 900
    )
    private void keyframe$hideHud(CallbackInfo ci) {
        Export.hideHud();
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/DeltaTracker;ZZ)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", shift = At.Shift.AFTER)
    )
    private void keyframe$restoreHud(CallbackInfo ci) {
        Export.restoreHud();
    }

    @WrapOperation(
            method = "extractRenderState(Lnet/minecraft/client/DeltaTracker;ZZ)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
    )
    //? if >=26.4 {
    private void keyframe$fitHud(Hud hud, GuiGraphicsExtractor graphics, Operation<Void> original) {
        PreviewFrame.INSTANCE.fitGui(graphics, () -> {
            if (Export.renderHud()) original.call(hud, graphics);
    //?} else {
    /*private void keyframe$fitHud(Hud hud, GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, Operation<Void> original) {
        PreviewFrame.INSTANCE.fitGui(graphics, () -> {
    if (Export.renderHud()) original.call(hud, graphics, deltaTracker);
    *///?}
            TitleOverlay.extract(graphics);
        });
    }
    //?} else {
    /*// OneConfig's prepareHud runs at this call and reads the hidden flag, so this has to run first
    @Inject(
        method = "extractGui(Lnet/minecraft/client/DeltaTracker;ZZ)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"),
        order = 900
    )
    private void keyframe$hideHud(CallbackInfo ci) {
        Export.hideHud();
    }

    @Inject(
        method = "extractGui(Lnet/minecraft/client/DeltaTracker;ZZ)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", shift = At.Shift.AFTER)
    )
    private void keyframe$restoreHud(CallbackInfo ci) {
        Export.restoreHud();
    }

    @WrapOperation(
        method = "extractGui(Lnet/minecraft/client/DeltaTracker;ZZ)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V")
    )
    private void keyframe$fitHud(Gui gui, GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, Operation<Void> original) {
        PreviewFrame.INSTANCE.fitGui(graphics, () -> {
            if (Export.renderHud()) original.call(gui, graphics, deltaTracker);
            TitleOverlay.extract(graphics);
        });
    }
    *///?}

    //? if >=26.2 {
    @WrapOperation(
            method = "extractRenderState(Lnet/minecraft/client/DeltaTracker;ZZ)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/ToastManager;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
    )
    private void keyframe$fitToasts(ToastManager toasts, GuiGraphicsExtractor graphics, Operation<Void> original) {
    //?} elif >=26.1 {
    /*@WrapOperation(
    method = "extractGui(Lnet/minecraft/client/DeltaTracker;ZZ)V",
    at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/ToastManager;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
    )
    private void keyframe$fitToasts(ToastManager toasts, GuiGraphicsExtractor graphics, Operation<Void> original) {
    *///?} elif >=1.21.11 {
    /*@WrapOperation(
    method = "extractGui(Lnet/minecraft/client/DeltaTracker;ZZ)V",
    at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/ToastManager;render(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
    )
    private void keyframe$fitToasts(ToastManager toasts, GuiGraphicsExtractor graphics, Operation<Void> original) {
    *///?} else {
    /*@WrapOperation(
    method = "extractGui(Lnet/minecraft/client/DeltaTracker;ZZ)V",
    at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/ToastComponent;render(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
    )
    private void keyframe$fitToasts(ToastComponent toasts, GuiGraphicsExtractor graphics, Operation<Void> original) {
    *///?}
        if (ScreenReplay.INSTANCE.getExtractedPreviewToasts()) {
            ScreenReplay.INSTANCE.setExtractedPreviewToasts(false);
            return;
        }
        PreviewFrame.INSTANCE.fitGui(graphics, () -> {
            if (Export.renderHud()) original.call(toasts, graphics);
        });
    }

    //? if <1.21.11 {
    /*@Inject(
        method = "render(Lnet/minecraft/client/DeltaTracker;Z)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V", shift = At.Shift.AFTER)
    )
    private void keyframe$captureRecordingThumbnail(CallbackInfo ci) {
        PreviewTexture.captureRecording();
    }
    *///?}
}
//?}
