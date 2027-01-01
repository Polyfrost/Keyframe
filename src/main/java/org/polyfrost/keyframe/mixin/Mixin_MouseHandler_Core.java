package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Overlay;
import org.jspecify.annotations.Nullable;
import org.polyfrost.keyframe.editor.Editor;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if <26.3 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.polyfrost.keyframe.compat.CursorLock;
import org.polyfrost.keyframe.playback.FreeCamera;
*///?}

@Mixin(MouseHandler.class)
abstract class Mixin_MouseHandler_Core {
	@Inject(method = "grabMouse", at = @At("HEAD"), cancellable = true, order = 1100)
	private void keyframe$gateGrab(CallbackInfo ci) {
		if (Keyframe.INSTANCE.getActive()) ci.cancel();
	}

	// The game drops clicks while resources reload, and a timeline drag would never see its release
	@ModifyExpressionValue(
		method = "onButton",
		//? if >=26.2 {
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;overlay()Lnet/minecraft/client/gui/screens/Overlay;", ordinal = 0)
		//?} else
		/*at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getOverlay()Lnet/minecraft/client/gui/screens/Overlay;", ordinal = 0)*/
	)
	private @Nullable Overlay keyframe$finishScrub(@Nullable Overlay overlay) {
		return Editor.INSTANCE.getScrubbing() ? null : overlay;
	}

	//? if <26.3 {
	/*@Inject(method = {"onMove", "onButton", "onScroll", "onDrop"}, at = @At("HEAD"), cancellable = true)
	private void keyframe$gateInput(CallbackInfo ci) {
		if (Keyframe.INSTANCE.getBlocksInput()) ci.cancel();
	}

	@WrapMethod(method = "onMove")
	private void keyframe$steerFreeCamera(long window, double x, double y, Operation<Void> original) {
		if (!FreeCamera.INSTANCE.getSteering()) {
			original.call(window, x, y);
		} else {
			CursorLock.INSTANCE.moved(window, x, y, original);
		}
	}
	*///?}
}
//?}
