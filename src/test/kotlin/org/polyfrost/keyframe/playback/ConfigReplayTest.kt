package org.polyfrost.keyframe.playback

import org.polyfrost.keyframe.recording.ReplayFile
import org.polyfrost.keyframe.recording.ReplayRecord
import kotlin.test.Test
import kotlin.test.assertEquals

class ConfigReplayTest {
    @Test
    fun changeRoundTrip() {
        val change = decodeConfigChange(ReplayRecord(ReplayFile.CONFIG_CHANGE, 9, encodeConfigChange("highlight.json", "red", "white")))!!
        assertEquals(listOf(9, "highlight.json", "red", "white"), listOf(change.tick, change.tree, change.before, change.after))
    }

    @Test
    fun walkingUndoesAndRedoesChanges() {
        val changes = listOf(ConfigChange(10, "a", "red", "white"), ConfigChange(20, "a", "white", "blue"))
        val seen = ArrayList<String>()
        var applied = walkConfigChanges(changes, changes.size, Int.MIN_VALUE) { _, code -> seen += code }
        assertEquals(listOf("white", "red"), seen)
        assertEquals(0, applied)
        seen.clear()
        applied = walkConfigChanges(changes, applied, 25) { _, code -> seen += code }
        assertEquals(listOf("white", "blue"), seen)
        seen.clear()
        applied = walkConfigChanges(changes, applied, 15) { _, code -> seen += code }
        assertEquals(listOf("white"), seen)
        assertEquals(1, applied)
    }
}
