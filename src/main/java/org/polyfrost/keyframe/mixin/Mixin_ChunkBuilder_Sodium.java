package org.polyfrost.keyframe.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.concurrent.atomic.AtomicInteger;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.executor.ChunkBuilder", remap = false)
abstract class Mixin_ChunkBuilder_Sodium {
	@Shadow
	@Final
	private AtomicInteger busyThreadCount;

	@ModifyReturnValue(method = "isBuildQueueEmpty", at = @At("RETURN"))
	private boolean keyframe$waitForRunningBuilds(boolean empty) {
		return empty && busyThreadCount.get() == 0;
	}
}
