package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import java.util.concurrent.atomic.AtomicReferenceArray;
import net.minecraft.world.level.chunk.LevelChunk;
import org.polyfrost.keyframe.playback.WorldCapture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.multiplayer.ClientChunkCache$Storage")
abstract class Mixin_ClientChunkCacheStorage_Checkpoint {
	@Shadow
	@Final
	AtomicReferenceArray<LevelChunk> chunks;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void keyframe$track(CallbackInfo ci) {
		WorldCapture.INSTANCE.setChunks(chunks);
	}
}
//?}
