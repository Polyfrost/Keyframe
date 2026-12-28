package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.keyframe.playback.RecordedKeys;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Screen.class)
abstract class Mixin_Screen_RecordedKeys {
	@ModifyReturnValue(method = "hasShiftDown", at = @At("RETURN"))
	private static boolean keyframe$recordedShift(boolean down) {
		return RecordedKeys.INSTANCE.anyDown(RecordedKeys.SHIFT, down);
	}

	@ModifyReturnValue(method = "hasControlDown", at = @At("RETURN"))
	private static boolean keyframe$recordedControl(boolean down) {
		return RecordedKeys.INSTANCE.anyDown(Minecraft.IS_MAC ? RecordedKeys.SUPER : RecordedKeys.CONTROL, down);
	}

	@ModifyReturnValue(method = "isAltDown", at = @At("RETURN"))
	private static boolean keyframe$recordedAlt(boolean down) {
		return RecordedKeys.INSTANCE.anyDown(RecordedKeys.ALT, down);
	}
}
*///?}
