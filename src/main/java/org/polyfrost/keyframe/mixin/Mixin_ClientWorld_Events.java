package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import org.polyfrost.keyframe.playback.LocalEvents;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ClientLevel.class)
abstract class Mixin_ClientWorld_Events {
    @WrapMethod(method = "setBlockStateFromPacket")
    private boolean keyframe$markPacket(BlockPos pos, BlockState state, Operation<Boolean> original) {
        return LocalEvents.serverBlock(pos, state) && LocalEvents.asPacket(() -> original.call(pos, state));
    }
}
*///?}
