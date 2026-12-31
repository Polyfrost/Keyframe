package org.polyfrost.keyframe.recording

import net.minecraft.client.Minecraft
import org.polyfrost.keyframe.KeyframeConfig
import org.polyfrost.keyframe.decodeChannel
import org.polyfrost.keyframe.compat.sendOverlayMessage
//? if <1.21.1 {
/*import org.polyfrost.keyframe.compat.execute
import org.polyfrost.keyframe.compat.tick
*///?}
//? if >=1.21.11 <26.2 {
/*import org.polyfrost.keyframe.compat.map
*///?}
import org.polyfrost.keyframe.editor.TICKS_PER_SECOND
import org.polyfrost.keyframe.export.MAX_PRE_ROLL_TICKS
import org.polyfrost.keyframe.playback.packetId
import org.polyfrost.oneconfig.api.notifications.v1.Notification
import org.polyfrost.oneconfig.api.notifications.v1.NotificationAction
import org.polyfrost.oneconfig.api.notifications.v1.NotificationType
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.utils.v1.NetworkUtils
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.BitSet

internal fun mergeClip(pending: List<Clip>, clip: Clip): List<Clip> {
    val (overlapping, rest) = pending.partition { it.start <= clip.end && clip.start <= it.end }
    return rest + overlapping.fold(clip) { merged, other -> Clip(minOf(merged.start, other.start), maxOf(merged.end, other.end)) }
}

internal fun clipsAtClose(pending: List<Clip>, tick: Int): List<Clip> =
    pending.map { it.copy(end = minOf(it.end, tick)) }.filter { it.end > it.start }

private const val CLIP_TAIL_TICKS = 20
private val KEPT_BEFORE_CLIP = setOf(
    ReplayFile.SNAPSHOT,
    ReplayFile.SCREEN_TRANSITION,
    ReplayFile.SCREEN_STATE,
    ReplayFile.CHANNEL,
    ReplayFile.CHAT_HISTORY,
    ReplayFile.WINDOW_SIZE,
    ReplayFile.RESOURCE_PACKS,
    ReplayFile.CONFIG_CHANGE,
)

internal class ClipBoot(
    val login: BitSet,
    val respawn: BitSet,
    val chunk: BitSet,
    val captured: BitSet,
    val position: BitSet,
    val expand: (payload: ByteArray, tick: Int) -> List<ReplayRecord>?,
)

private class ClipWindow(val from: Int, val fromTick: Int, val to: Int, val world: List<ReplayRecord>?)

private fun clipWindows(from: Path, protocol: Int, clips: List<Clip>, boot: ClipBoot): List<ClipWindow> {
    val targets = clips.map { maxOf(it.start - MAX_PRE_ROLL_TICKS, 0) to it.end + CLIP_TAIL_TICKS }.sortedBy { it.first }
    val windows = ArrayList<ClipWindow>()
    val entries = EntryTracker()
    var boundary = 0
    var boundaryTick = 0
    var world: ReplayRecord? = null
    var worldOrdinal = 0
    var ordinal = -1
    var next = 0
    fun assign() {
        val end = targets[next++].second
        val start = world
        val expanded = start?.let { boot.expand(it.payload, it.tick) }
        windows += if (start != null && expanded != null) ClipWindow(worldOrdinal, start.tick, end, expanded) else ClipWindow(boundary, boundaryTick, end, null)
    }
    ReplayReader(from, protocol).use { reader ->
        while (next < targets.size) {
            val record = reader.next { type, _ -> type == ReplayFile.WORLD } ?: break
            ordinal++
            while (next < targets.size && record.tick > targets[next].first) assign()
            val entry = entries.isEntry(record)
            when {
                record.type == ReplayFile.SESSION_BREAK -> {
                    boundary = 0
                    boundaryTick = 0
                    world = null
                }

                entry -> {
                    boundary = ordinal
                    boundaryTick = record.tick
                    world = null
                }

                record.type == ReplayFile.WORLD -> {
                    world = record
                    worldOrdinal = ordinal
                }
            }
        }
    }
    while (next < targets.size) assign()
    return windows.fold(emptyList()) { merged, window ->
        val last = merged.lastOrNull()
        if (last != null && window.fromTick <= last.to) merged.dropLast(1) + ClipWindow(last.from, last.fromTick, maxOf(last.to, window.to), last.world)
        else merged + window
    }
}

