package org.polyfrost.keyframe.editor

import com.mojang.blaze3d.platform.InputConstants
import kotlin.test.Test
import kotlin.test.assertEquals

private const val US = "ABCDEFGHIJKLMNOPQRSTUVWXYZ,.[]-=\\1234567890;'/`"

class EditorKeysTest {
	private val positions = US.toList().zip(PRINTING_KEYS).toMap()

	private val shortcuts = "ABCEFIJKLMOQRSTVWXYZ,.[]-=\\".map(positions::getValue)
	private val fly = setOf(InputConstants.KEY_W, InputConstants.KEY_A, InputConstants.KEY_S, InputConstants.KEY_D, InputConstants.KEY_Q, InputConstants.KEY_E, InputConstants.KEY_Z, InputConstants.KEY_X)

	private inner class Layout(changes: String, on: String) {
		private val names = positions.entries.associate { (char, key) -> key to char } + on.zip(changes).associate { (us, char) -> positions.getValue(us) to char }
		val keys = EditorKeys(nameOf = ::nameOf)
		val flying = EditorKeys(fly, ::nameOf)

		fun nameOf(key: Int): String = names[key]?.toString() ?: "="

		fun printing(char: Char): Int = names.entries.first { it.value == char }.key
	}

	private fun layout(changes: String, on: String) = Layout(changes, on)

	private val layouts = mapOf(
		"QWERTY" to layout("", ""),
		"AZERTY" to layout("AQZW,;:!^$)=*&-", "QAWZM,./[]-=\\16"),
		"QWERTZ" to layout("ZYß´Ü+#-", "YZ-=[]\\/"),
		"Turkish Q" to layout("Ğ,ÜÖÇ.Şİ-*", "[\\],./;'=-"),
		"Dvorak" to layout("',.PYFGCRL/=AOEUIDHTNS-;QJKXBMWVZ[]", "QWERTYUIOP[]ASDFGHJKL;'ZXCVBNM,./-="),
		"Colemak" to layout("FPGJLUY;RSTDNEIOK", "ERTYUIOPSDFGJKL;N"),
		"BÉPO" to layout("BÉPOÈ^VDLJZWAUIE,CTSRNMÇÀYX.K'QGHF$\"«»()@+-/*=%", "QWERTYUIOP[]ASDFGHJKL;'\\ZXCVBNM,./`1234567890-="),
		"Greek" to layout(";Σ", "QW"),
		"Hebrew" to layout("/'קר", "QWER"),
		"Bulgarian" to layout(",УЕИШЩКСДЗЦ;ЬЯАОЖГТНВМЧЮЙЪЭФХПРЛБ(.", "QWERTYUIOP[]ASDFGHJKL;'ZXCVBNM,./\\="),
	)

	@Test
	fun `every shortcut has one key on every layout`() {
		for ((name, layout) in layouts) assertEquals(shortcuts.sorted(), PRINTING_KEYS.mapNotNull(layout.keys::shortcut).sorted(), name)
	}

	@Test
	fun `a key that prints a shortcut never does another one`() {
		for ((name, layout) in layouts) for (keys in listOf(layout.keys, layout.flying)) for (key in PRINTING_KEYS) {
			val printed = positions[layout.nameOf(key).single()]?.takeIf { it in shortcuts } ?: continue
			val shortcut = keys.shortcut(key) ?: continue
			assertEquals(printed, shortcut, "$name ${layout.nameOf(key)}")
		}
	}

	@Test
	fun `shortcuts follow the key cap`() {
		val azerty = layouts.getValue("AZERTY").keys
		assertEquals(InputConstants.KEY_Z, azerty.shortcut(InputConstants.KEY_W))
		assertEquals(InputConstants.KEY_COMMA, azerty.shortcut(InputConstants.KEY_M))
		assertEquals(InputConstants.KEY_MINUS, azerty.shortcut(positions.getValue('6')))
		val dvorak = layouts.getValue("Dvorak").keys
		assertEquals(InputConstants.KEY_PERIOD, dvorak.shortcut(InputConstants.KEY_E))
		assertEquals("[ ]", "${dvorak.label('[')} ${dvorak.label(']')}")
	}

	@Test
	fun `a shortcut no key prints keeps its position when that is free`() {
		assertEquals("^", layouts.getValue("AZERTY").keys.label('['))
		val greek = layouts.getValue("Greek").keys
		assertEquals(InputConstants.KEY_Q, greek.shortcut(InputConstants.KEY_Q))
		assertEquals("Q", greek.label('Q'))
	}

	@Test
	fun `a shortcut no key prints takes the place of the one on its position`() {
		val turkish = layouts.getValue("Turkish Q").keys
		assertEquals(InputConstants.KEY_EQUALS, turkish.shortcut(InputConstants.KEY_MINUS))
		assertEquals("*", turkish.label('='))
	}

	@Test
	fun `shortcuts on free keys still follow the key cap while flying`() {
		for ((name, char) in listOf("QWERTZ" to 'Z', "Dvorak" to 'R', "Dvorak" to 'V', "Colemak" to 'T', "BÉPO" to 'I', "BÉPO" to 'J', "BÉPO" to 'K')) {
			val layout = layouts.getValue(name)
			assertEquals(positions.getValue(char), layout.flying.shortcut(layout.printing(char)), "$name $char")
		}
	}

	@Test
	fun `leaving the free camera and adding a keyframe stay reachable while flying`() {
		for ((name, layout) in layouts) for (char in "FI") {
			assertEquals(1, (PRINTING_KEYS - fly).count { layout.flying.shortcut(it) == positions.getValue(char) }, "$name $char")
		}
	}

	@Test
	fun `labels name the key that works`() {
		assertEquals("D", layouts.getValue("BÉPO").flying.label('I'))
		assertEquals("I", layouts.getValue("Dvorak").flying.label('I'))
		assertEquals("I", layouts.getValue("Bulgarian").flying.label('I'))
	}

	@Test
	fun `keys outside the main block keep their function`() {
		val qwerty = layouts.getValue("QWERTY").keys
		assertEquals(InputConstants.KEY_NUMPADEQUALS, qwerty.shortcut(InputConstants.KEY_NUMPADEQUALS))
		assertEquals(InputConstants.KEY_SPACE, qwerty.shortcut(InputConstants.KEY_SPACE))
	}
}
