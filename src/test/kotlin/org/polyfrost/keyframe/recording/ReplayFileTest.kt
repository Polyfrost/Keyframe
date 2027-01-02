package org.polyfrost.keyframe.recording

import org.polyfrost.keyframe.decodeChannel
import org.polyfrost.keyframe.encodeChannel
import org.polyfrost.keyframe.playback.ScreenState
import org.polyfrost.keyframe.playback.decodeScreenState
import org.polyfrost.keyframe.playback.encodeScreenState
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.zip.CRC32
import java.util.zip.DeflaterOutputStream
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.fileSize
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

class ReplayFileTest {
	private val header = ReplayHeader(775, "26.3", UUID(1, 2), "Alex", true, "Hypixel")
	private val dir = createTempDirectory("keyframe-test")

	@AfterTest
	@OptIn(ExperimentalPathApi::class)
	fun cleanUp() {
		dir.deleteRecursively()
	}

	@Test
	fun thumbnailSidecarRoundTripsAndIgnoresATornTail() {
		val file = thumbnailFile(dir.resolve("a.pbrm"))
		appendThumbnail(file, Thumbnail(100, byteArrayOf(1, 2, 3)))
		appendThumbnail(file, Thumbnail(437, byteArrayOf(4), 77))
		Files.write(file, byteArrayOf(0, 0, 2), StandardOpenOption.APPEND)
		val read = readThumbnails(file)
		assertEquals(listOf(100, 437), read.map { it.tick })
		assertEquals(listOf(0, 77), read.map { it.packs })
		assertContentEquals(byteArrayOf(1, 2, 3), read[0].jpeg)
		assertEquals(emptyList(), readThumbnails(thumbnailFile(dir.resolve("missing.pbrm"))))
	}

	@Test
	fun roundTrip() {
		val path = write("round.pbrm") { writer ->
			for (tick in 0 until 350) writer.write(tick % 9, tick, byteArrayOf(tick.toByte(), 7))
		}
		ReplayReader(path, header.protocol).use { reader ->
			assertEquals(header, reader.header)
			for (tick in 0 until 350) {
				val record = reader.next()!!
				assertEquals(tick % 9, record.type)
				assertEquals(tick, record.tick)
				assertContentEquals(byteArrayOf(tick.toByte(), 7), record.payload)
			}
			assertNull(reader.next())
		}
	}

	@Test
	fun afterFlushMakesRecordsReadableWhileOpen() {
		val path = dir.resolve("live.pbrm")
		val writer = ReplayWriter(path, header)
		val flushed = CountDownLatch(1)
		writer.write(ReplayFile.EVENT, 3, byteArrayOf(1))
		writer.afterFlush { flushed.countDown() }
		flushed.await()
		ReplayReader(path, header.protocol).use { assertEquals(3, it.next()!!.tick) }
		writer.close()
	}

	@Test
	fun screenStateRecordsSurviveTheFile() {
		val state = ScreenState(false, true, false, "chat", "", 0f, listOf("draft"), listOf(3.0))
		val path = write("state.pbrm") { it.write(ReplayFile.SCREEN_STATE, 4, encodeScreenState(state)) }
		ReplayReader(path, header.protocol).use { reader ->
			val record = reader.next()!!
			assertEquals(12, record.type)
			assertEquals(state, decodeScreenState(record.payload))
		}
	}

	@Test
	fun channelRecordsSurviveTheFile() {
		val path = write("channel.pbrm") { it.write(ReplayFile.CHANNEL, 4, encodeChannel("evergreenhud:huds/fps.json:text", "160")) }
		ReplayReader(path, header.protocol).use { reader ->
			val record = reader.next()!!
			assertEquals(13, record.type)
			assertEquals("evergreenhud:huds/fps.json:text" to "160", decodeChannel(record.payload))
		}
	}

	@Test
	fun thumbnailRecordsSurviveTheFile() {
		val path = write("thumbnail.pbrm") { it.write(ReplayFile.THUMBNAIL, 9, byteArrayOf(0, 0, 0, 7, 1, 2, 3)) }
		ReplayReader(path, header.protocol).use { reader ->
			val record = reader.next()!!
			assertEquals(14, record.type)
			val thumbnail = decodeThumbnail(record.payload)!!
			assertEquals(7, thumbnail.tick)
			assertEquals(listOf<Byte>(1, 2, 3), thumbnail.jpeg.toList())
		}
	}

