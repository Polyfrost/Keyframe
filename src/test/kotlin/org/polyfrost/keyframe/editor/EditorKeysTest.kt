package org.polyfrost.keyframe.editor

import com.mojang.blaze3d.platform.InputConstants
import kotlin.test.Test
import kotlin.test.assertEquals

private const val US = "ABCDEFGHIJKLMNOPQRSTUVWXYZ,.[]-=\\1234567890;'/`"

class EditorKeysTest {
	private val positions = US.zip(PRINTING_KEYS.toList()).toMap()

	private fun layout(changes: String, on: String): EditorKeys {
		val names = positions.entries.associate { (char, key) -> key to char.toString() } + on.zip(changes).associate { (us, char) -> positions.getValue(us) to char.toString() }
		return EditorKeys { names[it] ?: "=" }
	}

	private val layouts = mapOf(
		"QWERTY" to layout("", ""),
		"AZERTY" to layout("AQZW,;:!^$)=*&-", "QAWZM,./[]-=\\16"),
		"QWERTZ" to layout("ZYß´Ü+#-", "YZ-=[]\\/"),
		"Turkish Q" to layout("Ğ,Ü-*", "[\\]=-"),
		"Dvorak" to layout("',.PYFGCRL/=AOEUIDHTNS-;QJKXBMWVZ[]", "QWERTYUIOP[]ASDFGHJKL;'ZXCVBNM,./-="),
		"Colemak" to layout("FPGJLUY;RSTDNEIOK", "ERTYUIOPSDFGJKL;N"),
		"BÉPO" to layout("BÉPOÈ^VDLJZWAUIE,CTSRNMÇÀYX.K'QGHF", "QWERTYUIOP[]ASDFGHJKL;'\\ZXCVBNM,./"),
		"Greek" to layout(";Σ", "QW"),
		"Hebrew" to layout("/'קר", "QWER"),
		"Bulgarian" to layout(",УЕИШЩКСДЗЦ;ЬЯАОЖГТНВМЧЮЙЪЭФХПРЛБ(.", "QWERTYUIOP[]ASDFGHJKL;'ZXCVBNM,./\\="),
	)

	@Test
	fun `every shortcut has one key on every layout`() {
		for ((name, keys) in layouts) {
			val found = PRINTING_KEYS.map(keys::shortcut).filter { it != InputConstants.UNKNOWN.value }
			assertEquals(US.take(33).map(positions::getValue).sorted(), found.sorted(), name)
		}
	}

	@Test
	fun `shortcuts follow the key cap`() {
		val azerty = layouts.getValue("AZERTY")
		assertEquals(InputConstants.KEY_Z, azerty.shortcut(InputConstants.KEY_W))
		assertEquals(InputConstants.KEY_COMMA, azerty.shortcut(InputConstants.KEY_M))
		assertEquals(InputConstants.KEY_MINUS, azerty.shortcut(positions.getValue('6')))
		val dvorak = layouts.getValue("Dvorak")
		assertEquals(InputConstants.KEY_PERIOD, dvorak.shortcut(InputConstants.KEY_E))
		assertEquals("[ ]", "${dvorak.label('[')} ${dvorak.label(']')}")
	}

	@Test
	fun `a shortcut no key prints keeps its position when that is free`() {
		assertEquals("^", layouts.getValue("AZERTY").label('['))
		assertEquals(InputConstants.KEY_Q, layouts.getValue("Greek").shortcut(InputConstants.KEY_Q))
		assertEquals("Q", layouts.getValue("Greek").label('Q'))
	}

	@Test
	fun `a shortcut no key prints takes the place of the one on its position`() {
		assertEquals(InputConstants.KEY_EQUALS, layouts.getValue("Turkish Q").shortcut(InputConstants.KEY_MINUS))
		assertEquals("*", layouts.getValue("Turkish Q").label('='))
	}

	@Test
	fun `shortcuts printed on fly keys are on their position while flying`() {
		val fly = setOf(InputConstants.KEY_W, InputConstants.KEY_A, InputConstants.KEY_S, InputConstants.KEY_D, InputConstants.KEY_E)
		assertEquals(InputConstants.KEY_F, layouts.getValue("Colemak").shortcut(InputConstants.KEY_F, fly))
		assertEquals(InputConstants.KEY_I, layouts.getValue("BÉPO").shortcut(InputConstants.KEY_I, fly))
		assertEquals(InputConstants.KEY_F, layouts.getValue("QWERTY").shortcut(InputConstants.KEY_F, fly))
	}

	@Test
	fun `keys outside the main block keep their function`() {
		assertEquals(InputConstants.KEY_NUMPADEQUALS, layouts.getValue("QWERTY").shortcut(InputConstants.KEY_NUMPADEQUALS))
		assertEquals(InputConstants.KEY_SPACE, layouts.getValue("QWERTY").shortcut(InputConstants.KEY_SPACE))
	}
}
