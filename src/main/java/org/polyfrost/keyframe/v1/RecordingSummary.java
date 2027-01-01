package org.polyfrost.keyframe.v1;

import org.jspecify.annotations.Nullable;

/**
 * A summary of a recording file or one clip in it, returned by {@link KeyframeApi#scan(java.nio.file.Path, int)} and
 * {@link KeyframeApi#scanClips(java.nio.file.Path, int)}.
 *
 * @since 1.0.0-rc.24
 */
@SuppressWarnings("PreferKotlin") // API compatibility
public final class RecordingSummary {
	private final String name;
	private final boolean playable;
	private final int durationTicks;
	private final byte @Nullable [] thumbnailJpeg;
	private final int startTick;

	RecordingSummary(String name, boolean playable, int durationTicks, byte @Nullable [] thumbnailJpeg, int startTick) {
		this.name = name;
		this.playable = playable;
		this.durationTicks = durationTicks;
		this.thumbnailJpeg = thumbnailJpeg;
		this.startTick = startTick;
	}

	/**
	 * Returns the name the player gave the recording in the editor, or a label built from when it was recorded.
	 *
	 * @return the display name
	 * @since 1.0.0-rc.24
	 */
	public String getName() {
		return name;
	}

	/**
	 * Returns whether this game version can play the recording.
	 *
	 * @return {@code true} if {@link KeyframeApi#play(java.nio.file.Path)} can open it
	 * @since 1.0.0-rc.24
	 */
	public boolean isPlayable() {
		return playable;
	}

	/**
	 * Returns the recording's length in ticks, from its first tick to its last. From scanClips, paused time is left out.
	 * There are 20 ticks per second.
	 *
	 * @return the length in ticks
	 * @since 1.0.0-rc.24
	 */
	public int getDurationTicks() {
		return durationTicks;
	}

	/**
	 * Returns a JPEG thumbnail from the middle of the recording.
	 *
	 * @return the JPEG bytes, or {@code null} if the recording has none
	 * @since 1.0.0-rc.24
	 */
	public byte @Nullable [] getThumbnailJpeg() {
		return thumbnailJpeg;
	}

	/**
	 * Returns the tick this starts at in its file. It tells the clips of one file apart. A summary of the whole file, as
	 * from {@link KeyframeApi#scan(java.nio.file.Path, int)}, returns {@code -1}, and {@code openEditor} opens it whole
	 * even if the file has since been split into clips.
	 *
	 * @return the start tick, or {@code -1} for the whole file
	 * @see KeyframeApi#openEditor(java.nio.file.Path, int)
	 * @since 1.0.3
	 */
	public int getStartTick() {
		return startTick;
	}
}
