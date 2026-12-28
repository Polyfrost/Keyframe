package org.polyfrost.keyframe.recording

import net.minecraft.client.Minecraft
import org.polyfrost.keyframe.KeyframeMod
import org.polyfrost.keyframe.compat.replaceServerPacks
//? if <1.21.1 {
/*import org.polyfrost.keyframe.compat.tick
*///?}
import org.slf4j.LoggerFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.HexFormat
import java.util.UUID

internal fun encodePacks(packs: List<Pair<UUID, String>>): ByteArray {
	val bytes = ByteArrayOutputStream()
	DataOutputStream(bytes).use { out ->
		out.writeInt(packs.size)
		for ((id, sha1) in packs) {
			out.writeLong(id.mostSignificantBits)
			out.writeLong(id.leastSignificantBits)
			out.writeUTF(sha1)
		}
	}
	return bytes.toByteArray()
}

internal fun decodePacks(payload: ByteArray): List<Pair<UUID, String>> = DataInputStream(ByteArrayInputStream(payload)).use { input ->
	List(input.readInt()) { UUID(input.readLong(), input.readLong()) to input.readUTF() }
}

internal fun packsAt(reader: ReplayReader, tick: Int): List<Pair<UUID, String>> {
	var chosen: ByteArray? = null
	while (true) {
		val record = reader.next { type, _ -> type == ReplayFile.RESOURCE_PACKS } ?: break
		if (record.type != ReplayFile.RESOURCE_PACKS) continue
		if (chosen != null && record.tick > tick) break
		chosen = record.payload
	}
	return chosen?.let(::decodePacks).orEmpty()
}

object ServerPacks {
	private val LOGGER = LoggerFactory.getLogger(KeyframeMod.MOD_ID)

	private val directory: Path
		get() = Minecraft.getInstance().gameDirectory.toPath().resolve("keyframe/packs")

	private var applied = emptyList<Pair<UUID, Path>>()

	@JvmStatic
	fun record(packs: Map<UUID, Path>) {
		if (!Recorder.writing) return
		val saved = packs.mapNotNull { (id, path) ->
			try {
				id to save(path)
			} catch (e: IOException) {
				LOGGER.warn("Could not save server resource pack {}", path, e)
				null
			}
		}
		Recorder.writeResourcePacks(encodePacks(saved))
	}

	private fun save(path: Path): String {
		val digest = MessageDigest.getInstance("SHA-1")
		DigestInputStream(Files.newInputStream(path), digest).use { it.transferTo(OutputStream.nullOutputStream()) }
		val sha1 = HexFormat.of().formatHex(digest.digest())
		val target = directory.resolve("$sha1.zip")
		if (Files.notExists(target)) {
			Files.createDirectories(directory)
			val temp = Files.createTempFile(directory, sha1, ".tmp")
			Files.copy(path, temp, StandardCopyOption.REPLACE_EXISTING)
			Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE)
		}
		return sha1
	}

	fun replay(file: Path, protocol: Int, tick: Int) {
		val packs = try {
			ReplayReader(file, protocol).use { packsAt(it, tick) }
		} catch (e: IOException) {
			LOGGER.warn("Could not read server resource packs from {}", file, e)
			emptyList()
		}
		apply(packs.mapNotNull { (id, sha1) ->
			directory.resolve("$sha1.zip").takeIf(Files::exists).also { if (it == null) LOGGER.warn("Server resource pack {} is missing", sha1) }?.let { id to it }
		})
	}

	fun clear() = apply(emptyList())

	private fun apply(packs: List<Pair<UUID, Path>>) {
		// Every change reloads all resources, and clips from one server usually share their packs
		if (packs == applied) return
		applied = packs
		replaceServerPacks(packs)
	}
}
