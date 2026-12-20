package org.polyfrost.keyframe.mixin.ornithe;

import net.minecraft.client.gui.widget.ListWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.polyfrost.keyframe.playback.WidgetTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({TextFieldWidget.class, ListWidget.class})
abstract class Mixin_Widgets_ScreenState {
	@Inject(method = "<init>", at = @At("RETURN"))
	private void keyframe$track(CallbackInfo ci) {
		WidgetTracker.created(this);
	}
}
