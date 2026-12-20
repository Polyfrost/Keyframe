package org.polyfrost.keyframe.mixin.ornithe;

import com.google.common.util.concurrent.ListenableFuture;
import net.minecraft.client.resource.pack.ResourcePacks;
import org.polyfrost.keyframe.recording.ServerPacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;
import java.util.Map;
import java.util.UUID;

@Mixin(ResourcePacks.class)
abstract class Mixin_ResourcePacks_Recording {
	private static final UUID KEYFRAME$SERVER_PACK = new UUID(0, 0);

	@Inject(method = "applyServerPack", at = @At("HEAD"))
	private void keyframe$savePack(File file, CallbackInfoReturnable<ListenableFuture<Object>> cir) {
		ServerPacks.record(Map.of(KEYFRAME$SERVER_PACK, file.toPath()));
	}

	@Inject(method = "removeServerPack", at = @At("HEAD"))
	private void keyframe$clearPack(CallbackInfo ci) {
		ServerPacks.record(Map.of());
	}
}
