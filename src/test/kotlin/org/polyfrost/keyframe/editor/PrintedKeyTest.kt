package org.polyfrost.keyframe.editor

import com.mojang.blaze3d.platform.InputConstants
import kotlin.test.Test
import kotlin.test.assertEquals

class PrintedKeyTest {
	@Test
	fun `letters follow the key cap`() {
		assertEquals(InputConstants.KEY_Z, printedKey(InputConstants.KEY_Z, "Z"))
		assertEquals(InputConstants.KEY_Z, printedKey(InputConstants.KEY_W, "Z"))
		assertEquals(InputConstants.KEY_M, printedKey(InputConstants.KEY_SEMICOLON, "M"))
	}

	@Test
	fun `a letter position printing a symbol is not a letter`() {
		assertEquals(InputConstants.UNKNOWN.value, printedKey(InputConstants.KEY_M, ","))
	}

	@Test
	fun `other keys keep their position`() {
		assertEquals(InputConstants.KEY_Z, printedKey(InputConstants.KEY_Z, "Я"))
		assertEquals(InputConstants.KEY_LBRACKET, printedKey(InputConstants.KEY_LBRACKET, "^"))
		assertEquals(InputConstants.KEY_SPACE, printedKey(InputConstants.KEY_SPACE, "Space"))
	}
}
