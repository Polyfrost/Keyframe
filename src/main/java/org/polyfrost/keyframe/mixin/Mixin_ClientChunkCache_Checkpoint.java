package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LightLayer;
import org.polyfrost.keyframe.playback.WorldCapture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientChunkCache.class)
abstract class Mixin_ClientChunkCache_Checkpoint {
	@Inject(method = "onLightUpdate", at = @At("HEAD"))
	private void keyframe$forgetCapture(LightLayer layer, SectionPos pos, CallbackInfo ci) {
		WorldCapture.forget((ClientChunkCache) (Object) this, pos.x(), pos.z());
	}
}
//?}
