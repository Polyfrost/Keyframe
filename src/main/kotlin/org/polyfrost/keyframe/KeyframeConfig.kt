package org.polyfrost.keyframe

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.loader.api.FabricLoader
import org.polyfrost.keyframe.editor.MAX_FRAME_RATE
import org.polyfrost.keyframe.editor.MIN_FRAME_RATE
import org.polyfrost.keyframe.editor.clampFrameRate
import org.polyfrost.keyframe.editor.settingsVersion
import org.polyfrost.keyframe.export.ColorFormat
import org.polyfrost.keyframe.export.Container
import org.polyfrost.keyframe.export.ExportSettings
import org.polyfrost.keyframe.export.SizeTarget
import org.polyfrost.keyframe.export.VideoEncoder
import org.polyfrost.keyframe.export.bestEncoder
import org.polyfrost.keyframe.playback.ScreenReplay
import org.polyfrost.keyframe.recording.HighlightKind
import org.polyfrost.keyframe.recording.Recorder
import org.polyfrost.keyframe.recording.ShadowReplay
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.annotations.Dropdown
import org.polyfrost.oneconfig.api.config.v1.annotations.Keybind
import org.polyfrost.oneconfig.api.config.v1.annotations.MasterToggle
import org.polyfrost.oneconfig.api.config.v1.annotations.Number as NumberOption
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.config.v1.annotations.Text
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.OptionWidgets
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindHelper
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind

object KeyframeConfig : Config("keyframe-standalone.json", "assets/keyframe/icon.svg", "Keyframe", Category.UTILITY) {
	@MasterToggle
	var enabled = true

	@NumberOption(title = "keyframe.config.width", unit = "px", min = 2f, max = 16384f, category = "keyframe.config.category.export")
	var width = 1920

	@NumberOption(title = "keyframe.config.height", unit = "px", min = 2f, max = 16384f, category = "keyframe.config.category.export")
	var height = 1080

	@NumberOption(title = "keyframe.config.fps", unit = "fps", min = MIN_FRAME_RATE.toFloat(), max = MAX_FRAME_RATE.toFloat(), category = "keyframe.config.category.export")
	var fps = 60

	@NumberOption(title = "keyframe.config.keyframe-interval", description = "keyframe.config.keyframe-interval.description", unit = "s", min = 0.1f, max = 60f, category = "keyframe.config.category.export")
	var keyframeInterval = 2f

	@Switch(title = "keyframe.config.auto-encoder", description = "keyframe.config.auto-encoder.description", category = "keyframe.config.category.export")
	var autoEncoder = true

	@Dropdown(
		title = "keyframe.config.encoder",
		description = "keyframe.config.encoder.description",
		options = ["H.264 (x264)", "HEVC (x265)", "AV1 (SVT-AV1)", "VP9", "H.264 (NVENC)", "HEVC (NVENC)", "AV1 (NVENC)", "H.264 (AMF)", "HEVC (AMF)", "H.264 (Quick Sync)", "HEVC (Quick Sync)", "H.264 (VAAPI)", "HEVC (VAAPI)", "H.264 (VideoToolbox)", "HEVC (VideoToolbox)", "AV1 (VAAPI)", "ProRes", "FFV1"],
		category = "keyframe.config.category.export",
	)
	var encoder = VideoEncoder.X264

	@NumberOption(title = "keyframe.config.quality", description = "keyframe.config.quality.description", min = 0f, max = 63f, category = "keyframe.config.category.export")
	var quality = 18

	@Dropdown(
		title = "keyframe.config.color-format",
		description = "keyframe.config.color-format.description",
		options = ["4:2:0 8-bit", "4:2:2 8-bit", "4:4:4 8-bit", "4:2:0 10-bit", "4:2:2 10-bit", "4:4:4 10-bit"],
		category = "keyframe.config.category.export",
	)
	var colorFormat = ColorFormat.YUV420

	@Dropdown(title = "keyframe.config.container", options = ["MP4", "MKV", "MOV", "WebM"], category = "keyframe.config.category.export")
	var container = Container.MP4

