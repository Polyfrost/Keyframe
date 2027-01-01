package org.polyfrost.keyframe.compat

//? if >1.8.9 {
import com.mojang.blaze3d.platform.InputConstants
//? if <26.3
//import net.minecraft.client.Minecraft
//?} else
/*import org.lwjgl.input.Keyboard*/

internal val MODIFIER_KEYS = intArrayOf(
	//? if >1.8.9 {
	InputConstants.KEY_LSHIFT, InputConstants.KEY_RSHIFT,
	InputConstants.KEY_LCONTROL, InputConstants.KEY_RCONTROL,
	InputConstants.KEY_LALT, InputConstants.KEY_RALT,
	//?}
	//? if >=26.3 {
	InputConstants.KEY_LGUI, InputConstants.KEY_RGUI,
	//?} elif >=1.21.11 {
	/*InputConstants.KEY_LSUPER, InputConstants.KEY_RSUPER,
	*///?} elif >1.8.9 {
	/*InputConstants.KEY_LWIN, InputConstants.KEY_RWIN,
	*///?} else {
	/*Keyboard.KEY_LSHIFT, Keyboard.KEY_RSHIFT,
	Keyboard.KEY_LCONTROL, Keyboard.KEY_RCONTROL,
	Keyboard.KEY_LMENU, Keyboard.KEY_RMENU,
	Keyboard.KEY_LMETA, Keyboard.KEY_RMETA,
	*///?}
)

internal fun heldModifierKeys(): Int = MODIFIER_KEYS.indices.sumOf { if (isKeyDown(MODIFIER_KEYS[it])) 1 shl it else 0 }

//? if >=26.3 {
private fun isKeyDown(key: Int) = InputConstants.isKeyDown(key)
//?} elif >=1.21.11 {
/*private fun isKeyDown(key: Int) = InputConstants.isKeyDown(Minecraft.getInstance().window, key)
*///?} elif >1.8.9 {
/*private fun isKeyDown(key: Int) = InputConstants.isKeyDown(Minecraft.getInstance().window.window, key)
*///?} else
/*private fun isKeyDown(key: Int) = Keyboard.isKeyDown(key)*/
