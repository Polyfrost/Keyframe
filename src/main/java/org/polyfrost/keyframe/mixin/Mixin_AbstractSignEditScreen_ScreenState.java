package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.UUID;

@Mixin(AbstractSignEditScreen.class)
abstract class Mixin_AbstractSignEditScreen_ScreenState {
    @WrapOperation(
            method = "isValid",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/SignBlockEntity;playerIsTooFarAwayToEdit(Ljava/util/UUID;)Z")
    )
    private boolean keyframe$keepReplayedSign(SignBlockEntity sign, UUID player, Operation<Boolean> original) {
        return !Keyframe.INSTANCE.getActive() && original.call(sign, player);
    }
}
//?}