	@Dropdown(
		title = "keyframe.config.size-target",
		description = "keyframe.config.size-target.description",
		options = ["keyframe.config.size-target.option.best-quality", "keyframe.config.size-target.option.20-mb-discord", "keyframe.config.size-target.option.50-mb-nitro-basic", "keyframe.config.size-target.option.100-mb-boosted-server", "keyframe.config.size-target.option.1-gb-nitro"],
		category = "keyframe.config.category.export",
	)
	var sizeTarget = SizeTarget.BEST

	@Switch(title = "keyframe.config.motion-blur", description = "keyframe.config.motion-blur.description", category = "keyframe.config.category.export", subcategory = "keyframe.config.category.motion-blur")
	var motionBlur = false

	@NumberOption(title = "keyframe.config.blur-samples", description = "keyframe.config.blur-samples.description", min = 2f, max = 32f, category = "keyframe.config.category.export", subcategory = "keyframe.config.category.motion-blur")
	var blurSamples = 8

	@NumberOption(title = "keyframe.config.shutter-angle", description = "keyframe.config.shutter-angle.description", unit = "°", min = 15f, max = 360f, category = "keyframe.config.category.export", subcategory = "keyframe.config.category.motion-blur")
	var shutterAngle = 180

	@Text(title = "keyframe.config.output-folder", description = "keyframe.config.output-folder.description", category = "keyframe.config.category.export")
	var outputFolder = ""

	@Switch(title = "keyframe.config.audio", description = "keyframe.config.audio.description", category = "keyframe.config.category.export")
	var audio = true

	@Switch(title = "keyframe.config.hud", category = "keyframe.config.category.export")
	var hud = true

	@Switch(title = "keyframe.config.hand", category = "keyframe.config.category.export")
	var hand = true

	@Switch(title = "keyframe.config.normalize-gui-scale", description = "keyframe.config.normalize-gui-scale.description", category = "keyframe.config.category.export")
	var normalizeGuiScale = true

	@Switch(title = "keyframe.config.preview", description = "keyframe.config.preview.description", category = "keyframe.config.category.export")
	var preview = true

	@Text(title = "keyframe.config.extra-args", description = "keyframe.config.extra-args.description", category = "keyframe.config.category.export")
	var extraArgs = ""

	@Text(title = "keyframe.config.ffmpeg-path", description = "keyframe.config.ffmpeg-path.description", category = "keyframe.config.category.export")
	var ffmpegPath = ""

	@Switch(title = "keyframe.config.free-camera-collision", description = "keyframe.config.free-camera-collision.description", category = "keyframe.config.category.editor")
	var freeCameraCollision = false

	@Switch(title = "keyframe.config.record-main-menu", description = "keyframe.config.record-main-menu.description", category = "keyframe.config.category.recording")
	var recordMainMenu = true

	@Switch(title = "keyframe.config.record-voice", description = "keyframe.config.record-voice.description", category = "keyframe.config.category.recording")
	var recordVoice = true

	@Switch(title = "keyframe.config.record-microphone", description = "keyframe.config.record-microphone.description", category = "keyframe.config.category.recording")
	var recordMicrophone = false

	@Keybind(title = "keyframe.config.record-key", description = "keyframe.config.record-key.description", category = "keyframe.config.category.recording")
	var recordKey: OneConfigKeybind = KeybindHelper.builder().key(InputConstants.KEY_F9).name("keyframe.config.record-key").category("Keyframe").inScreens()
		.action(unlessTyping(Recorder::toggle)).register()

	@Switch(title = "keyframe.config.shadow-replay", description = "keyframe.config.shadow-replay.description", category = "keyframe.config.category.shadow-replay")
	var shadowReplay = true

	@Keybind(title = "keyframe.config.save-key", description = "keyframe.config.save-key.description", category = "keyframe.config.category.shadow-replay")
	var saveKey: OneConfigKeybind = KeybindHelper.builder().key(InputConstants.KEY_F8).name("keyframe.config.save-key").category("Keyframe").inScreens()
		.action(unlessTyping(ShadowReplay::saveLast)).register()

