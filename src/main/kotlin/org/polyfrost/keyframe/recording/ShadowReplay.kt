package org.polyfrost.keyframe.recording

import net.minecraft.client.Minecraft
import org.polyfrost.keyframe.KeyframeConfig
import org.polyfrost.keyframe.compat.sendOverlayMessage
//? if <1.21.1 {
/*import org.polyfrost.keyframe.compat.execute
import org.polyfrost.keyframe.compat.tick
*///?}
//? if >=1.21.11 <26.2 {
/*import org.polyfrost.keyframe.compat.map
*///?}
import org.polyfrost.keyframe.editor.TICKS_PER_SECOND
import org.polyfrost.oneconfig.api.notifications.v1.Notification
import org.polyfrost.oneconfig.api.notifications.v1.NotificationAction
import org.polyfrost.oneconfig.api.notifications.v1.NotificationType
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.utils.v1.NetworkUtils
import java.nio.file.Files

internal fun mergeClip(pending: List<Clip>, clip: Clip): List<Clip> {
	val (overlapping, rest) = pending.partition { it.start <= clip.end && clip.start <= it.end }
	return rest + overlapping.fold(clip) { merged, other -> Clip(minOf(merged.start, other.start), maxOf(merged.end, other.end)) }
}

internal fun clipsAtClose(pending: List<Clip>, tick: Int): List<Clip> =
	pending.map { it.copy(end = minOf(it.end, tick)) }.filter { it.end > it.start }

private const val OFFER_MILLIS = 10_000L
private const val DOUBLE_TAP_TICKS = 8
private const val MARKER_COLOUR = 0xFFFFFF

object ShadowReplay {
	private class Offer(val label: String, val clip: Clip) {
		lateinit var notification: Notification
	}

	private var offer: Offer? = null
	private var lastSave = Int.MIN_VALUE / 2

	var paused = false
		private set
	internal var resumedAt = 0

	val keepsClips: Boolean get() = KeyframeConfig.shadowReplay && !paused

	fun saveLast() = save(KeyframeConfig.clipLength)

	fun save(seconds: Int) {
		val player = Minecraft.getInstance().player ?: return
		if (paused) return player.sendOverlayMessage("Shadow Replay is paused")
		if (!KeyframeConfig.shadowReplay) return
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

	internal fun offer(label: String, clip: Clip) {
		val merged = offer?.let { Clip(minOf(it.clip.start, clip.start), maxOf(it.clip.end, clip.end)) } ?: clip
		val next = Offer(label, merged)
		offer?.notification?.dismiss()
		offer = next
		next.notification = Notifications.builder("Keyframe", "Save the $label?")
			.duration(OFFER_MILLIS)
			.action(NotificationAction("Save", primary = true, onClick = ::acceptOffer))
			.action("No", ::declineOffer)
			.onDismiss { if (offer === next) offer = null }
			.send()
	}

	fun acceptOffer() {
		val accepted = offer ?: return
		offer = null
		accepted.notification.dismiss()
		if (Recorder.requestClip(accepted.clip.start, accepted.clip.end)) {
			Minecraft.getInstance().player?.sendOverlayMessage("Saving the ${accepted.label}")
		}
	}

	fun declineOffer() {
		offer?.notification?.dismiss()
		offer = null
	}

	fun togglePause() {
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
