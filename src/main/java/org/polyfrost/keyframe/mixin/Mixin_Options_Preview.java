package org.polyfrost.keyframe.mixin;

//? if >=1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Options.class)
abstract class Mixin_Options_Preview {
	@Unique
	private static final OptionInstance<Double> keyframe$noChunkFade = new OptionInstance<>(
		"options.chunkFade", OptionInstance.noTooltip(), (caption, value) -> Component.empty(), OptionInstance.UnitDouble.INSTANCE, 0.0, value -> {}
	);

	@ModifyReturnValue(method = "chunkSectionFadeInTime", at = @At("RETURN"))
	private OptionInstance<Double> keyframe$showChunksAtOnce(OptionInstance<Double> fade) {
		return Keyframe.INSTANCE.getPreviewing() ? keyframe$noChunkFade : fade;
	}
}
//?}
