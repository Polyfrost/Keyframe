package org.polyfrost.keyframe.v1

import java.lang.reflect.Method
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals

class KeyframeApiTest {
    private fun abi(type: Class<*>): List<String> =
        (type.declaredMethods.toList() + type.declaredConstructors)
            .filter { Modifier.isPublic(it.modifiers) }
            .map { member ->
                val returns = (member as? Method)?.returnType?.typeName ?: "<init>"
                "${if (Modifier.isStatic(member.modifiers)) "static " else ""}$returns ${member.name}(${member.parameterTypes.joinToString { it.typeName }})"
            }
            .sorted()

    @Test
    fun `v1 ABI never changes`() {
        val message = "The Keyframe v1 API changed. Other mods, PolyPlus among them, call it and will break. Restore the old signatures and put the new ones in a v2 package."
        assertFrozen(
            listOf(
                "static boolean canRecord()",
                "static boolean isPaused()",
                "static boolean isRecording()",
                "static boolean isReplaying()",
                "static int recordedTicks()",
                "static java.nio.file.Path clipsDirectory()",
                "static java.nio.file.Path recordingsDirectory()",
                "static org.polyfrost.keyframe.v1.RecordingSummary scan(java.nio.file.Path, int)",
                "static void cancelRecording()",
                "static void openEditor()",
                "static void openEditor(java.nio.file.Path)",
                "static void play(java.nio.file.Path)",
                "static void togglePause()",
                "static void toggleRecording()",
            ),
            abi(KeyframeApi::class.java),
            message,
        )
        assertFrozen(
            listOf(
                "boolean isPlayable()",
                "byte[] getThumbnailJpeg()",
                "int getDurationTicks()",
                "java.lang.String getName()",
            ),
            abi(RecordingSummary::class.java),
            message,
        )
    }

    private fun assertFrozen(frozen: List<String>, actual: List<String>, message: String) =
        assertEquals(emptyList(), frozen - actual.toSet(), message)
}
