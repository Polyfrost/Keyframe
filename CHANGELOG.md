# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.1.0] - 2026-12-31

### Added

- "Save highlights automatically" option for Shadow Replay. It saves clips of the highlight kinds you have turned on without asking first.

### Changed

- The editor's "Video settings" button is now an "Options" button.
- Recording costs a little less on every frame.
- Opening, exporting and skipping around long recordings in the editor is much faster.
- Playing back a recording in the editor stutters less every 10 seconds.
- Dragging forward along the editor timeline now shows the footage under the cursor as you drag, instead of freezing until you slow down.

### Fixed

- Zooming now shows in replays and exports on 1.8.9. Recordings made before this update do not contain the zoom.
- The Language screen now shows in replays and exports.
- On 1.8.9, buttons and sliders in replayed option screens now show the settings from the recording instead of your current ones. Key binds and recordings made before this update still show your current settings.
- Playing back a recording where you searched in Key Binds no longer crashes the game when Controlling is installed.
- Right-clicking the editor timeline now opens its menu, and dragging with the middle mouse button moves it.
- A server's resource pack no longer stays on after you close a replay of that server.
- Server resource packs removed during a recording no longer stay loaded when you watch it back.
- Exports of clips that start partway into a recording or Shadow Replay clip no longer start out of sync.
- Exporting a project again after a failed export no longer puts old footage into the video.
- Recordings made on 1.21.11 get timeline thumbnails while you record again.
- Deleting a clip from a partly damaged recording no longer deletes everything after the damaged spot.
- The export preview on 1.8.9 is no longer the wrong size when the export resolution differs from the window.
- On 1.21.11 to 26.3, sounds that only follow the master volume no longer stop when the preview moves on to the next clip.
- Recordings no longer save the Simple Voice Chat connection secret.
- Clip popups like "Save the kill?" now close when the recording ends, so saving one can no longer clip the wrong moment in the next world.
- Save on an expired clip popup in the notification list now saves the clip instead of doing nothing, or tells you if the recording has ended.
- Turning the HUD off for an export now also hides OneConfig HUDs.
- The hotbar, hearts and food are at the bottom of the replay editor and export previews again with OneConfig 1.13.0 and newer.
- Opening the editor while in a world now leaves the world first.
- Long descriptions and tooltips in the editor, like the high frame rate export warning, now wrap instead of getting cut off.
- On 1.8.9, the world no longer flickers behind the editor while thumbnails fill in during paused playback.
- Editor shortcuts no longer fire while you type in a text field, like when renaming a project.
- Memory use no longer keeps growing the longer you play with Keyframe on.
- A damaged project or editor settings file is now set aside instead of being overwritten, and the editor tells you where it is. A crash while saving no longer damages these files.
- Leaving a world or closing the editor now frees the memory Keyframe used for it.
- Closing a replay while resource packs are loading no longer leaves the loading screen stuck.
- BetterF3 now shows in the editor preview when it was open in the recording. On 1.21.1 and 1.8.9, so does the normal F3 screen.
- When a replay fails, the editor stays open and tells you, instead of showing a disconnect screen and opening again when you join a server.
- Closing the editor while in a world goes back to the game instead of the title screen.
- Simple Voice Chat's disconnected icon no longer shows in replays and exports.
- Times in the editor no longer use Arabic, Persian or similar digits when your system language does.
- Replays no longer close with "The server sent an invalid packet" when a player chat message refers to one from before the clip or skip.
- New Shadow Replay clips no longer load scoreboards and teams twice.
- The game no longer crashes when a part of an export is deleted before all of it is done. The editor tells you which part is missing.
- Exports no longer skip the start of a clip and shake at the end when the world takes a while to load.
- Exports no longer lose PolyBlur's motion blur for a moment when they wait for the world to load.
- PolyBlur's motion blur in exports on 1.8.9 now fits the frame rate of the video, not the speed of the export.
- Animated capes from BetterCloaks now play at the right speed in exports, and stop when you pause the preview.
- Turning Keyframe off now also stops the "Save the kill?" and "Save the combo?" popups, the Shadow Replay keys, and the Edit button on the 1.8.9 title screen.
- Keyboard and mouse input now allocates slightly less memory.

