package org.polyfrost.keyframe.playback

//? if >=1.21.11 {
import com.mojang.serialization.JsonOps
import net.minecraft.ChatFormatting
import net.minecraft.SharedConstants
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.contents.objects.AtlasSprite
import net.minecraft.resources.Identifier
import net.minecraft.server.Bootstrap
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SpriteTextTest {
	private val sprite = AtlasSprite(Identifier.withDefaultNamespace("items"), Identifier.withDefaultNamespace("item/snowball"))
	private val name = Component.empty()
		.append(Component.`object`(sprite).withStyle(ChatFormatting.WHITE))
		.append(Component.literal(" Steve").withStyle(ChatFormatting.AQUA))
	private val flatIcon = Component.literal("\uFFFC").setStyle(Style.EMPTY.withColor(ChatFormatting.WHITE).withFont(sprite.fontDescription()))

	@BeforeTest
	fun bootstrap() {
		SharedConstants.tryDetectVersion()
		Bootstrap.bootStrap()
	}

	private fun encode(component: Component) = ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, component)

	@Test
	fun `a flattened sprite encodes as the sprite again`() {
		val flattened = Component.empty()
			.append(flatIcon)
			.append(Component.literal(" Steve").withStyle(ChatFormatting.AQUA))
		assertTrue(encode(flattened).isError)
		assertEquals(encode(name).getOrThrow(), encode(restoreSprites(flattened)).getOrThrow())
	}

	@Test
	fun `a flattened sprite inside a translation encodes`() {
		val message = Component.translatable("chat.type.text", Component.empty().append(flatIcon), "hi")
		assertTrue(encode(message).isError)
		assertTrue(encode(restoreSprites(message)).isSuccess)
	}

	@Test
	fun `text with an intact sprite is left alone`() {
		assertSame(name, restoreSprites(name))
	}
}
//?}