	@Test
	fun lateStampKeepsOrder() {
		val path = write("late.pbrm") { writer ->
			writer.write(ReplayFile.PLAY_FRAME, 5, byteArrayOf(1))
			writer.write(ReplayFile.MARKER, 4, byteArrayOf(2))
		}
		ReplayReader(path, header.protocol).use { reader ->
			assertEquals(5, reader.next()!!.tick)
			assertEquals(5, reader.next()!!.tick)
		}
	}

	@Test
	fun lateStampAfterChunkRollKeepsOrder() {
		val path = write("late-roll.pbrm") { writer ->
			writer.write(ReplayFile.PLAY_FRAME, 0, byteArrayOf(1))
			writer.write(ReplayFile.WORLD, 101, byteArrayOf(2))
			writer.write(ReplayFile.PLAY_FRAME, 100, byteArrayOf(3))
		}
		ReplayReader(path, header.protocol).use { reader ->
			reader.skipBefore(101)
			assertEquals(listOf(0, 101, 101), generateSequence { reader.next()?.tick }.toList())
		}
	}

	@Test
	fun protocolMismatchIsRefused() {
		val path = write("protocol.pbrm") {}
		assertFailsWith<IOException> { ReplayReader(path, header.protocol + 1) }
	}

	@Test
	fun truncatedChunkEndsAtLastGoodChunk() {
		val path = threeChunks("truncated.pbrm")
		Files.write(path, Files.readAllBytes(path).copyOf(path.fileSize().toInt() - 3))
		assertEquals((0 until 202).toList(), readAll(path))
	}

	@Test
	fun badCrcStopsReading() {
		val path = threeChunks("crc.pbrm")
		val bytes = Files.readAllBytes(path)
		val second = chunkOffset(bytes, 1)
		bytes[second + 16] = (bytes[second + 16].toInt() xor 0x55).toByte()
		Files.write(path, bytes)
		assertEquals((0 until 101).toList(), readAll(path))
	}

	@Test
	fun deletingAClipKeepsEverythingAfterADamagedChunk() {
		val path = damagedClips("copy-damaged.pbrm")
		val before = readFrom(path, 200)
		copyRecords(path, path, header.protocol) { it.type != ReplayFile.CLIP || decodeClip(it.payload) != Clip(0, 50) }
		assertEquals(emptyList(), scanRecording(path, header.protocol).clips)
		assertEquals((200..250).toList() + 250, before)
		assertEquals(before, readFrom(path, 200))
	}

	@Test
	fun recordingsWithAMalformedRecordAreNotRewritten() {
		val path = write("copy-malformed.pbrm") {}
		val raw = byteArrayOf(ReplayFile.PLAY_FRAME.toByte(), 0, 1, 7, ReplayFile.PLAY_FRAME.toByte(), 0, 5)
		val compressed = ByteArrayOutputStream().also { bytes -> DeflaterOutputStream(bytes).use { it.write(raw) } }.toByteArray()
		val crc = CRC32().apply { update(compressed) }.value.toInt()
		val chunk = ByteBuffer.allocate(16 + compressed.size).putInt(compressed.size).putInt(crc).putInt(0).putInt(raw.size).put(compressed)
		Files.write(path, chunk.array(), StandardOpenOption.APPEND)
		assertNotRewritten(path)
	}

	@Test
	fun recordingsWithADamagedChunkTickAreNotRewritten() {
		val path = threeChunks("copy-tick.pbrm")
		moveChunk(path, 1, 128)
		assertNotRewritten(path)
	}

	@Test
	fun recordingsWithAnOverflowingTickAreNotRewritten() {
		val path = threeChunks("copy-overflow.pbrm")
		moveChunk(path, 1, Int.MAX_VALUE - 101)
		assertNotRewritten(path)
	}