	@Keybind(title = "keyframe.config.save15-key", description = "keyframe.config.save15-key.description", category = "keyframe.config.category.shadow-replay")
	var save15Key: OneConfigKeybind = KeybindHelper.builder().name("keyframe.config.save15-key").category("Keyframe").inScreens()
		.action(unlessTyping { ShadowReplay.save(15) }).register()

	@Keybind(title = "keyframe.config.save30-key", description = "keyframe.config.save30-key.description", category = "keyframe.config.category.shadow-replay")
	var save30Key: OneConfigKeybind = KeybindHelper.builder().name("keyframe.config.save30-key").category("Keyframe").inScreens()
		.action(unlessTyping { ShadowReplay.save(30) }).register()

	@Keybind(title = "keyframe.config.pause-key", description = "keyframe.config.pause-key.description", category = "keyframe.config.category.shadow-replay")
	var pauseKey: OneConfigKeybind = KeybindHelper.builder().name("keyframe.config.pause-key").category("Keyframe").inScreens()
		.action(unlessTyping(ShadowReplay::togglePause)).register()

	@Keybind(title = "keyframe.config.marker-key", description = "keyframe.config.marker-key.description", category = "keyframe.config.category.shadow-replay")
	var markerKey: OneConfigKeybind = KeybindHelper.builder().name("keyframe.config.marker-key").category("Keyframe").inScreens()
		.action(unlessTyping(ShadowReplay::addMarker)).register()

	@Slider(title = "keyframe.config.clip-length", description = "keyframe.config.clip-length.description", min = 5f, max = 120f, step = 5f, category = "keyframe.config.category.shadow-replay")
	var clipLength = 30

	@Switch(title = "keyframe.config.clip-notifications", category = "keyframe.config.category.shadow-replay")
	var clipNotifications = true

	@Text(title = "keyframe.config.clips-folder", description = "keyframe.config.clips-folder.description", category = "keyframe.config.category.shadow-replay")
	var clipsFolder = ""

	@Keybind(title = "keyframe.config.accept-highlight-key", description = "keyframe.config.accept-highlight-key.description", category = "keyframe.config.category.shadow-replay", subcategory = "keyframe.config.category.highlights")
	var acceptHighlightKey: OneConfigKeybind = KeybindHelper.builder().key(InputConstants.KEY_Y).name("keyframe.config.accept-highlight-key").category("Keyframe").inScreens()
		.action(unlessTyping(ShadowReplay::acceptOffer)).register()

	@Keybind(title = "keyframe.config.decline-highlight-key", description = "keyframe.config.decline-highlight-key.description", category = "keyframe.config.category.shadow-replay", subcategory = "keyframe.config.category.highlights")
	var declineHighlightKey: OneConfigKeybind = KeybindHelper.builder().key(InputConstants.KEY_N).name("keyframe.config.decline-highlight-key").category("Keyframe").inScreens()
		.action(unlessTyping(ShadowReplay::declineOffer)).register()

	@Slider(title = "keyframe.config.after-highlight", description = "keyframe.config.after-highlight.description", min = 0f, max = 15f, step = 1f, category = "keyframe.config.category.shadow-replay", subcategory = "keyframe.config.category.highlights")
	var afterHighlight = 3

	@Switch(title = "keyframe.config.clip-combos", category = "keyframe.config.category.shadow-replay", subcategory = "keyframe.config.category.highlights")
	var clipCombos = true

	@Slider(title = "keyframe.config.combo-hits", description = "keyframe.config.combo-hits.description", min = 3f, max = 20f, step = 1f, category = "keyframe.config.category.shadow-replay", subcategory = "keyframe.config.category.highlights")
	var comboHits = 5

	@Switch(title = "keyframe.config.clip-kills", category = "keyframe.config.category.shadow-replay", subcategory = "keyframe.config.category.highlights")
	var clipKills = true

