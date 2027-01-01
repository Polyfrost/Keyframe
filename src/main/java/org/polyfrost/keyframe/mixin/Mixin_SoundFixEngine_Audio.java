package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.Map;
import net.minecraft.client.resources.sounds.SoundInstance;
import org.polyfrost.keyframe.export.AudioCapture;
import org.polyfrost.keyframe.playback.LocalEvents;
import org.polyfrost.keyframe.playback.PausableChannel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "io.github.moehreag.soundfix.sounds.SoundEngine", remap = false)
abstract class Mixin_SoundFixEngine_Audio {
	@Shadow
	@Final
	private Map<SoundInstance, PausableChannel> instanceToChannel;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void keyframe$shareChannels(CallbackInfo ci) {
		LocalEvents.setSoundFixChannels(this.instanceToChannel);
	}

	@Inject(method = "play", at = @At("HEAD"), cancellable = true)
	private void keyframe$mute(SoundInstance instance, CallbackInfo ci) {
		if (LocalEvents.mutes(instance)) ci.cancel();
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void keyframe$drainLoopback(boolean paused, CallbackInfo ci) {
		AudioCapture.tick();
		LocalEvents.holdStopped();
	}

	@ModifyReturnValue(method = "shouldChangeDevice", at = @At("RETURN"))
	private boolean keyframe$holdLoopback(boolean change) {
		return change && !AudioCapture.getArmed();
	}
}
*///?}
