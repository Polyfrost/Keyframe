package org.polyfrost.keyframe.mixin;

//? if >=26.2 {
import net.minecraft.client.gui.Hud;
//?} else
/*import net.minecraft.client.gui.Gui;*/
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

//? if >=26.2 {
@Mixin(Hud.class)
//?} else
/*@Mixin(Gui.class)*/
public interface Mixin_Hud_Checkpoint {
	@Accessor("title")
	Component keyframe$getTitle();

	@Accessor("subtitle")
	Component keyframe$getSubtitle();

	@Accessor("titleTime")
	int keyframe$getTitleTime();

	@Accessor("titleTime")
	void keyframe$setTitleTime(int time);

	@Accessor("titleFadeInTime")
	int keyframe$getTitleFadeInTime();

	@Accessor("titleStayTime")
	int keyframe$getTitleStayTime();

	@Accessor("titleFadeOutTime")
	int keyframe$getTitleFadeOutTime();
}
