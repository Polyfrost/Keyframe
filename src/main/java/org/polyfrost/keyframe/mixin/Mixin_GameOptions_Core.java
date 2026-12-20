package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Options;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Options.class)
abstract class Mixin_GameOptions_Core {
	@WrapMethod(method = "save")
	private void keyframe$gateSave(Operation<Void> original) {
		if (!Keyframe.INSTANCE.deferOptionsSave()) {
			original.call();
		}
	}
}
*///?}
