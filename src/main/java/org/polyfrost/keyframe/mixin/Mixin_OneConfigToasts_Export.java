package org.polyfrost.keyframe.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.polyfrost.keyframe.export.Export;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.polyfrost.oneconfig.internal.ui.compose.OneConfigComposeHooks$Toasts", remap = false)
abstract class Mixin_OneConfigToasts_Export {
    @ModifyReturnValue(method = "getVisible", at = @At("RETURN"), require = 0)
    private boolean keyframe$hideToasts(boolean visible) {
        return visible && !Export.getActive();
    }
}
