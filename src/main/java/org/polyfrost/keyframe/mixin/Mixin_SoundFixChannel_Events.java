package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import org.polyfrost.keyframe.playback.PausableChannel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "io.github.moehreag.soundfix.b3d_audio.Channel", remap = false)
abstract class Mixin_SoundFixChannel_Events implements PausableChannel {
	@Shadow
	public abstract void pause();

	@Override
	public void keyframe$pause() {
		this.pause();
	}
}
*///?}
