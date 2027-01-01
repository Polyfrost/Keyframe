package org.polyfrost.keyframe.mixin;

import net.minecraft.client.gui.screens.ConnectScreen;
//? if 1.8.9 {
/*import org.polyfrost.keyframe.editor.Editor;
import org.polyfrost.keyframe.editor.EditorExport;
*///?}
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConnectScreen.class)
abstract class Mixin_ConnectScreen_Core {
	//? if >1.8.9 {
	@Inject(method = "startConnecting", at = @At("HEAD"), cancellable = true, order = 1100)
	private static void keyframe$gateConnect(CallbackInfo ci) {
		if (Keyframe.INSTANCE.getActive()) ci.cancel();
	}
	//?} else {
	/*@Inject(method = "connect", at = @At("HEAD"))
	private void keyframe$endReplay(String address, int port, CallbackInfo ci) {
		EditorExport.INSTANCE.drop();
		Editor.INSTANCE.stepAside();
		Keyframe.INSTANCE.stop((ConnectScreen) (Object) this);
	}
	*///?}
}
