package org.polyfrost.keyframe.mixin.ornithe;

import java.util.Set;
import net.minecraft.client.gui.screen.game.inventory.InventoryMenuScreen;
import net.minecraft.inventory.slot.InventorySlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(InventoryMenuScreen.class)
public interface Mixin_InventoryMenuScreen_ScreenState {
	@Accessor("draggedInvSlots")
	Set<InventorySlot> keyframe$getDraggedInvSlots();

	@Accessor("isDraggingItem")
	boolean keyframe$isDraggingItem();

	@Accessor("isDraggingItem")
	void keyframe$setDraggingItem(boolean dragging);

	@Accessor("clickDragMode")
	int keyframe$getClickDragMode();

	@Accessor("clickDragMode")
	void keyframe$setClickDragMode(int mode);

	@Invoker("updateDraggedStackRemainder")
	void keyframe$updateDraggedStackRemainder();
}
