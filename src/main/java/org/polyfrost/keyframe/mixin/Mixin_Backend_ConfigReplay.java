package org.polyfrost.keyframe.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.polyfrost.keyframe.playback.ConfigReplay;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.config.v1.backend.Backend;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = Backend.class, remap = false)
abstract class Mixin_Backend_ConfigReplay {
	@WrapMethod(method = "save(Lorg/polyfrost/oneconfig/api/config/v1/Tree;)Z")
	private boolean keyframe$saveLiveValues(Tree tree, Operation<Boolean> original) {
		return ConfigReplay.save(tree, () -> original.call(tree));
	}
}
