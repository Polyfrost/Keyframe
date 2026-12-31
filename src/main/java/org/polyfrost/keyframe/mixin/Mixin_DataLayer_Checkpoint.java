package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import net.minecraft.world.level.chunk.DataLayer;
import org.polyfrost.keyframe.playback.CapturedLight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DataLayer.class)
abstract class Mixin_DataLayer_Checkpoint implements CapturedLight {
	@Unique
	private boolean keyframe$changed;

	@Override
	public boolean keyframe$getChanged() {
		return keyframe$changed;
	}

	@Override
	public void keyframe$setChanged(boolean changed) {
		keyframe$changed = changed;
	}

	// Starlight writes light without marking the chunk as changed.
	@Inject(method = "set(II)V", at = @At("HEAD"))
	private void keyframe$markChanged(CallbackInfo ci) {
		keyframe$changed = true;
	}
}
*///?}
