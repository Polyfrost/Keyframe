package org.polyfrost.keyframe.compat

//? if >=1.21.11 <26.3 {
/*import net.minecraft.util.Util
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PersistentReadbackTest {
	@Test
	fun `only HD 2500 and 4000 on Windows match`() {
		for (renderer in listOf("Intel(R) HD Graphics 2500", "Intel(R) HD Graphics 4000")) {
			assertTrue(hidesPersistentReadback(Util.OS.WINDOWS, "Intel", renderer), renderer)
		}
		for (renderer in listOf("Intel(R) HD Graphics", "Intel(R) UHD Graphics", "Intel(R) HD Graphics 530", "Intel(R) Iris(R) Xe Graphics", "Intel(R) Arc(TM) A770 Graphics")) {
			assertFalse(hidesPersistentReadback(Util.OS.WINDOWS, "Intel", renderer), renderer)
		}
		assertFalse(hidesPersistentReadback(Util.OS.WINDOWS, "NVIDIA Corporation", "Quadro 4000/PCIe/SSE2"))
	}

	@Test
	fun `Mesa and macOS do not match`() {
		for (renderer in listOf("Mesa Intel(R) HD Graphics 4000 (IVB GT2)", "Mesa Intel(R) HD Graphics (BYT)")) {
			assertFalse(hidesPersistentReadback(Util.OS.LINUX, "Intel", renderer), renderer)
		}
		assertFalse(hidesPersistentReadback(Util.OS.OSX, "Intel Inc.", "Intel HD Graphics 4000 OpenGL Engine"))
	}
}
*///?}
