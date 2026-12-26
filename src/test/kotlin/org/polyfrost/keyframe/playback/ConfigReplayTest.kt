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

	private fun code(id: String, value: Any) = Tree.tree("test.json").put(Properties.simple(id, null, null, value)).toShareCode("")

	@Test
	fun restoringKeepsEditsMadeDuringTheReplay() {
		val combos = Properties.simple("clipCombos", null, null, true)
		val width = Properties.simple("width", null, null, 1920)
		val hits = Properties.simple("comboHits", null, null, 5)
		val live = LiveConfig(Tree.tree("test.json").put(combos, width, Tree.tree("nested").put(hits)))
		live.show(listOf(code("clipCombos", false)))
		assertEquals(false, combos.get())

		width.set(1280)
		hits.set(8)
		live.show(listOf(code("clipCombos", false)))
		live.restore()
		assertEquals(listOf<Any?>(true, 1280, 8), listOf(combos.get(), width.get(), hits.get()))
	}

	@Test
	fun editingARecordedSettingOutlivesLaterRecordedChanges() {
		val hits = Properties.simple("comboHits", null, null, 5)
		val live = LiveConfig(Tree.tree("test.json").put(hits))
		live.show(listOf(code("comboHits", 10)))
		hits.set(12)
		live.show(listOf(code("comboHits", 15)))
		live.restore()
		assertEquals(12, hits.get())
	}

	@Test
	fun restoringBringsBackAListTheRecordingCleared() {
		val sizes = Properties.simple("sizes", null, null, arrayListOf(1, 2))
		val live = LiveConfig(Tree.tree("test.json").put(sizes))
		live.show(listOf(code("sizes", arrayListOf<Int>())))
		assertEquals<Any?>(emptyList<Int>(), sizes.get())
		live.restore()
		assertEquals<Any?>(listOf(1, 2), sizes.get())
	}

	@Test
	fun restoringUndoesWhatCallbacksOfRecordedSettingsChanged() {
		val dependent = Properties.simple("dependent", null, null, 3)
		val mode = Properties.simple("mode", null, null, 0)
		mode.addCallback { value -> dependent.set(value * 7); false }
		val live = LiveConfig(Tree.tree("test.json").put(dependent, mode))
		live.show(listOf(code("mode", 1)))
		assertEquals(7, dependent.get())
		live.restore()
		assertEquals(listOf<Any?>(3, 0), listOf(dependent.get(), mode.get()))
	}

	@Test
	fun settingsWithTheSameIdAreKeptApart() {
		val outer = Properties.simple("enabled", null, null, true)
		val inner = Properties.simple("enabled", null, null, true)
		val live = LiveConfig(Tree.tree("test.json").put(outer, Tree.tree("nested").put(inner)))
		live.show(listOf(code("enabled", false)))
		inner.set(false)
		live.restore()
		assertEquals(listOf<Any?>(true, false), listOf(outer.get(), inner.get()))
	}

	@Test
	fun aFailingGetterDoesNotStopTheRestore() {
		val on = Properties.simple("on", null, null, true)
		val fragile = Properties.functional({ check(on.get() == true); 4 }, { }, "fragile", null, null, Int::class.javaObjectType)
		val live = LiveConfig(Tree.tree("test.json").put(fragile, on))
		live.show(listOf(code("on", false)))
		live.restore()
		assertEquals(true, on.get())
	}
}
