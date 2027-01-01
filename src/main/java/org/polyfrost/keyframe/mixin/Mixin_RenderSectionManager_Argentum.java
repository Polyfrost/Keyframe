package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import org.polyfrost.keyframe.export.TerrainBuilds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.rdh.argentum.impl.render.terrain.ArgentumRenderSectionManager", remap = false)
abstract class Mixin_RenderSectionManager_Argentum {
	@Inject(method = "createRebuildTask", at = @At("HEAD"))
	private void keyframe$countBuild(CallbackInfoReturnable<?> cir) {
		TerrainBuilds.schedule();
	}
}
*///?}
