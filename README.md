# Keyframe

Record Minecraft exactly as you saw it, then edit and export videos without leaving the game.

![The Keyframe editor](docs/editor.png)

### Recording

- Press F9 to start or stop, or use the buttons next to the pause menu
- Pause a recording to skip the boring parts, or cancel a bad take
- Voice chat from Simple Voice Chat and PolyPlus party voice, with your own voice on a separate track
- Your microphone as its own track, if you want it
- Leaving a server doesn't end the recording, so hopping between servers gives you one replay

### Shadow Replay

Keyframe keeps the last few seconds in the background even when you aren't recording. Press F8 to save them as a clip, or tap it twice to save twice as much.

- Clip length from 5 seconds up to 2 minutes
- Extra keys for the last 15 or 30 seconds
- Pause it when you don't need it
- Drop a marker to find a moment later

It also spots combos and kills by itself and offers you the clip. Press Y to keep it or N to skip it. Bed breaks can be added to that list.

### Editor

Click "Replays" on the title screen to watch, export or edit your recordings and clips. In OneClient, use the Replays tab in the lobby. Clips can be filtered by combos, kills or beds, and anything you like goes in Favorites.

- Split clips, or cut out every moment a menu was open
- Fly around the replay with the free camera (F), with block collision if you want it
- Camera keyframes with smooth, momentum or linear paths, plus ease in, ease out or hold on each keyframe
- Glide from the player's view into a camera shot and back again
- Titles with a box or rounded background
- Draw the camera path in the world, colored by speed
- Fades between clips, and a volume for each audio track
- Playback from 0.25x to 4x
- Vertical, square and 4:3 framing, with rule-of-thirds guides
- Undo, redo and keyboard shortcuts for everything (press `?` to see them)

### Exporting

- Downloads ffmpeg for you the first time, unless you already have one that can encode on your GPU
- Uses the fastest encoder your PC has, like NVENC, AMF, Quick Sync or VideoToolbox
- Size presets that fit Discord's upload limits
- Motion blur like a real camera
- Show or hide the HUD and your hand
- Export just part of the timeline
- MP4, MKV, MOV or WebM, up to 10-bit color

## For mod developers

Other mods can start, pause, stop and cancel recordings, play them back and open the editor through `KeyframeApi` in `org.polyfrost.keyframe.v1`.

## Supported versions

- Minecraft 1.8.9 on Ornithe.
- Minecraft 1.21.1, 1.21.11 - 26.4 on Fabric.

Keyframe needs [OneConfig](https://modrinth.com/mod/oneconfig) and Fabric Language Kotlin. The Fabric builds also need Fabric API.

## Support

- Report bugs and ask questions on the [Polyfrost Discord](https://polyfrost.org/discord).
- Check [Polyfrost Status](https://status.polyfrost.org/) if a Polyfrost service is down.