	@Test
	fun clipFilesWithADamagedChunkTickAreKept() {
		for (second in listOf(100, 1000)) {
			val path = write("keep-tick-$second.clip.pbrm") { writer ->
				for (start in listOf(0, second)) {
					for (tick in start..start + 50) writer.write(if (tick == start) ReplayFile.SNAPSHOT else ReplayFile.PLAY_FRAME, tick, byteArrayOf(1))
					writer.write(ReplayFile.CLIP, start + 50, encodeClip(Clip(start, start + 50)))
				}
			}
			moveChunk(path, 0, 64)
			val info = scanRecording(path, header.protocol)
			val clip = Clip(second, second + 50)
			assertEquals(listOf(clip), info.clips)
			assert(holdsOtherClips(info, clip)) { "the clip at $second" }
		}
	}

	@Test
	fun clipFilesWithADamagedChunkAreKept() {
		val clip = Clip(0, 50)
		val info = scanRecording(damagedClips("keep-damaged.clip.pbrm"), header.protocol)
		assertEquals(listOf(clip), info.clips)
		assert(holdsOtherClips(info.withClips(info.clips, clip), clip))
	}

	@Test
	fun unknownTypeIsSkipped() {
		val path = write("unknown.pbrm") { writer ->
			writer.write(ReplayFile.PLAY_FRAME, 1, byteArrayOf(1))
			writer.write(200, 3, byteArrayOf(2, 3, 4))
			writer.write(ReplayFile.PLAY_FRAME, 4, byteArrayOf(5))
		}
		ReplayReader(path, header.protocol).use { reader ->
			assertContentEquals(byteArrayOf(1), reader.next()!!.payload)
			val after = reader.next()!!
			assertEquals(4, after.tick)
			assertContentEquals(byteArrayOf(5), after.payload)
			assertNull(reader.next())
		}
	}

	@Test
	fun lastClipPicksNewestPair() {
		val path = write("clips.pbrm") { writer ->
			writer.write(ReplayFile.MARKER, 10, byteArrayOf(ReplayFile.MARKER_START))
			writer.write(ReplayFile.MARKER, 20, byteArrayOf(ReplayFile.MARKER_STOP))
			writer.write(ReplayFile.MARKER, 30, byteArrayOf(ReplayFile.MARKER_START))
			writer.write(ReplayFile.MARKER, 45, byteArrayOf(ReplayFile.MARKER_STOP))
			writer.write(ReplayFile.PLAY_FRAME, 50, byteArrayOf(1))
		}
		assertEquals(Clip(30, 45), ReplayReader(path, header.protocol).use { it.lastClip() })
	}

	@Test
	fun lastClipRunsToEndWithoutStop() {
		val path = write("open.pbrm") { writer ->
			writer.write(ReplayFile.MARKER, 5, byteArrayOf(ReplayFile.MARKER_START))
			writer.write(ReplayFile.PLAY_FRAME, 9, byteArrayOf(1))
		}
		assertEquals(Clip(5, 9), ReplayReader(path, header.protocol).use { it.lastClip() })
	}

	@Test
	fun noMarkerMeansNoClip() {
		val path = write("none.pbrm") { it.write(ReplayFile.PLAY_FRAME, 9, byteArrayOf(1)) }
		assertNull(ReplayReader(path, header.protocol).use { it.lastClip() })
	}

	@Test
	fun clipRoundTrip() {
		val path = write("clip.pbrm") { it.write(ReplayFile.CLIP, 900, encodeClip(Clip(300, 900))) }
		ReplayReader(path, header.protocol).use { reader ->
			val record = reader.next()!!
			assertEquals(ReplayFile.CLIP, record.type)
			assertEquals(900, record.tick)
			assertEquals(Clip(300, 900), decodeClip(record.payload))
			assertNull(reader.next())
		}
	}

	@Test
	fun chatHistoryRecordsSurviveTheFile() {
		val path = write("chat.pbrm") { it.write(ReplayFile.CHAT_HISTORY, 0, byteArrayOf(4, 2)) }
		ReplayReader(path, header.protocol).use { reader ->
			val record = reader.next()!!
			assertEquals(15, record.type)
			assertEquals(listOf<Byte>(4, 2), record.payload.toList())
			assertNull(reader.next())
		}
	}

	@Test
	fun typeAfterLastIsSkipped() {
		val path = write("future.pbrm") { writer ->
			writer.write(ReplayFile.LAST_TYPE + 1, 1, byteArrayOf(1, 2))
			writer.write(ReplayFile.LAST_TYPE, 2, encodeClip(Clip(0, 2)))
		}
		ReplayReader(path, header.protocol).use { reader ->
			assertEquals(ReplayFile.LAST_TYPE, reader.next()!!.type)
			assertNull(reader.next())
		}
	}

