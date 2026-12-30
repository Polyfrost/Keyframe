package org.polyfrost.keyframe.export

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExportProgressTest {
	private fun rendering(
		clip: Int = 1,
		clips: Int = 3,
		clipFrame: Int = 252,
		clipFrames: Int = 600,
		finishedFrames: Int = 420,
		totalFrames: Int = 1800,
		fps: Double = 12.5,
		waiting: Boolean = false,
		timings: String? = "12.5 fps, render 40 ms, readback 20 ms, ffmpeg 10 ms",
	) = progressLines(ExportStage.RENDERING, clip, clips, clipFrame, clipFrames, finishedFrames, totalFrames, 0, 0, fps, waiting, timings)

	@Test
	fun `rendering shows clip and whole export estimates separately`() {
		assertEquals(
			listOf(
				"Rendering clip 2 of 3",
				"This clip: 42% done (252/600 frames), 0:28 left",
				"Whole export: 37% done (672/1800 frames), 1:30 left",
				"12.5 fps, render 40 ms, readback 20 ms, ffmpeg 10 ms",
			),
			rendering(),
		)
	}

	@Test
	fun `single clip shows one estimate only`() {
		assertEquals(
			listOf(
				"Rendering",
				"Video: 25% done (750/3000 frames), 3:00 left",
				"12.5 fps, render 40 ms, readback 20 ms, ffmpeg 10 ms",
			),
			rendering(clip = 0, clips = 1, clipFrame = 750, clipFrames = 3000, finishedFrames = 0, totalFrames = 3000),
		)
	}

	@Test
	fun `estimates are omitted until a rate exists`() {
		val lines = rendering(fps = 0.0, timings = null)
		assertTrue(lines.none { "left" in it })
		assertEquals("Rendering clip 2 of 3", lines.first())
	}

	@Test
	fun `waiting for chunks keeps the placement`() {
		val lines = rendering(waiting = true, clipFrame = 0, finishedFrames = 0, fps = 0.0, timings = null)
		assertEquals("Rendering clip 2 of 3", lines[0])
		assertEquals("Waiting for chunks", lines[1])
		assertEquals("This clip: 0% done (0/600 frames)", lines[2])
	}

	@Test
	fun `preparing shows warm up and completed clips`() {
		assertEquals(
			listOf("Preparing clip 2 of 3", "Warm-up: 45% (150/330 frames)", "All clips: 23% done (420/1800 frames)"),
			progressLines(ExportStage.PREPARING, 1, 3, 0, 600, 420, 1800, 150, 330, 0.0),
		)
	}

	@Test
	fun `preparing without warm up frames starts the render`() {
		assertEquals(listOf("Preparing export", "Starting the render"), progressLines(ExportStage.PREPARING, 0, 1, 0, 120, 0, 120, 0, 0, 0.0))
	}

	@Test
	fun `banner names the stage and scope`() {
		assertEquals("Preparing clip 2 of 3…", progressBanner(ExportStage.LOADING, 1, 3, 0, 600, 420, 1800, 0, 0, 0.0, 2))
		assertEquals("Preparing clip 2 of 3… warm-up 45%", progressBanner(ExportStage.PREPARING, 1, 3, 0, 600, 420, 1800, 150, 330, 0.0, 4))
		assertEquals("Rendering clip 2 of 3 — 42% of clip, 37% of export, 1:30 left", progressBanner(ExportStage.RENDERING, 1, 3, 252, 600, 420, 1800, 0, 0, 12.5, 40))
		assertEquals("Rendering — 25% done, 3:00 left", progressBanner(ExportStage.RENDERING, 0, 1, 750, 3000, 0, 3000, 0, 0, 12.5, 40))
		assertEquals("Finishing clip 2 of 3 — saving audio and video…", progressBanner(ExportStage.FINISHING, 1, 3, 600, 600, 420, 1800, 0, 0, 12.5, 60))
		assertEquals("Joining 3 clips… 0:12", progressBanner(ExportStage.JOINING, 2, 3, 600, 600, 1200, 1800, 0, 0, 12.5, 12))
		assertEquals("Saving the video…", progressBanner(ExportStage.JOINING, 0, 1, 600, 600, 0, 600, 0, 0, 12.5, 0))
	}

	@Test
	fun `durations pass one hour cleanly`() {
		assertEquals("0:00", formatLeft(-5))
		assertEquals("3:00", formatLeft(180))
		assertEquals("59:59", formatLeft(3599))
		assertEquals("1:02:03", formatLeft(3723))
	}

	@Test
	fun `progress clamps bad input`() {
		assertEquals(0, percentDone(1, 0))
		assertEquals(100, percentDone(3, 2))
		assertEquals(null, leftSeconds(10, 0.0))
		assertEquals(null, leftSeconds(0, 12.5))
		assertEquals(2, leftSeconds(25, 12.5))
		assertEquals("Warm-up: 100% (330/330 frames)", progressLines(ExportStage.PREPARING, 0, 1, 0, 100, 0, 100, 400, 330, 0.0)[1])
	}
}
