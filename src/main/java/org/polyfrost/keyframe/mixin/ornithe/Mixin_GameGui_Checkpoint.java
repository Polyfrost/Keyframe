package org.polyfrost.keyframe.mixin.ornithe;

import net.minecraft.client.gui.GameGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameGui.class)
public interface Mixin_GameGui_Checkpoint {
	@Accessor("title")
	String keyframe$getTitle();

	@Accessor("title")
	void keyframe$setTitle(String title);

	@Accessor("subtitle")
	String keyframe$getSubtitle();

	@Accessor("subtitle")
	void keyframe$setSubtitle(String subtitle);

	@Accessor("titleTime")
	int keyframe$getTitleTime();

	@Accessor("titleTime")
	void keyframe$setTitleTime(int time);

	@Accessor("titleFadeInTime")
	int keyframe$getTitleFadeInTime();

	@Accessor("titleFadeInTime")
	void keyframe$setTitleFadeInTime(int time);

	@Accessor("titleDuration")
	int keyframe$getTitleDuration();

	@Accessor("titleDuration")
	void keyframe$setTitleDuration(int time);

	@Accessor("titleFadeOutTime")
	int keyframe$getTitleFadeOutTime();

	@Accessor("titleFadeOutTime")
	void keyframe$setTitleFadeOutTime(int time);
}
