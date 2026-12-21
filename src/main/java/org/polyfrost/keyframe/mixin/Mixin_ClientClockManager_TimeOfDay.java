package org.polyfrost.keyframe.mixin;

//? if >=26.1 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.ClientClockManager;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(/*? if >=26.3 {*/ClientClockManager.ClientClockInstance.class/*?} else {*//*ClientClockManager.class*//*?}*/)
abstract class Mixin_ClientClockManager_TimeOfDay {
	//? if >=26.3 {
	@ModifyReturnValue(method = "totalTicks", at = @At("RETURN"))
	//?} else
	/*@ModifyReturnValue(method = "getTotalTicks", at = @At("RETURN"))*/
	private long keyframe$overrideTimeOfDay(long ticks) {
		return Keyframe.INSTANCE.dayTime(ticks);
	}

	//? if >=26.3 {
	@ModifyReturnValue(method = "partialTick", at = @At("RETURN"))
	private float keyframe$holdTimeOfDay(float partialTick) {
		return Keyframe.INSTANCE.getTimeOfDay() == null ? partialTick : 0f;
	}
	//?}
}
//?}
