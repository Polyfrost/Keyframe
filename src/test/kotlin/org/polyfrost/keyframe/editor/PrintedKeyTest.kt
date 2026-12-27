package org.polyfrost.keyframe.editor

import com.mojang.blaze3d.platform.InputConstants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PrintedKeyTest {
	@Test
	fun `letters follow the key cap`() {
		assertEquals(InputConstants.KEY_Z, printedKey(InputConstants.KEY_Z, "Z"))
		assertEquals(InputConstants.KEY_Z, printedKey(InputConstants.KEY_W, "Z"))
		assertEquals(InputConstants.KEY_M, printedKey(InputConstants.KEY_SEMICOLON, "M"))
	}

	@Test
	fun `a letter position printing a symbol is not a letter`() {
		assertEquals(InputConstants.UNKNOWN.value, printedKey(InputConstants.KEY_Q, "'"))
	}

	@Test
	fun `other keys keep their position`() {
		assertEquals(InputConstants.KEY_Z, printedKey(InputConstants.KEY_Z, "Я"))
		assertEquals(InputConstants.KEY_LBRACKET, printedKey(InputConstants.KEY_LBRACKET, "^"))
		assertEquals(InputConstants.KEY_SPACE, printedKey(InputConstants.KEY_SPACE, "Space"))
	}

	@Test
	fun `Dvorak keeps every symbol shortcut`() {
		val names = mapOf(
			InputConstants.KEY_W to ",", InputConstants.KEY_E to ".", InputConstants.KEY_COMMA to "W", InputConstants.KEY_PERIOD to "V",
			InputConstants.KEY_MINUS to "[", InputConstants.KEY_EQUALS to "]", InputConstants.KEY_LBRACKET to "/", InputConstants.KEY_RBRACKET to "=",
			InputConstants.KEY_APOSTROPHE to "-", InputConstants.KEY_BACKSLASH to "\\",
		)
		assertEquals(InputConstants.KEY_COMMA, printedKey(InputConstants.KEY_W, names.getValue(InputConstants.KEY_W)))
		assertEquals(InputConstants.KEY_PERIOD, printedKey(InputConstants.KEY_E, names.getValue(InputConstants.KEY_E)))
		assertEquals(InputConstants.KEY_W, printedKey(InputConstants.KEY_COMMA, names.getValue(InputConstants.KEY_COMMA)))
		assertEquals(InputConstants.KEY_RBRACKET, printedKey(InputConstants.KEY_EQUALS, names.getValue(InputConstants.KEY_EQUALS)))
		val labels = listOf(InputConstants.KEY_COMMA, InputConstants.KEY_PERIOD, InputConstants.KEY_LBRACKET, InputConstants.KEY_RBRACKET, InputConstants.KEY_MINUS, InputConstants.KEY_EQUALS, InputConstants.KEY_BACKSLASH)
			.map { symbolLabel(it) { key -> names[key] ?: "?" } }
		assertEquals(listOf(",", ".", "[", "]", "-", "=", "\\"), labels)
	}

	@Test
	fun `numpad keys keep their own function`() {
		assertEquals(InputConstants.KEY_NUMPADEQUALS, printedKey(InputConstants.KEY_NUMPADEQUALS, "="))
	}

	@Test
	fun `BEPO brackets have no key of their own`() {
		val names = mapOf(InputConstants.KEY_LBRACKET to "Z", InputConstants.KEY_RBRACKET to "W", InputConstants.KEY_G to ",", InputConstants.KEY_V to ".")
		val nameOf = { key: Int -> names[key] ?: "?" }
		assertEquals(InputConstants.KEY_Z, printedKey(InputConstants.KEY_LBRACKET, "Z"))
		assertNull(symbolLabel(InputConstants.KEY_LBRACKET, nameOf))
		assertNull(symbolLabel(InputConstants.KEY_RBRACKET, nameOf))
		assertEquals(",", symbolLabel(InputConstants.KEY_COMMA, nameOf))
	}

	@Test
	fun `a symbol without its own key is named after its position`() {
		assertEquals("Ü", symbolLabel(InputConstants.KEY_LBRACKET) { if (it == InputConstants.KEY_LBRACKET) "Ü" else "?" })
	}
}
