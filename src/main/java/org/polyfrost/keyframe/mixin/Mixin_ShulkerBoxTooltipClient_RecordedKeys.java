package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.polyfrost.keyframe.playback.RecordedKeys;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "com.misterpemodder.shulkerboxtooltip.ShulkerBoxTooltipClient", remap = false)
abstract class Mixin_ShulkerBoxTooltipClient_RecordedKeys {
	@WrapMethod(method = "updatePreviewKeys", require = 0)
	private static void keyframe$readRecordedKeys(Operation<Void> original) {
		boolean outer = RecordedKeys.INSTANCE.getReading();
		RecordedKeys.INSTANCE.setReading(true);
		try {
			original.call();
		} finally {
			RecordedKeys.INSTANCE.setReading(outer);
		}
	}
}
//?}