	@Test
	fun packsAtPicksTheSetActiveAtTheTick() {
		val first = listOf(UUID(1, 1) to "a".repeat(40))
		val second = listOf(UUID(1, 1) to "b".repeat(40), UUID(2, 2) to "c".repeat(40))
		val path = write("packs.pbrm") { writer ->
			writer.write(ReplayFile.RESOURCE_PACKS, 10, encodePacks(first))
			writer.write(ReplayFile.PLAY_FRAME, 15, byteArrayOf(0))
			writer.write(ReplayFile.RESOURCE_PACKS, 20, encodePacks(second))
		}
		val setup = scanRecording(path, header.protocol).setup
		assertEquals(readSetup(path, header.protocol).map { it.tick }, setup.map { it.tick })
		assertEquals(first, packsAt(setup, 0))
		assertEquals(first, packsAt(setup, 19))
		assertEquals(second, packsAt(setup, 20))
		assertEquals(emptyList(), packsAt(emptyList(), 5))
	}

	@Test
	fun lastClipPicksClipAfterMarkers() {
		val path = write("clip-last.pbrm") { writer ->
			writer.write(ReplayFile.MARKER, 10, byteArrayOf(ReplayFile.MARKER_START))
			writer.write(ReplayFile.MARKER, 20, byteArrayOf(ReplayFile.MARKER_STOP))
			writer.write(ReplayFile.CLIP, 500, encodeClip(Clip(5, 500)))
			writer.write(ReplayFile.PLAY_FRAME, 510, byteArrayOf(1))
		}
		assertEquals(Clip(5, 500), ReplayReader(path, header.protocol).use { it.lastClip() })
	}

	@Test
	fun lastClipKeepsOpenRecordingOverClip() {
		val path = write("clip-open.pbrm") { writer ->
			writer.write(ReplayFile.MARKER, 10, byteArrayOf(ReplayFile.MARKER_START))
			writer.write(ReplayFile.CLIP, 20, encodeClip(Clip(5, 20)))
			writer.write(ReplayFile.PLAY_FRAME, 30, byteArrayOf(1))
		}
		assertEquals(Clip(10, 30), ReplayReader(path, header.protocol).use { it.lastClip() })
	}

	@Test
	fun clipSurvivesCrashBeforeChunkRoll() {
		val path = write("clip-crash.pbrm") { writer ->
			writer.write(ReplayFile.CLIP, 2, encodeClip(Clip(1, 2)))
			writer.write(ReplayFile.PLAY_FRAME, 3, byteArrayOf(1))
		}
		Files.write(path, Files.readAllBytes(path).copyOf(path.fileSize().toInt() - 3))
		assertEquals(Clip(1, 2), ReplayReader(path, header.protocol).use { it.lastClip() })
	}

	@Test
	fun scanListsClipsFromFirstSnapshot() {
		val path = write("clip-scan.pbrm") { writer ->
			writer.write(ReplayFile.SNAPSHOT, 40, byteArrayOf(1))
			writer.write(ReplayFile.CLIP, 100, encodeClip(Clip(0, 100)))
			writer.write(ReplayFile.CLIP, 120, encodeClip(Clip(0, 30)))
			writer.write(ReplayFile.MARKER, 150, byteArrayOf(ReplayFile.MARKER_START))
			writer.write(ReplayFile.MARKER, 160, byteArrayOf(ReplayFile.MARKER_STOP))
		}
		assertEquals(listOf(Clip(40, 100), Clip(150, 160)), scanRecording(path, header.protocol).clips)
	}

	@Test
	fun clipsMovedToTheirOwnFileAreNotListed() {
		val path = write("clips-moved.pbrm") { writer ->
			writer.write(ReplayFile.SNAPSHOT, 0, byteArrayOf(1))
			writer.write(ReplayFile.MARKER, 150, byteArrayOf(ReplayFile.MARKER_START))
			writer.write(ReplayFile.MARKER, 160, byteArrayOf(ReplayFile.MARKER_STOP))
			writer.write(ReplayFile.CLIP, 200, encodeClip(Clip(20, 200)))
			writer.write(ReplayFile.MARKER, 210, byteArrayOf(ReplayFile.MARKER_CLIPS_MOVED))
		}
		assertEquals(listOf(Clip(150, 160)), scanRecording(path, header.protocol).clips)
		assertEquals(Clip(150, 160), ReplayReader(path, header.protocol).use { it.lastClip() })
	}

