package org.polyfrost.keyframe.v1;

import org.polyfrost.keyframe.editor.Editor;
import org.polyfrost.keyframe.playback.Keyframe;
import org.polyfrost.keyframe.recording.Recorder;
import org.polyfrost.keyframe.recording.RecordingInfo;
import org.polyfrost.keyframe.recording.RecordingScanKt;
import org.polyfrost.keyframe.recording.Thumbnail;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Static entry points for other mods to control Keyframe recording and playback and read its recordings.
 *
 * @since 1.0.0-rc.24
 */
@SuppressWarnings("PreferKotlin") // API compatibility
public final class KeyframeApi {
	private KeyframeApi() {
	}

	/**
	 * Returns whether a recording is running. Stays {@code true} while the recording is paused.
	 *
	 * @return {@code true} if a recording is running
	 * @since 1.0.0-rc.24
	 */
	public static boolean isRecording() {
		return Recorder.INSTANCE.getRecording();
	}

	/**
	 * Returns whether the current recording is paused.
	 *
	 * @return {@code true} if a recording is running and paused
	 * @see #togglePause()
	 * @since 1.0.0-rc.24
	 */
	public static boolean isPaused() {
		return Recorder.INSTANCE.getPaused();
	}

	/**
	 * Returns whether Keyframe has a replay file open, so {@link #toggleRecording()} can start a recording. This is
	 * {@code true} while connected to a world or server. It stays {@code true} on the title screen after leaving a
	 * world mid-recording when "Keep recording through the main menu" is on.
	 *
	 * @return {@code true} if a recording can be started
	 * @since 1.0.0-rc.24
	 */
	public static boolean canRecord() {
		return Recorder.INSTANCE.getWriting();
	}

	/**
	 * Returns how many ticks the current recording has captured, leaving out paused time. There are 20 ticks per
	 * second. The count resets when a new recording starts and keeps its last value after the recording stops.
	 *
	 * @return the recorded length in ticks
	 * @since 1.0.0-rc.24
	 */
	public static int recordedTicks() {
		return Recorder.INSTANCE.getRecordedTicks();
	}

	/**
	 * Starts a recording, or stops the running one. Does nothing when {@link #canRecord()} is {@code false}. In a
	 * world, a stopped recording is saved when the player leaves; on the title screen it is saved straight away.
	 * Call on the client thread.
	 *
	 * @since 1.0.0-rc.24
	 */
	public static void toggleRecording() {
		Recorder.INSTANCE.toggle();
	}

	/**
	 * Pauses the running recording, or resumes it if paused. Does nothing when no recording is running. Call on the
	 * client thread.
	 *
	 * @see #isPaused()
	 * @since 1.0.0-rc.24
	 */
	public static void togglePause() {
		Recorder.INSTANCE.togglePause();
	}

	/**
	 * Stops the running recording and drops what it captured. Does nothing when no recording is running. Call on
	 * the client thread.
	 *
	 * @since 1.0.0-rc.24
	 */
	public static void cancelRecording() {
		Recorder.INSTANCE.cancel();
	}

	/**
	 * Returns the folder Keyframe saves recordings to. The folder may not exist yet.
	 *
	 * @return the recordings folder
	 * @since 1.0.0-rc.24
	 */
	public static Path recordingsDirectory() {
		return Recorder.INSTANCE.getDirectory();
	}

	/**
	 * Returns the folder Keyframe saves clips to, including Shadow Replay saves. Players can change it with the
	 * Clips folder option. The folder may not exist yet.
	 *
	 * @return the clips folder
	 * @since 1.0.0-rc.24
	 */
	public static Path clipsDirectory() {
		return Recorder.INSTANCE.getClipsDirectory();
	}

	/**
	 * Returns whether Keyframe is playing back a recording.
	 *
	 * @return {@code true} during playback
	 * @since 1.0.0-rc.24
	 */
	public static boolean isReplaying() {
		return Keyframe.INSTANCE.getActive();
	}

	/**
	 * Starts playing back a recording. Finishes any recording in progress first. Call on the client thread, from
	 * outside a world. Check {@link RecordingSummary#isPlayable()} first.
	 *
	 * @param recording a {@code .pbrm} file from {@link #recordingsDirectory()} or {@link #clipsDirectory()}
	 * @throws IllegalStateException if a world is loaded, a replay is already running, or the file has no recorded
	 *                               clip
	 * @since 1.0.0-rc.24
	 */
	public static void play(Path recording) {
		Keyframe.INSTANCE.start(recording);
	}

