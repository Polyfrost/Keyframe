package org.polyfrost.keyframe.editor

import java.io.IOException
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.exists
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EditorExportTest {
	private val dir: Path = createTempDirectory("keyframe-parts")

	@AfterTest
	fun cleanUp() {
		dir.toFile().deleteRecursively()
	}

	@Test
	fun `a part left by an earlier export is not used`() {
		val part = dir.resolve("0").createDirectories()
		part.resolve("keyframe-old.mp4").writeText("old")
		part.resolve("keyframe-old.log").writeText("log")

		clearFinished(part, "mp4")
		assertNull(finishedPart(part, "mp4"))
		assertTrue(part.resolve("keyframe-old.log").exists())

		val new = part.resolve("keyframe-new.mp4").apply { writeText("new") }
		assertEquals(new, finishedPart(part, "mp4"))
	}

	@Test
	fun `a part folder that does not exist yet has nothing to clear`() {
		clearFinished(dir.resolve("1"), "mp4")
		assertNull(finishedPart(dir.resolve("1"), "mp4"))
	}

	@Test
	fun `a part folder that can't be read is not taken for an empty one`() {
		val part = dir.resolve("0").createDirectories()
		part.resolve("keyframe-old.mp4").writeText("old")
		part.toFile().setReadable(false)
		assertFailsWith<IOException> { clearFinished(part, "mp4") }
		part.toFile().setReadable(true)
	}
}
