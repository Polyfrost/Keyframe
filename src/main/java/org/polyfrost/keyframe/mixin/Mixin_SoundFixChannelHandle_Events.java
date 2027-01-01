package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import java.util.function.Consumer;
import org.polyfrost.keyframe.playback.PausableChannel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "io.github.moehreag.soundfix.sounds.ChannelAccess$ChannelHandle", remap = false)
abstract class Mixin_SoundFixChannelHandle_Events implements PausableChannel {
	@Shadow
	public abstract void execute(Consumer<PausableChannel> action);

	@Override
	public void keyframe$pause() {
		this.execute(PausableChannel::keyframe$pause);
	}
}
*///?}