	@Switch(title = "keyframe.config.clip-beds", category = "keyframe.config.category.shadow-replay", subcategory = "keyframe.config.category.highlights")
	var clipBeds = false

	init {
		addCallback<Boolean>("enabled") {
			if (!it) Recorder.finish(wait = false)
			false
		}
		addCallback<VideoEncoder>("encoder") {
			if (colorFormat !in it.formats) setOption("colorFormat") { colorFormat = it.formats.first() }
			if (container !in it.codec.containers) setOption("container") { container = it.codec.containers.first() }
			false
		}
		addCallback<Boolean>("autoEncoder") { pickEncoder(auto = it); false }
		addCallback<Container>("container") { pickEncoder(container = it); false }
		addCallback<ColorFormat>("colorFormat") { pickEncoder(colorFormat = it); false }
		addCallback<SizeTarget>("sizeTarget") { pickEncoder(sizeTarget = it); false }
		listOf(
			"width", "height", "fps", "keyframeInterval", "autoEncoder", "encoder", "quality", "colorFormat", "container", "sizeTarget",
			"motionBlur", "blurSamples", "shutterAngle", "outputFolder", "audio", "hud", "hand", "normalizeGuiScale", "preview",
			"extraArgs", "ffmpegPath",
			"freeCameraCollision",
		).forEach { hideIf(it) { true } }
	}

	@OptIn(ExperimentalOneConfigUiApi::class)
	private fun setOption(name: String, set: () -> Unit) {
		set()
		OptionWidgets.refresh(getTree().getProp(name))
		settingsVersion++
	}

	internal fun stopOffering(kind: HighlightKind) {
		// A replayed click must not change the live setting.
		if (ScreenReplay.clicking) return
		when (kind) {
			HighlightKind.COMBO -> setOption("clipCombos") { clipCombos = false }
			HighlightKind.BED -> setOption("clipBeds") { clipBeds = false }
			HighlightKind.KILL, HighlightKind.FINAL_KILL -> setOption("clipKills") { clipKills = false }
		}
		save()
	}

	val frameRate: Int get() = clampFrameRate(fps)

	@Transient
	private var supportedEncoders = emptyList<VideoEncoder>()

	@OptIn(ExperimentalOneConfigUiApi::class)
	fun limitEncoders(supported: List<VideoEncoder>) {
		supportedEncoders = supported
		val property = getTree().getProp("encoder")
		val labels = property.getMetadata<Array<String>>("options")!!
		property.addMetadata("optionValues", supported)
		property.addMetadata("optionLabels", supported.map { labels[it.ordinal] })
		if (encoder !in supported) encoder = supported.first()
		pickEncoder()
		OptionWidgets.refresh(property)
		settingsVersion++
	}

	private fun pickEncoder(auto: Boolean = autoEncoder, container: Container = this.container, colorFormat: ColorFormat = this.colorFormat, sizeTarget: SizeTarget = this.sizeTarget) {
		if (!auto) return
		val best = bestEncoder(supportedEncoders, container, colorFormat, sizeTarget != SizeTarget.BEST) ?: return
		if (best != encoder) setOption("encoder") { encoder = best }
	}

	fun chosenEncoder(): VideoEncoder =
		if (autoEncoder) bestEncoder(supportedEncoders, container, colorFormat, sizeTarget != SizeTarget.BEST) ?: encoder else encoder

	fun exportSettings(): ExportSettings {
		val exports = FabricLoader.getInstance().gameDir.resolve(outputFolder.trim().ifEmpty { "keyframe/exports" })
		return ExportSettings(
			width, height, frameRate, keyframeInterval, chosenEncoder(), quality, colorFormat, container, extraArgs, audio, hud, hand, preview, ffmpegPath, exports, autoEncoder,
			blurSamples = if (motionBlur) Math.clamp(blurSamples.toLong(), 2, 32) else 1,
			shutter = Math.clamp(shutterAngle.toLong(), 15, 360) / 360f,
		)
	}
}

private fun unlessTyping(action: () -> Unit) = Runnable { if (!ScreenReplay.typing) action() }
