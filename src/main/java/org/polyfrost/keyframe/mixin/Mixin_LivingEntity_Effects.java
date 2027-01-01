package org.polyfrost.keyframe.mixin;

//? if >=1.21.11 {
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
//?} else {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
*///?}
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class Mixin_LivingEntity_Effects {
	//? if >=1.21.11 {
	@WrapWithCondition(method = "tickEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffectInstance;tickClient()V"))
	private boolean keyframe$ageWithReplay(MobEffectInstance effect) {
		return !((Object) this instanceof LocalPlayer) || Keyframe.INSTANCE.getAgesEffects();
	}
	//?} elif >=1.21.1 {
	/*@WrapOperation(method = "tickEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffectInstance;tick(Lnet/minecraft/world/entity/LivingEntity;Ljava/lang/Runnable;)Z"))
	private boolean keyframe$ageWithReplay(MobEffectInstance effect, LivingEntity entity, Runnable onUpdate, Operation<Boolean> original) {
		return (!(entity instanceof LocalPlayer) || Keyframe.INSTANCE.getAgesEffects()) && original.call(effect, entity, onUpdate);
	}
	*///?} else {
	/*@WrapOperation(method = "tickStatusEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffectInstance;tick(Lnet/minecraft/world/entity/LivingEntity;)Z"))
	private boolean keyframe$ageWithReplay(MobEffectInstance effect, LivingEntity entity, Operation<Boolean> original) {
		return (!(entity instanceof LocalPlayer) || Keyframe.INSTANCE.getAgesEffects()) && original.call(effect, entity);
	}
	*///?}
}
