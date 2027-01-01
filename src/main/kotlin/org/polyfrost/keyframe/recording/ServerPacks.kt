package org.polyfrost.keyframe.recording

import net.minecraft.client.Minecraft
import org.polyfrost.keyframe.KeyframeMod
import org.polyfrost.keyframe.compat.pushServerPack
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

internal fun packsAt(setup: List<ReplayRecord>, tick: Int): List<Pair<UUID, String>> {
	val packs = setup.filter { it.type == ReplayFile.RESOURCE_PACKS }
	return (packs.lastOrNull { it.tick <= tick } ?: packs.firstOrNull())?.let { decodePacks(it.payload) }.orEmpty()
}

object ServerPacks {
	private val LOGGER = LoggerFactory.getLogger(KeyframeMod.MOD_ID)

	private val directory: Path
		get() = Minecraft.getInstance().gameDirectory.toPath().resolve("keyframe/packs")

	private var replayed = emptyList<Pair<UUID, Path>>()

	@Volatile
	private var active = emptyMap<UUID, Path>()

	@JvmStatic
	fun record(packs: Map<UUID, Path>) {
		active = packs
		if (Recorder.writing) Recorder.writeResourcePacks(saveAll(packs))
	}

	internal fun recordActive(writer: ReplayWriter) {
		val packs = active
		if (packs.isNotEmpty()) writer.reserve().completeAsync { ReplayRecord(ReplayFile.RESOURCE_PACKS, 0, saveAll(packs)) }
	}

	private fun saveAll(packs: Map<UUID, Path>): ByteArray {
		val saved = packs.mapNotNull { (id, path) ->
			try {
				id to save(path)
			} catch (e: IOException) {
				LOGGER.warn("Could not save server resource pack {}", path, e)
				null
			}
		}
		return encodePacks(saved)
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

	internal fun replay(setup: List<ReplayRecord>, tick: Int) {
		val packs = try {
			packsAt(setup, tick)
		} catch (e: IOException) {
			LOGGER.warn("Could not read the recorded server resource packs", e)
			emptyList()
		}
		replayed = packs.mapNotNull { (id, sha1) ->
			directory.resolve("$sha1.zip").takeIf(Files::exists).also { if (it == null) LOGGER.warn("Server resource pack {} is missing", sha1) }?.let { id to it }
		}
		push()
	}

	fun push() = replayed.forEach { (id, path) -> pushServerPack(id, path) }
}
