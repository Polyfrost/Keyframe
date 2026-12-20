package org.polyfrost.keyframe.mixin;

import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BossHealthOverlay.class)
public interface Mixin_BossHealthOverlay_Checkpoint {
	@Accessor("events")
	Map<UUID, LerpingBossEvent> keyframe$getEvents();
}
