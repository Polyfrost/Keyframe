package org.polyfrost.keyframe.playback

import org.polyfrost.keyframe.recording.ReplayFile
import org.polyfrost.keyframe.recording.ReplayRecord
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.toShareCode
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

	@Test
	fun restoringKeepsEditsMadeDuringTheReplay() {
		val combos = Properties.simple("clipCombos", null, null, true)
		val width = Properties.simple("width", null, null, 1920)
		val hits = Properties.simple("comboHits", null, null, 5)
		val tree = Tree.tree("test.json").put(combos, width, Tree.tree("nested").put(hits))
		fun code(value: Boolean) = Tree.tree("test.json").put(Properties.simple("clipCombos", null, null, value)).toShareCode("")

		val live = LiveConfig(tree)
		live.show(code(false))
		live.shown()
		assertEquals(false, combos.get())

		width.set(1280)
		hits.set(8)
		live.keepEdits()
		live.show(code(false))
		live.shown()
		live.restore()
		assertEquals(listOf<Any?>(true, 1280, 8), listOf(combos.get(), width.get(), hits.get()))
	}

	@Test
	fun editingARecordedSettingOutlivesLaterRecordedChanges() {
		val hits = Properties.simple("comboHits", null, null, 5)
		val live = LiveConfig(Tree.tree("test.json").put(hits))
		fun show(value: Int) {
			live.keepEdits()
			live.show(Tree.tree("test.json").put(Properties.simple("comboHits", null, null, value)).toShareCode(""))
			live.shown()
		}
		show(10)
		hits.set(12)
		show(15)
		live.restore()
		assertEquals(12, hits.get())
	}
}
