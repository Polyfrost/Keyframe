package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.DeltaTracker;
//? if >=26.2 {
import net.minecraft.client.gui.Gui;
//?} else
/*import net.minecraft.client.renderer.GameRenderer;*/
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.keyframe.playback.CursorSample;
import org.polyfrost.keyframe.playback.Keyframe;
import org.polyfrost.keyframe.playback.RecordedKeys;
import org.polyfrost.keyframe.recording.Recorder;
import org.polyfrost.keyframe.playback.ScreenReplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=26.2 {
@Mixin(Gui.class)
//?} else
/*@Mixin(GameRenderer.class)*/
abstract class Mixin_Gui_Cursor {
	//? if >=26.2 {
	@Inject(method = "setScreen", at = @At("RETURN"))
	private void keyframe$writeScreen(CallbackInfo ci) {
		Recorder.INSTANCE.writeScreen();
	}
	//?}

	//? if >=26.4 {
	@WrapOperation(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;update(Lnet/minecraft/client/DeltaTracker;)V"))
	private void keyframe$inline$updateWithRecordedKeys(Screen screen, DeltaTracker deltaTracker, Operation<Void> original) {
		RecordedKeys.INSTANCE.setReading(Keyframe.INSTANCE.getActive() && !Keyframe.INSTANCE.getPreviewing());
		try {
			original.call(screen, deltaTracker);
		} finally {
			RecordedKeys.INSTANCE.setReading(false);
		}
	}
	//?}

	@WrapOperation(
		//? if >=26.2 {
		method = "extractRenderState(Lnet/minecraft/client/DeltaTracker;ZZ)V",
		//?} else
		/*method = "extractGui(Lnet/minecraft/client/DeltaTracker;ZZ)V",*/
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
	)
	//? if >=26.4 {
	private void keyframe$replayCursor(Screen screen, GuiGraphicsExtractor graphics, Operation<Void> original, DeltaTracker deltaTracker) {
	//?} else
	//private void keyframe$replayCursor(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, Operation<Void> original, DeltaTracker deltaTracker) {
		Recorder.INSTANCE.writeCursor(deltaTracker);
		CursorSample cursor = ScreenReplay.INSTANCE.cursor(deltaTracker, graphics);
		if (cursor == null) {
			ScreenReplay.INSTANCE.extractPreview(graphics, deltaTracker);
			ScreenReplay.INSTANCE.extractPreviewDebugOverlay(graphics);
			ScreenReplay.INSTANCE.extractPreviewToasts(graphics);
			//? if >=26.4 {
			original.call(screen, graphics);
			//?} else
			//original.call(screen, graphics, mouseX, mouseY, delta);
		} else {
			ScreenReplay.INSTANCE.aim(screen, graphics, cursor);
			RecordedKeys.INSTANCE.setReading(true);
			try {
				//? if >=26.4 {
				ScreenReplay.INSTANCE.withMouse(graphics, cursor.getMouseX(), cursor.getMouseY(), () -> original.call(screen, graphics));
				//?} else
				//original.call(screen, graphics, cursor.getMouseX(), cursor.getMouseY(), delta);
			} catch (RuntimeException e) {
				ScreenReplay.INSTANCE.drop(e);
			} finally {
				RecordedKeys.INSTANCE.setReading(false);
			}
			ScreenReplay.INSTANCE.drawCursor(graphics, cursor);
		}
	}
}
//?}
