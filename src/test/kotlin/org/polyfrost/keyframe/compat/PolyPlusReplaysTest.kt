package org.polyfrost.keyframe.compat

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

class PolyPlusReplaysTest {
	private fun type(name: String) = Class.forName("org.polyfrost.keyframe.$name", false, javaClass.classLoader)

	@Test
	fun `methods PolyPlus reflects on keep their signatures`() {
		val recorder = type("recording.Recorder")
		listOf("getRecording", "getWriting", "getCurrentTick", "getDirectory", "getClipsDirectory", "toggle").forEach { recorder.getMethod(it) }
		val keyframe = type("playback.Keyframe")
		keyframe.getMethod("getActive")
		assertEquals(
			listOf(Path::class.java, type("export.ExportSettings"), type("recording.Clip"), Boolean::class.javaPrimitiveType),
			keyframe.methods.single { it.name == "start" && it.parameterCount == 4 }.parameterTypes.toList(),
		)
		val scan = type("recording.RecordingScanKt")
		scan.getMethod("scanRecording", Path::class.java, Int::class.javaPrimitiveType)
		scan.getMethod("recordingLabel", Path::class.java)
		type("editor.Editor").getMethod("open")
	}
}