	@Test
	fun sessionBreakRoundTrip() {
		val path = write("break.pbrm") { it.write(ReplayFile.SESSION_BREAK, 12, ByteArray(0)) }
		ReplayReader(path, header.protocol).use { reader ->
			val record = reader.next()!!
			assertEquals(ReplayFile.SESSION_BREAK, record.type)
			assertEquals(12, record.tick)
			assertEquals(0, record.payload.size)
			assertNull(reader.next())
		}
	}

	@Test
	fun clipSpansSessionBreak() {
		val path = write("break-clip.pbrm") { writer ->
			writer.write(ReplayFile.SNAPSHOT, 5, byteArrayOf(1))
			writer.write(ReplayFile.MARKER, 10, byteArrayOf(ReplayFile.MARKER_START))
			writer.write(ReplayFile.SESSION_BREAK, 100, ByteArray(0))
			writer.write(ReplayFile.SCREEN_TRANSITION, 100, "TitleScreen".toByteArray())
			writer.write(ReplayFile.CONFIG_FRAME, 300, byteArrayOf(2))
			writer.write(ReplayFile.PLAY_FRAME, 301, byteArrayOf(3))
			writer.write(ReplayFile.SNAPSHOT, 310, byteArrayOf(4))
			writer.write(ReplayFile.MARKER, 400, byteArrayOf(ReplayFile.MARKER_STOP))
		}
		assertEquals(listOf(Clip(10, 400)), scanRecording(path, header.protocol).clips)
		assertEquals(Clip(10, 400), ReplayReader(path, header.protocol).use { it.lastClip() })
	}

	@Test
	fun clipEndsInMenuAfterSessionBreak() {
		val path = write("break-open.pbrm") { writer ->
			writer.write(ReplayFile.SNAPSHOT, 5, byteArrayOf(1))
			writer.write(ReplayFile.MARKER, 10, byteArrayOf(ReplayFile.MARKER_START))
			writer.write(ReplayFile.SESSION_BREAK, 100, ByteArray(0))
			writer.write(ReplayFile.INPUT, 150, byteArrayOf(2))
		}
		assertEquals(listOf(Clip(10, 150)), scanRecording(path, header.protocol).clips)
		assertEquals(Clip(10, 150), ReplayReader(path, header.protocol).use { it.lastClip() })
	}

	@Test
	fun highlightRoundTrip() {
		val path = write("highlight.pbrm") { writer ->
			writer.write(ReplayFile.HIGHLIGHT, 7, encodeHighlight(0xFFAA00, "Combo"))
		}
		ReplayReader(path, header.protocol).use { reader ->
			val record = reader.next()!!
			assertEquals(ReplayFile.HIGHLIGHT, record.type)
			assertEquals(Highlight(7, 0xFFAA00, "Combo"), decodeHighlight(record.tick, record.payload))
			assertNull(reader.next())
		}
	}

	@Test
	fun scanListsHighlights() {
		val path = write("highlight-scan.pbrm") { writer ->
			writer.write(ReplayFile.SNAPSHOT, 1, byteArrayOf(1))
			writer.write(ReplayFile.HIGHLIGHT, 50, encodeHighlight(0xFF5555, "Kill"))
			writer.write(ReplayFile.HIGHLIGHT, 90, encodeHighlight(0x55FFFF, "Bed broken"))
		}
		val info = scanRecording(path, header.protocol)
		assertEquals(listOf(Highlight(50, 0xFF5555, "Kill"), Highlight(90, 0x55FFFF, "Bed broken")), info.highlights)
		assertEquals(emptyList(), info.clips)
	}

	private fun threeChunks(name: String) = write(name) { writer ->
		for (tick in 0 until 303) writer.write(ReplayFile.PLAY_FRAME, tick, byteArrayOf(tick.toByte()))
	}

