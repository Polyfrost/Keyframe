package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.screen.menu.StatsScreen;
import org.polyfrost.keyframe.playback.WidgetTracker;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(StatsScreen.class)
abstract class Mixin_StatsScreen_ScreenState {
    @WrapMethod(method = "onStatsReady")
    private void keyframe$trackWidgets(Operation<Void> original) {
        WidgetTracker.init((StatsScreen) (Object) this, original::call);
    }
}
*///?}