internal fun trimClips(from: Path, to: Path, protocol: Int, clips: List<Clip>, lastTick: Int, boot: ClipBoot) {
    val windows = clipWindows(from, protocol, clips, boot)
    val temp = to.resolveSibling("${to.fileName}.tmp")
    Files.deleteIfExists(temp)
    ReplayReader(from, protocol).use { reader ->
        val writer = ReplayWriter(temp, reader.header, COPY_QUEUE_CAPACITY)
        val entries = EntryTracker()
        val config = ArrayList<ReplayRecord>()
        val login = ArrayList<ReplayRecord>()
        val respawn = ArrayList<ReplayRecord>()
        var run: MutableList<ReplayRecord>? = null
        var position: ReplayRecord? = null
        val latest = LinkedHashMap<Any, ReplayRecord>()
        var index = 0
        var ordinal = -1
        var opened = false
        fun writeAt(tick: Int, records: Collection<ReplayRecord>) = records.forEach { writer.write(it.type, tick, it.payload) }
        while (true) {
            val record = reader.next() ?: break
            ordinal++
            if (record.tick > lastTick) break
            while (index < windows.size && record.tick > windows[index].to) index++
            val window = windows.getOrNull(index)
            if (window != null && ordinal == window.from) {
                if (opened) writer.write(ReplayFile.SESSION_BREAK, record.tick, ByteArray(0))
                opened = true
                if (window.world != null) {
                    writeAt(record.tick, config)
                    writeAt(record.tick, login)
                    writeAt(record.tick, respawn)
                    position?.let { writeAt(record.tick, listOf(it)) }
                }
                writeAt(record.tick, latest.values)
                window.world?.let { writeAt(record.tick, it) }
            }
            if (entries.isEntry(record) || record.type == ReplayFile.SESSION_BREAK) {
                config.clear()
                login.clear()
                respawn.clear()
                run = null
                position = null
            }
            when (record.type) {
                ReplayFile.CONFIG_FRAME -> config += record

                ReplayFile.PLAY_FRAME -> {
                    val id = packetId(record.payload)
                    when {
                        id < 0 -> {}

                        boot.login[id] -> {
                            login.clear()
                            respawn.clear()
                            position = null
                            run = login
                        }

                        boot.respawn[id] -> {
                            respawn.clear()
                            position = null
                            run = respawn
                        }

                        boot.chunk[id] -> run = null

                        boot.position[id] -> position = record
                    }
                    if (id >= 0 && !boot.captured[id] && !boot.position[id]) run?.add(record)
                }

                in KEPT_BEFORE_CLIP -> latest[if (record.type == ReplayFile.CHANNEL) "channel:${decodeChannel(record.payload)?.first}" else record.type] = record
            }
            if (record.type == ReplayFile.MARKER) continue
            if ((window != null && ordinal >= window.from) || record.type == ReplayFile.CLIP) writer.write(record.type, record.tick, record.payload)
        }
        writer.close()
        writer.failure?.let { throw it }
    }
    Files.move(temp, to, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
}

private const val OFFER_MILLIS = 10_000L
private const val DOUBLE_TAP_TICKS = 8
private const val MARKER_COLOUR = 0xFFFFFF

object ShadowReplay {
    private class Offer(val label: String, val clip: Clip) {
        var notification: Notification? = null
    }

    private var offer: Offer? = null
    private var lastSave = Int.MIN_VALUE / 2

    var paused = false
        private set
    internal var resumedAt = 0

    val keepsClips: Boolean get() = KeyframeConfig.enabled && KeyframeConfig.shadowReplay && !paused

    fun saveLast() = save(KeyframeConfig.clipLength)

    fun save(seconds: Int) {
        val player = Minecraft.getInstance().player ?: return
        if (!KeyframeConfig.enabled || !KeyframeConfig.shadowReplay) return
        if (paused) return player.sendOverlayMessage("Shadow Replay is paused")
        val now = Recorder.currentTick
        val doubled = now - lastSave <= DOUBLE_TAP_TICKS
        lastSave = if (doubled) Int.MIN_VALUE / 2 else now
        val length = if (doubled) seconds * 2 else seconds
        val end = if (doubled) now else now + DOUBLE_TAP_TICKS
        if (Recorder.requestClip(maxOf(now - length * TICKS_PER_SECOND, resumedAt), end)) {
            player.sendOverlayMessage("Saving the last $length seconds")
        }
    }

    fun addMarker() {
        if (!Recorder.writeHighlight(MARKER_COLOUR, "Marker")) return
        Minecraft.getInstance().player?.sendOverlayMessage("Marker added")
    }

    internal fun offer(kind: HighlightKind, clip: Clip) {
        if (KeyframeConfig.autoSaveHighlights) {
            Recorder.requestClip(clip.start, clip.end)
            return
        }
        val label = kind.label.lowercase()
        val merged = offer?.let { Clip(minOf(it.clip.start, clip.start), maxOf(it.clip.end, clip.end)) } ?: clip
        val next = Offer(label, merged)
        offer?.notification?.dismiss()
        offer = next
        val keys = listOf(KeyframeConfig.acceptHighlightKey to "save", KeyframeConfig.declineHighlightKey to "skip")
            .filter { (key) -> key.isBound }
            .joinToString { (key, action) -> "${key.displayName()} to $action" }
        // Expired popups stay clickable in OneConfig's notification history, so the buttons must not touch a newer offer.
        next.notification = Notifications.builder("Keyframe", if (keys.isEmpty()) "Save the $label?" else "Save the $label? ($keys)")
            .duration(OFFER_MILLIS)
            .action(NotificationAction("Save", primary = true) { if (offer === next) acceptOffer() })
            .action("No") { if (offer === next) declineOffer() }
            .action("Don't show again") {
                if (offer === next) declineOffer()
                KeyframeConfig.stopOffering(kind)
            }
            .onDismiss { if (offer === next) offer = null }
            .send()
    }

    fun acceptOffer() {
        val accepted = offer ?: return
        offer = null
        accepted.notification?.dismiss()
        if (Recorder.requestClip(accepted.clip.start, accepted.clip.end)) {
            Minecraft.getInstance().player?.sendOverlayMessage("Saving the ${accepted.label}")
        }
    }

    fun declineOffer() {
        offer?.notification?.dismiss()
        offer = null
    }

    fun togglePause() {
        if (!KeyframeConfig.enabled) return
        paused = !paused
        if (!paused) resumedAt = Recorder.currentTick
        Minecraft.getInstance().player?.sendOverlayMessage(if (paused) "Shadow Replay paused" else "Shadow Replay resumed")
    }

    internal fun announceSaved() {
        if (!KeyframeConfig.clipNotifications) return
        Minecraft.getInstance().execute {
            Notifications.builder("Keyframe", "Saved a clip")
                .type(NotificationType.SUCCESS)
                .action("Open folder") {
                    Files.createDirectories(Recorder.clipsDirectory)
                    NetworkUtils.browseLink(Recorder.clipsDirectory.toUri().toString())
                }
                .send()
        }
    }
}