## [1.0.2] - 2026-12-26

### Added

- "Don't show again" button on clip popups like "Save the kill?". It turns off popups for that kind of clip, and you can turn them back on in the Shadow Replay settings.

### Fixed

- Mobs no longer end up slightly out of place after you skip around a long recording on 1.21.11 and newer.
- A lag spike while Shadow Replay saves a clip can no longer lose that clip.
- Leaving a world can no longer freeze the game for up to 30 seconds in rare cases.

## [1.0.1] - 2026-12-25

### Fixed

- Much shorter freeze every 5 minutes while recording.
- Recordings made on 26.1 to 26.3 now get timeline thumbnails while you record.

## [1.0.0] - 2026-12-25

### Added

- Support for Minecraft 1.8.9 (Ornithe), 1.21.1, 1.21.11 and 26.1 to 26.4 (Fabric).
- Recording gameplay as replays you can edit later.
  - Start, pause, stop and cancel from a keybind or the pause menu.
  - Name a recording when you stop it from the pause menu.
  - Keep recording through the main menu and across servers.
  - Records chat, screens, sounds, server resource packs and OneConfig changes.
  - Slash commands show in replays, with login passwords hidden.
  - Recording HUD with Glow, Pixelated, Blink and Dot size options.
- Voice recording for Simple Voice Chat and PolyPlus party voice.
  - Your own voice gets its own track.
  - Your microphone can be recorded as its own track too.
- Shadow Replay saves the last few seconds at any time, even when not recording.
  - Save with your clip length, or the last 15 or 30 seconds.
  - Tap the save key twice to save twice as much.
  - Add markers to find moments again on the timeline.
- Highlights offer clips of combos, kills, final kills and bed breaks.
  - Save or skip them with a key shown on the prompt.
- Editor with a library of recordings and clips.
  - Thumbnails, length and world name for each recording.
  - Timeline with clips, camera keyframes, titles, markers and audio tracks.
  - Split, trim, blade, duplicate, copy and paste, with undo and redo.
  - Blend clips into each other and cut out menus.
  - Rule-of-thirds guides in the preview.
  - Keyboard shortcuts for everything, listed with `?`.
- Camera keyframes for position, rotation, tilt and field of view.
  - Smooth, Momentum and Linear easing, or Cut to the next keyframe.
  - Eased keyframes glide into and out of player view.
  - "Path" draws the camera path, colored by speed.
- Free camera with adjustable fly speed and optional block collision.
- Titles with text, color, size, background and fades.
- Video export to MP4, MKV, MOV or WebM.
  - H.264, HEVC, AV1, VP9, ProRes and FFV1.
  - NVENC, AMF, Quick Sync, VAAPI and VideoToolbox GPU encoders.
  - Picks the fastest working encoder automatically.
  - 8-bit and 10-bit color in 4:2:0, 4:2:2 and 4:4:4.
  - Any resolution and frame rate, including bigger than the window.
  - Target a file size for uploads, or pick a quality.
  - Motion blur with adjustable samples and shutter angle.
  - Export in and out points.
  - Show or hide the HUD and hand, and scale the GUI with resolution.
  - Game sound and voice tracks in the video.
  - Videos are named after the project.
  - Installs ffmpeg for you when needed.
- Compatibility with Sodium, Polydium, Celeritas and shaders.
  - Also, OneConfig HUDs, VanillaHUD, PolyBlur, PolyPlus and Chatting.
  - Also Better Screens, OverflowAnimations, OofMod and ChatBlock.
- A stable API for other mods in `org.polyfrost.keyframe.v1`.
  - `KeyframeApi` starts, pauses, stops and cancels recordings.
  - It also plays back, opens the editor and scans recordings.