	private fun damagedClips(name: String): Path {
		val path = write(name) { writer ->
			for (start in 0..200 step 100) {
				for (tick in start..start + 50) writer.write(ReplayFile.PLAY_FRAME, tick, byteArrayOf(tick.toByte()))
				writer.write(ReplayFile.CLIP, start + 50, encodeClip(Clip(start, start + 50)))
			}
		}
		val bytes = Files.readAllBytes(path)
		val second = chunkOffset(bytes, 1)
		bytes[second + 16] = (bytes[second + 16].toInt() xor 0x55).toByte()
		Files.write(path, bytes)
		return path
	}

	private fun readFrom(path: Path, tick: Int): List<Int> = ReplayReader(path, header.protocol).use { reader ->
		reader.skipBefore(tick + 1)
		generateSequence { reader.next()?.tick }.toList()
	}

	@Test
	fun unlistedClipsStillKeepTheFileAfterADeletion() {
		val path = write("delete-unlisted.clip.pbrm") { writer ->
			writer.write(ReplayFile.SNAPSHOT, 51, byteArrayOf(1))
			for (clip in listOf(Clip(0, 50), Clip(51, 150), Clip(300, 350))) writer.write(ReplayFile.CLIP, clip.end, encodeClip(clip))
		}
		val firstTick = scanRecording(path, header.protocol).firstTick
		copyRecords(path, path, header.protocol) { isUnlisted(it, firstTick) || it.type != ReplayFile.CLIP || decodeClip(it.payload).end > 150 }
		val left = scanRecording(path, header.protocol)
		assertEquals(listOf(Clip(300, 350)), left.clips)
		assert(holdsOtherClips(left, Clip(300, 350)))
	}

	private fun moveChunk(path: Path, index: Int, ticks: Int) {
		val bytes = Files.readAllBytes(path)
		val tick = chunkOffset(bytes, index) + 8
		ByteBuffer.wrap(bytes).run { putInt(tick, getInt(tick) + ticks) }
		Files.write(path, bytes)
	}

	private fun assertNotRewritten(path: Path) {
		val before = Files.readAllBytes(path)
		assertFailsWith<IOException> { copyRecords(path, path, header.protocol) { true } }
		assertContentEquals(before, Files.readAllBytes(path))
		assertFalse(Files.exists(path.resolveSibling("${path.fileName}.tmp")))
	}

	private fun chunkOffset(bytes: ByteArray, index: Int): Int {
		var offset = write("empty-${bytes.size}.pbrm") {}.fileSize().toInt()
		repeat(index) { offset += 16 + ByteBuffer.wrap(bytes).getInt(offset) }
		return offset
	}

	@Test
	fun voiceKeepsTrackPositionAndAudio() {
		val opus = byteArrayOf(9, 8, 7)
		val entity = decodeVoice(encodeVoice(VoiceFrame(7, "Voice chat", false, VoicePosition(UUID(3, 4), 1.5, -64.0, 9.25, 48f), opus)))
		assertEquals(7, entity.stream)
		assertEquals("Voice chat", entity.track)
		assertEquals(UUID(3, 4), entity.position?.entity)
		assertEquals(listOf(1.5, -64.0, 9.25, 48.0), entity.position!!.run { listOf(x, y, z, distance.toDouble()) })
		assertContentEquals(opus, entity.opus)
		val located = decodeVoice(encodeVoice(VoiceFrame(8, "Voice chat", false, VoicePosition(null, 2.0, 3.0, 4.0, 24f), opus))).position!!
		assertNull(located.entity)
		assertEquals(listOf(2.0, 3.0, 4.0, 24.0), listOf(located.x, located.y, located.z, located.distance.toDouble()))
		val app = encodeVoice(VoiceFrame(2, "Spotify", true, null, opus))
		assertEquals("Spotify", voiceTrack(app))
		assertEquals(true, decodeVoice(app).stereo)
		assertNull(decodeVoice(app).position)
	}

	@Test
	fun opusRoundTripKeepsSignal() {
		val pcm = ShortArray(FRAME_SAMPLES * 2) { (sin(it / 2 * 0.1) * 8000).toInt().toShort() }
		val decoder = OpusFrames.decoder(true)
		val decoded = (0 until 5).map { OpusFrames.decode(decoder, OpusFrames.encode(1, pcm, true)!!, true) }.last()
		assertEquals(pcm.size, decoded.size)
		assert(decoded.maxOf { abs(it.toInt()) } > 4000)
		assertNull(OpusFrames.encode(1, ShortArray(10), false))
	}

