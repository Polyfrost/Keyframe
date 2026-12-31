package org.polyfrost.keyframe.editor

import org.junit.jupiter.api.Assumptions.assumeFalse
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectory
import kotlin.io.path.createTempDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SavedFilesTest {
	private val dir: Path = createTempDirectory("keyframe-saved")
	private val file = dir.resolve("Untitled.json")
	private val moves = mutableListOf<String?>()
	private val files = SavedFiles { _, movedTo, _ -> moves += movedTo?.name }

	@AfterTest
	fun cleanUp() {
		dir.toFile().deleteRecursively()
	}

	private fun lockFolder() {
		dir.toFile().setWritable(false)
		assumeFalse(Files.isWritable(dir), "this system doesn't enforce folder permissions")
	}

	private fun contents() = dir.listDirectoryEntries().associate { it.name to it.readText() }

	@Test
	fun `damaged files are set aside, each under its own name`() {
		for (text in listOf("first", "second", "third")) {
			file.writeText(text)
			files.setAside(file, IOException())
		}
		files.write(file, "new")
		val damaged = mapOf("Untitled.json.damaged" to "first", "Untitled.json.damaged-2" to "second", "Untitled.json.damaged-3" to "third")
		assertEquals(damaged + ("Untitled.json" to "new"), contents())
		assertEquals(damaged.keys.toList<String?>(), moves)
	}

	@Test
	fun `a file that can't be moved is not saved over until it can`() {
		file.writeText("damaged")
		lockFolder()
		files.setAside(file, IOException())
		files.write(file, "new")
		assertEquals(mapOf("Untitled.json" to "damaged"), contents())
		assertEquals(listOf<String?>(null), moves)

		dir.toFile().setWritable(true)
		files.write(file, "new")
		assertEquals(mapOf("Untitled.json" to "new", "Untitled.json.damaged" to "damaged"), contents())
		assertEquals(listOf(null, "Untitled.json.damaged"), moves)
	}

	@Test
	fun `renaming a file that can't be moved keeps it safe`() {
		file.writeText("damaged")
		lockFolder()
		files.setAside(file, IOException())
		dir.toFile().setWritable(true)

		files.rename(file, dir.resolve("Renamed.json"))
		files.write(dir.resolve("Renamed.json"), "new")
		assertEquals(mapOf("Renamed.json" to "new", "Renamed.json.damaged" to "damaged"), contents())
	}

	@Test
	fun `a save that fails halfway leaves the old file alone`() {
		file.writeText("old")
		// a folder in the way of the temporary file stands in for a crash or a full disk
		dir.resolve("Untitled.json.tmp").createDirectory()
		assertFailsWith<IOException> { files.write(file, "new") }
		assertEquals("old", file.readText())
	}

	@Test
	fun `a file in a folder that can't be opened stays protected`() {
		file.writeText("damaged")
		lockFolder()
		files.setAside(file, IOException())
		dir.toFile().setExecutable(false)
		files.write(file, "new")
		dir.toFile().setExecutable(true)
		dir.toFile().setWritable(true)
		files.write(file, "new")
		assertEquals(mapOf("Untitled.json" to "new", "Untitled.json.damaged" to "damaged"), contents())
	}
}
