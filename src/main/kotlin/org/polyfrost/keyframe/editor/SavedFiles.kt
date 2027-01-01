package org.polyfrost.keyframe.editor

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.exists
import kotlin.io.path.notExists

/**
 * Writes the editor's files without ever overwriting one that could not be read.
 *
 * [onDamaged] gets the new place of such a file, or null if it could not be moved yet.
 */
internal class SavedFiles(private val onDamaged: (file: Path, movedTo: Path?, cause: Exception) -> Unit) {
	private val stuck = HashMap<Path, Exception>()

	fun setAside(file: Path, cause: Exception) {
		val movedTo = moveAside(file, cause)
		if (movedTo == null) stuck[file] = cause else stuck.remove(file)
		onDamaged(file, movedTo, cause)
	}

	fun write(file: Path, text: String) {
		stuck[file]?.let { cause ->
			if (!file.notExists()) onDamaged(file, moveAside(file) ?: return, cause)
			stuck.remove(file)
		}
		Files.createDirectories(file.parent)
		val temp = file.resolveSibling("${file.fileName}.tmp")
		Files.writeString(temp, text)
		Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
	}

	fun rename(from: Path, to: Path) {
		Files.move(from, to)
		stuck.remove(from)?.let { stuck[to] = it }
	}

	private fun moveAside(file: Path, cause: Exception? = null): Path? = try {
		val target = generateSequence(1) { it + 1 }
			.map { file.resolveSibling("${file.fileName}.damaged" + if (it == 1) "" else "-$it") }
			.first { !it.exists() }
		Files.move(file, target)
	} catch (e: IOException) {
		cause?.addSuppressed(e)
		null
	}
}