	private fun readAll(path: Path): List<Int> = ReplayReader(path, header.protocol).use { reader ->
		generateSequence { reader.next()?.tick }.toList()
	}

	@Test
	fun scanFindsTransfersAndBreaksAsEntries() {
		val path = write("entries.pbrm") { writer ->
			writer.write(ReplayFile.CONFIG_FRAME, 0, byteArrayOf(0))
			writer.write(ReplayFile.CONFIG_FRAME, 1, byteArrayOf(0))
			for (tick in 2 until 300) writer.write(ReplayFile.PLAY_FRAME, tick, byteArrayOf(1))
			writer.write(ReplayFile.CONFIG_FRAME, 300, byteArrayOf(0))
			for (tick in 301 until 500) writer.write(ReplayFile.PLAY_FRAME, tick, byteArrayOf(1))
			writer.write(ReplayFile.SESSION_BREAK, 500, ByteArray(0))
			writer.write(ReplayFile.CONFIG_FRAME, 520, byteArrayOf(0))
			writer.write(ReplayFile.PLAY_FRAME, 521, byteArrayOf(1))
		}
		assertEquals(listOf(0, 300, 520), scanRecording(path, header.protocol).entries)
	}

	@Test
	fun skipBeforeDropsOnlyEarlierChunks() {
		val path = write("skip.pbrm") { writer ->
			for (tick in 0 until 1000) writer.write(ReplayFile.PLAY_FRAME, tick, byteArrayOf(tick.toByte()))
		}
		ReplayReader(path, header.protocol).use { reader ->
			reader.skipBefore(650)
			val first = reader.next()!!.tick
			assert(first in 500..650) { "first record after skipping was at $first" }
			val ticks = generateSequence { reader.next() }.map { it.tick }.toList()
			assertEquals((first + 1 until 1000).toList(), ticks)
		}
		ReplayReader(path, header.protocol).use { reader ->
			reader.skipBefore(5000)
			assertEquals(1, generateSequence { reader.next() }.count { it.tick == 999 })
		}
	}

	@Test
	fun failedScansAndOtherClipsKeepTheFile() {
		fun scan(playable: Boolean, vararg clips: Clip) =
			RecordingInfo(Path.of("a.pbrm"), clips.toList(), 0, 0, FloatArray(0), emptyList(), emptyList(), playable)
		val clip = Clip(10, 20)
		assert(holdsOtherClips(scan(false), clip))
		assert(holdsOtherClips(scan(true, clip, Clip(30, 40)), clip))
		assert(!holdsOtherClips(scan(true, clip), clip))
		assert(!holdsOtherClips(null, clip))
	}

	@Test
	fun skipBeforeStopsAtATornChunk() {
		val path = write("torn-skip.pbrm") { writer ->
			for (tick in 0 until 1000) writer.write(ReplayFile.PLAY_FRAME, tick, byteArrayOf(tick.toByte()))
		}
		Files.write(path, Files.readAllBytes(path).dropLast(3).toByteArray())
		ReplayReader(path, header.protocol).use { reader ->
			reader.skipBefore(5000)
			assertNull(reader.next())
		}
		ReplayReader(path, header.protocol).use { reader ->
			reader.skipBefore(650)
			assert(reader.next()!!.tick in 500..650)
		}
	}

	@Test
	fun droppedPayloadsKeepTheirTicks() {
		val path = write("payloads.pbrm") { writer ->
			writer.write(ReplayFile.PLAY_FRAME, 3, byteArrayOf(1, 2, 3))
			writer.write(ReplayFile.SNAPSHOT, 4, byteArrayOf(4))
		}
		ReplayReader(path, header.protocol).use { reader ->
			val skipped = reader.next { type, _ -> type != ReplayFile.PLAY_FRAME }!!
			assertEquals(3, skipped.tick)
			assertEquals(0, skipped.payload.size)
			assertContentEquals(byteArrayOf(4), reader.next { type, _ -> type != ReplayFile.PLAY_FRAME }!!.payload)
		}
	}

	private fun write(name: String, block: (ReplayWriter) -> Unit): Path {
		val path = dir.resolve(name)
		ReplayWriter(path, header).use(block)
		return path
	}
}
