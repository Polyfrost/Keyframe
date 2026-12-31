package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.polyfrost.keyframe.playback.LocalEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
abstract class Mixin_World_Events {
    @Inject(method = "doEvent(Lnet/minecraft/world/entity/player/Player;ILnet/minecraft/core/BlockPos;I)V", at = @At("HEAD"))
    private void keyframe$recordLevelEvent(Player source, int type, BlockPos pos, int data, CallbackInfo ci) {
        if (source != null && source.equals(Minecraft.getInstance().player)) LocalEvents.levelEvent(type, pos, data);
    }

    @Inject(method = "updateBlockMiningProgress", at = @At("HEAD"))
    private void keyframe$recordDestroyProgress(int breaker, BlockPos pos, int progress, CallbackInfo ci) {
        Player player = Minecraft.getInstance().player;
        if (player != null && breaker == player.getId()) LocalEvents.destroyProgress(pos, progress);
    }

    @Inject(method = "setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z", at = @At("RETURN"))
    private void keyframe$recordLocalBlock(BlockPos pos, BlockState state, int flags, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && (Object) this instanceof ClientLevel) LocalEvents.localBlock(pos, state, flags);
    }
}
*///?}
