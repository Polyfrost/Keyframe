package org.polyfrost.keyframe.mixin;

//? if >=26.2 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.screens.PauseScreen;
import org.polyfrost.keyframe.playback.ScreenReplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PauseScreen.class)
abstract class Mixin_PauseScreen_Editor {
	@ModifyReturnValue(method = "isTopmostScreen", at = @At("RETURN"))
	private boolean keyframe$blurInPreview(boolean topmost) {
		return topmost || ScreenReplay.INSTANCE.getExtractingPreview();
	}
}
//?}
