package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.screen.game.inventory.EnchantingTableScreen;
import org.polyfrost.keyframe.export.PreviewFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantingTableScreen.class)
abstract class Mixin_EnchantingTableScreen_Editor {
    @WrapOperation(method = "renderMenuBackground", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/GlStateManager;viewport(IIII)V"))
    private void keyframe$fitPreviewViewport(int x, int y, int width, int height, Operation<Void> original) {
        if (PreviewFrame.getGuiWidth() == 0) original.call(x, y, width, height);
        else PreviewFrame.viewport(x, y, width, height);
    }
}
*///?}
