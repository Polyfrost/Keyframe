package org.polyfrost.keyframe.mixin;

import org.polyfrost.keyframe.export.TerrainBuilds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
abstract class Mixin_RenderSectionManager_Sodium {
	@Inject(method = "createRebuildTask", at = @At("HEAD"))
	private void keyframe$countBuild(CallbackInfoReturnable<?> cir) {
		TerrainBuilds.schedule();
	}
}
