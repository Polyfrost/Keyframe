package org.polyfrost.keyframe.mixin;

//? if >=1.21.1 <26.3 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.polyfrost.keyframe.playback.LocalEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MultiPlayerGameMode.class)
abstract class Mixin_MultiPlayerGameMode_Audio {
	@WrapOperation(method = "continueDestroyBlock", at = @At(value = "NEW", target = "net/minecraft/client/resources/sounds/SimpleSoundInstance"))
	private SimpleSoundInstance keyframe$recordHitSound(SoundEvent sound, SoundSource source, float volume, float pitch, RandomSource random, BlockPos pos, Operation<SimpleSoundInstance> original) {
		long seed = random.nextLong();
		random.setSeed(seed);
		LocalEvents.sound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, source, volume, pitch, seed);
		return original.call(sound, source, volume, pitch, random, pos);
	}
}
*///?}
