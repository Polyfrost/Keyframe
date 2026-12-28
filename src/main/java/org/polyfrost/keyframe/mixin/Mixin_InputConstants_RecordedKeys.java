package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.InputConstants;
//? if >=1.21.11 <26.3
//import com.mojang.blaze3d.platform.Window;
import org.polyfrost.keyframe.playback.RecordedKeys;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(InputConstants.class)
abstract class Mixin_InputConstants_RecordedKeys {
	@ModifyReturnValue(method = "isKeyDown", at = @At("RETURN"))
	//? if >=26.3 {
	private static boolean keyframe$recordedKey(boolean down, int key) {
	//?} elif >=1.21.11 {
	/*private static boolean keyframe$recordedKey(boolean down, Window window, int key) {
	*///?} else
	/*private static boolean keyframe$recordedKey(boolean down, long window, int key) {*/
		return RecordedKeys.INSTANCE.isDown(key, down);
	}
}
//?}
