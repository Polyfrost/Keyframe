package org.polyfrost.keyframe.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.polyfrost.keyframe.playback.ConfigReplay;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = Property.class, remap = false)
abstract class Mixin_Property_ConfigReplay {
    @WrapMethod(method = "setReferential")
    private boolean keyframe$record(Object value, Operation<Boolean> original) {
        return ConfigReplay.record((Property<?>) (Object) this, () -> original.call(value));
    }
}
