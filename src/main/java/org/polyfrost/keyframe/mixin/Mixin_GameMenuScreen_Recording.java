package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import org.polyfrost.keyframe.editor.EditorScreenKt;
import org.polyfrost.keyframe.playback.Keyframe;
import org.polyfrost.keyframe.recording.Recorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
abstract class Mixin_GameMenuScreen_Recording extends Screen {
    @Unique
    private static final int RECORD_BUTTON = 0x4B47;

    @Unique
    private static final int PAUSE_BUTTON = 0x4B48;

    @Unique
    private static final int CANCEL_BUTTON = 0x4B49;

    @Unique
    private static boolean keyframe$recording() {
        return Keyframe.INSTANCE.getActive() || Recorder.INSTANCE.getRecording();
    }

    @Unique
    private static boolean keyframe$paused() {
        return !Keyframe.INSTANCE.getActive() && Recorder.INSTANCE.getPaused();
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void keyframe$addRecordButton(CallbackInfo ci) {
        if (!Recorder.INSTANCE.getWriting() && !Keyframe.INSTANCE.getActive()) return;
        this.buttons.add(new Button(RECORD_BUTTON, this.width / 2 + 104, this.height / 4 + 32, 20, 20, keyframe$recording() ? "■" : "§c●"));
        if (!keyframe$recording()) return;
        this.buttons.add(new Button(PAUSE_BUTTON, this.width / 2 + 128, this.height / 4 + 32, 20, 20, keyframe$paused() ? "▶" : "||"));
        this.buttons.add(new Button(CANCEL_BUTTON, this.width / 2 + 152, this.height / 4 + 32, 20, 20, "✕"));
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void keyframe$renderRecordTooltip(int mouseX, int mouseY, float tickDelta, CallbackInfo ci) {
        for (Button button : this.buttons) {
            if (!button.isHovered()) continue;
            if (button.id == RECORD_BUTTON) this.renderTooltip(button.message.equals("■") ? "Stop Recording" : "Start Recording", mouseX, mouseY);
            if (button.id == PAUSE_BUTTON) this.renderTooltip(button.message.equals("▶") ? "Resume Recording" : "Pause Recording", mouseX, mouseY);
            if (button.id == CANCEL_BUTTON) this.renderTooltip("Cancel Recording", mouseX, mouseY);
        }
    }

    @Inject(method = "buttonClicked", at = @At("HEAD"))
    private void keyframe$toggleRecording(Button button, CallbackInfo ci) {
        if (button.id != RECORD_BUTTON && button.id != PAUSE_BUTTON && button.id != CANCEL_BUTTON) return;
        this.minecraft.setScreen(null);
        if (button.id == RECORD_BUTTON && Recorder.INSTANCE.getRecording()) EditorScreenKt.stopRecordingAndName();
        else if (button.id == RECORD_BUTTON) Recorder.INSTANCE.toggle();
        else if (button.id == PAUSE_BUTTON) Recorder.INSTANCE.togglePause();
        else Recorder.INSTANCE.cancel();
    }
}
*///?}
