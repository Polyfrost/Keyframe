package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.polyfrost.keyframe.editor.CameraPose;
import org.polyfrost.keyframe.export.AudioCapture;
import org.polyfrost.keyframe.playback.FreeCamera;
import org.polyfrost.keyframe.playback.LocalEvents;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import paulscode.sound.SoundSystem;

@Mixin(SoundEngine.class)
abstract class Mixin_SoundEngine_Events {
	@Inject(method = "tick", at = @At("TAIL"))
	private void keyframe$drainLoopback(CallbackInfo ci) {
		AudioCapture.tick();
		LocalEvents.holdStopped();
	}

	@WrapOperation(
		method = "tick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundEngine$System;playing(Ljava/lang/String;)Z")
	)
	private boolean keyframe$keepPausedChannel(@Coerce SoundSystem system, String channel, Operation<Boolean> original) {
		return original.call(system, channel) || LocalEvents.keepsChannel(channel);
	}

	@ModifyExpressionValue(
		method = "play",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/sounds/SoundEngine;started:Z", opcode = Opcodes.GETFIELD)
	)
	private boolean keyframe$muteDoubledUi(boolean started, SoundInstance instance) {
		return started && !LocalEvents.mutes(instance);
	}

	@WrapOperation(
		method = "update",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundEngine$System;setListenerPosition(FFF)V")
	)
	private void keyframe$hearAtFreeCamera(@Coerce SoundSystem system, float x, float y, float z, Operation<Void> original) {
		CameraPose pose = FreeCamera.INSTANCE.getCurrent();
		if (pose == null) original.call(system, x, y, z);
		else original.call(system, (float) pose.getX(), (float) pose.getY(), (float) pose.getZ());
	}

	@WrapOperation(
		method = "update",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundEngine$System;setListenerOrientation(FFFFFF)V")
	)
	private void keyframe$faceFreeCamera(@Coerce SoundSystem system, float lookX, float lookY, float lookZ, float upX, float upY, float upZ, Operation<Void> original) {
		CameraPose pose = FreeCamera.INSTANCE.getCurrent();
		if (pose == null) {
			original.call(system, lookX, lookY, lookZ, upX, upY, upZ);
			return;
		}
		float[] facing = pose.listenerOrientation();
		original.call(system, facing[0], facing[1], facing[2], facing[3], facing[4], facing[5]);
	}
}
*///?}
