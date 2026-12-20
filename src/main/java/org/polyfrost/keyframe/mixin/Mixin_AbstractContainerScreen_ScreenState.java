package org.polyfrost.keyframe.mixin;

import java.util.Set;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface Mixin_AbstractContainerScreen_ScreenState {
	@Accessor("quickCraftSlots")
	Set<Object> keyframe$getQuickCraftSlots();

	@Accessor("isQuickCrafting")
	boolean keyframe$isQuickCrafting();

	@Accessor("isQuickCrafting")
	void keyframe$setQuickCrafting(boolean quickCrafting);

	@Accessor("quickCraftingType")
	int keyframe$getQuickCraftingType();

	@Accessor("quickCraftingType")
	void keyframe$setQuickCraftingType(int type);

	@Invoker("recalculateQuickCraftRemaining")
	void keyframe$recalculateQuickCraftRemaining();
}
