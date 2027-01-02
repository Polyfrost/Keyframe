package org.polyfrost.keyframe.playback

//? if >=1.21.11 {
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.FontDescription
import net.minecraft.network.chat.FormattedText
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.network.chat.contents.objects.AtlasSprite
import net.minecraft.network.chat.contents.objects.PlayerSprite
import java.util.Optional

internal fun restoreSprites(component: Component): Component {
	if (!hasSpriteFont(component)) return component
	val restored = Component.empty()
	val append = FormattedText.StyledContentConsumer<Unit> { style, text ->
		val sprite = when (val font = style.font) {
			is FontDescription.AtlasSprite -> AtlasSprite(font.atlasId, font.spriteId)
			is FontDescription.PlayerSprite -> PlayerSprite(font.profile, font.hat)
			else -> null
		}
		if (sprite == null) restored.append(Component.literal(text).setStyle(style))
		else repeat(text.length) { restored.append(Component.`object`(sprite).setStyle(style.withFont(null))) }
		Optional.empty()
	}
	//~ if >=26.4 'component.visit(' -> 'component.visitUnbounded('
	component.visitUnbounded(append, Style.EMPTY)
	return restored
}

private fun hasSpriteFont(component: Component): Boolean =
	component.style.font !is FontDescription.Resource ||
		component.siblings.any(::hasSpriteFont) ||
		(component.contents as? TranslatableContents)?.args.orEmpty().any { it is Component && hasSpriteFont(it) }
//?}