	/**
	 * Opens Keyframe's list of replays, which leads to the player and the editor. Finishes any recording in progress and
	 * leaves the current world first. Call on the client thread.
	 *
	 * @since 1.0.0-rc.24
	 */
	public static void openEditor() {
		Editor.INSTANCE.open();
	}

	/**
	 * Opens a recording in Keyframe's player, in a project that holds only that recording. The open project, or a
	 * saved one named after the recording, is used if it holds nothing else; otherwise a new one is started, which is
	 * saved on its first edit. Other saved projects are left as they are. Finishes any recording in progress and
	 * leaves the current world first. Call on the client thread.
	 *
	 * @param recording a {@code .pbrm} file from {@link #recordingsDirectory()} or {@link #clipsDirectory()}
	 * @since 1.0.0-rc.24
	 */
	public static void openEditor(Path recording) {
		Editor.INSTANCE.open(recording);
	}

	/**
	 * Opens one clip of a recording in Keyframe's player. Works like {@link #openEditor(Path)}, but leaves out the
	 * other clips in the file. If no playable clip in the file starts at or contains {@code startTick}, the list of
	 * replays opens with an error instead. A {@code startTick} of {@code -1} opens the whole file, like
	 * {@link #openEditor(Path)}. Call on the client thread.
	 *
	 * @param recording a {@code .pbrm} file from {@link #recordingsDirectory()} or {@link #clipsDirectory()}
	 * @param startTick the clip's {@link RecordingSummary#getStartTick()} from {@link #scanClips(Path, int)}, or
	 *                  {@code -1} for the whole file
	 * @since 1.0.3
	 */
	public static void openEditor(Path recording, int startTick) {
		Editor.INSTANCE.open(recording, startTick);
	}

	/**
	 * Reads a recording file and summarizes it. This reads the whole file, so call it off the client thread. A file
	 * that can't be read comes back as an unplayable summary with no duration.
	 *
	 * @param recording       a {@code .pbrm} file
	 * @param protocolVersion the game's network protocol version; recordings made on a different one are not
	 *                        playable
	 * @return a summary of the recording
	 * @since 1.0.0-rc.24
	 */
	public static RecordingSummary scan(Path recording, int protocolVersion) {
		RecordingInfo info = RecordingScanKt.scanRecording(recording, protocolVersion);
		String name = Editor.INSTANCE.savedName(recording);
		return summarize(info, name != null ? name : RecordingScanKt.recordingLabel(recording), Math.max(info.getLastTick() - info.getFirstTick(), 0));
	}

	/**
	 * Reads a recording file and summarizes each clip in it, in the order they were recorded. Keyframe saves every
	 * Shadow Replay clip from one session into the same file, so a file can hold several. This reads the whole file, so
	 * call it off the client thread. A file with nothing to split, one that can't be read, or the one Keyframe is still
	 * recording into comes back as one summary, like {@link #scan(Path, int)}. A clip's duration leaves out paused time.
	 *
	 * @param recording       a {@code .pbrm} file
	 * @param protocolVersion the game's network protocol version; recordings made on a different one are not
	 *                        playable
	 * @return a summary of each clip, never empty
	 * @see #openEditor(Path, int)
	 * @since 1.0.3
	 */
	public static List<RecordingSummary> scanClips(Path recording, int protocolVersion) {
		if (Recorder.INSTANCE.isWriting(recording)) return List.of(scan(recording, protocolVersion));
		Map<String, String> names = Editor.INSTANCE.savedNames();
		return RecordingScanKt.scanRecording(recording, protocolVersion).splitClips().stream()
			.map(info -> summarize(info, Editor.INSTANCE.label(info, names), info.getLength()))
			.toList();
	}

	private static RecordingSummary summarize(RecordingInfo info, String name, int durationTicks) {
		Thumbnail cover = info.getCover();
		return new RecordingSummary(
			name,
			info.getPlayable(),
			durationTicks,
			cover == null ? null : cover.getJpeg(),
			info.getClip() == null ? -1 : info.getStartTick()
		);
	}
}
