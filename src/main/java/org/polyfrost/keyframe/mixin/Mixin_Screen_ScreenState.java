package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.keyframe.playback.ScreenWidgets;
import org.polyfrost.keyframe.playback.WidgetTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Screen.class)
abstract class Mixin_Screen_ScreenState implements ScreenWidgets {
    @Unique
    private final List<Object> keyframe$widgets = new ArrayList<>();

    @Override
    public List<Object> keyframe$getWidgets() {
        return keyframe$widgets;
    }

    @WrapMethod(method = "init(Lnet/minecraft/client/Minecraft;II)V")
    private void keyframe$trackWidgets(Minecraft minecraft, int width, int height, Operation<Void> original) {
        WidgetTracker.init((Screen) (Object) this, () -> original.call(minecraft, width, height));
    }
}
*///?}
