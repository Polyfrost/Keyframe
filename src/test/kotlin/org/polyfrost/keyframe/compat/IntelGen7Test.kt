package org.polyfrost.keyframe.compat

//? if >=1.21.11 <26.3 {
/*import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IntelGen7Test {
	@Test
	fun `only old Intel graphics match`() {
		for (renderer in listOf("Intel(R) HD Graphics 2500", "Intel(R) HD Graphics 4000", "Intel(R) HD Graphics", "Mesa Intel(R) HD Graphics (BYT)")) {
			assertTrue(couldBeIntelGen7("Intel", renderer), renderer)
		}
		for (renderer in listOf("Intel(R) UHD Graphics", "Intel(R) UHD Graphics 630", "Intel(R) HD Graphics 530", "Intel(R) Iris(R) Xe Graphics", "Intel(R) Arc(TM) A770 Graphics")) {
			assertFalse(couldBeIntelGen7("Intel", renderer), renderer)
		}
		assertFalse(couldBeIntelGen7("NVIDIA Corporation", "Quadro 4000/PCIe/SSE2"))
	}
}
*///?}
