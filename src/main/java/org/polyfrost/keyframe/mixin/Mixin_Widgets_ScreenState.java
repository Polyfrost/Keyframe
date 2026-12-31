package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.widget.ListWidget;
import net.minecraft.client.gui.components.EditBox;
import org.polyfrost.keyframe.playback.WidgetTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EditBox.class, ListWidget.class, Button.class})
abstract class Mixin_Widgets_ScreenState {
    // a bare name would only match the first constructor
    @Inject(method = "<init>*", at = @At("RETURN"))
    private void keyframe$track(CallbackInfo ci) {
        WidgetTracker.created(this);
    }
}
*///?}
