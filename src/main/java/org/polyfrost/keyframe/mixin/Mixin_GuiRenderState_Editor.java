package org.polyfrost.keyframe.mixin;

//? if >=1.21.11 {
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.polyfrost.keyframe.playback.PreviewBlur;
import org.polyfrost.keyframe.playback.PreviewBlurKt;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(GuiRenderState.class)
abstract class Mixin_GuiRenderState_Editor implements PreviewBlur {
	@Shadow @Final private List<Object> strata;
	@Shadow private int firstStratumAfterBlur;

	@Unique private int keyframe$previewBlur = -1;

	@Override
	public void keyframe$blurBeforeThisStratum() {
		this.keyframe$previewBlur = this.strata.size() - 1;
	}

	@Override
	public void keyframe$collect(Runnable collect, Runnable split) {
		int blur = this.keyframe$previewBlur;
		int end = this.firstStratumAfterBlur;
		if (blur < 0 || blur > end) {
			collect.run();
			return;
		}
		try {
			this.firstStratumAfterBlur = blur;
			collect.run();
			split.run();
			this.firstStratumAfterBlur = end - blur;
			PreviewBlurKt.withoutFirst(this.strata, blur, collect);
		} finally {
			this.firstStratumAfterBlur = end;
		}
	}

	@Inject(method = "reset", at = @At("RETURN"))
	private void keyframe$resetPreviewBlur(CallbackInfo ci) {
		this.keyframe$previewBlur = -1;
	}
}
//?}
