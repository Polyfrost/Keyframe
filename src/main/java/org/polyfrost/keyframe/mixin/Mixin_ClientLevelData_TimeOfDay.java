package org.polyfrost.keyframe.mixin;

//? if >1.8.9 <26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.multiplayer.ClientLevel;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientLevel.ClientLevelData.class)
abstract class Mixin_ClientLevelData_TimeOfDay {
	@ModifyReturnValue(method = "getDayTime", at = @At("RETURN"))
	private long keyframe$overrideTimeOfDay(long time) {
		return Keyframe.INSTANCE.dayTime(time);
	}
}
*///?}
