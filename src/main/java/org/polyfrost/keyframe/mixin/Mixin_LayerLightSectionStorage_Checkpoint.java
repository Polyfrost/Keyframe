package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import org.polyfrost.keyframe.playback.WorldCapture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LayerLightSectionStorage.class)
abstract class Mixin_LayerLightSectionStorage_Checkpoint {
	@Shadow
	@Final
	protected LightChunkGetter chunkSource;

	// The game does not call onLightUpdate for light from a packet or for a section that loses its light.
	@Inject(method = {"queueSectionData", "removeSection"}, at = @At("HEAD"))
	private void keyframe$forgetCapture(CallbackInfo ci, @Local(argsOnly = true) long section) {
		if (chunkSource instanceof ClientChunkCache chunks) WorldCapture.forget(chunks, SectionPos.x(section), SectionPos.z(section));
	}
}
//?}
