package org.polyfrost.keyframe.mixin;

import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;
import org.polyfrost.keyframe.playback.CapturedChunk;
import org.polyfrost.keyframe.playback.ChunkCapture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelChunk.class)
abstract class Mixin_LevelChunk_Checkpoint implements CapturedChunk {
	@Unique
	private @Nullable ChunkCapture keyframe$capture;

	@Override
	public @Nullable ChunkCapture keyframe$getCapture() {
		return keyframe$capture;
	}

	@Override
	public void keyframe$setCapture(@Nullable ChunkCapture capture) {
		keyframe$capture = capture;
	}

	// The game does not mark a chunk as changed when it is loaded from a packet.
	//? if >1.8.9 {
	@Inject(method = {"replaceWithPacketData", "replaceBiomes"}, at = @At("HEAD"))
	//?} else
	//@Inject(method = "update", at = @At("HEAD"))
	private void keyframe$forgetCapture(CallbackInfo ci) {
		keyframe$capture = null;
	}
}
