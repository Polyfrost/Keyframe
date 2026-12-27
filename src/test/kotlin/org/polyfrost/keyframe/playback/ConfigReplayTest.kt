package org.polyfrost.keyframe.playback

import org.polyfrost.compose.render.PolyColor
import org.polyfrost.keyframe.recording.ReplayFile
import org.polyfrost.keyframe.recording.ReplayRecord
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.applyShareCode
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

	private fun LiveConfig.show(code: String) {
		val before = keepEdits()
		tree.applyShareCode(code, "")
		shown(before)
	}

	private class Fields {
		var color = PolyColor.rgba(255, 0, 0, 255)
		var names = arrayListOf("mine")
		var sizes = intArrayOf(1, 2)
	}

	@Test
	fun fieldsWrittenInPlaceAreRestored() {
		val fields = Fields()
		val tree = Tree.tree("test.json")
		for (name in listOf("color", "names", "sizes")) tree.put(Properties.field<Any>(null, null, Fields::class.java.getDeclaredField(name), fields))
		val live = LiveConfig(tree)
		live.show(code("color", PolyColor.rgba(0, 255, 0, 255)))
		live.show(code("names", arrayListOf("recorded")))
		live.show(code("sizes", intArrayOf(3, 4)))
		assertEquals(PolyColor.rgba(0, 255, 0, 255).rawArgb, fields.color.rawArgb)
		assertEquals(listOf("recorded"), fields.names)
		assertEquals(listOf(3, 4), fields.sizes.toList())
		live.restore()
		assertEquals(PolyColor.rgba(255, 0, 0, 255).rawArgb, fields.color.rawArgb)
		assertEquals(listOf("mine"), fields.names)
		assertEquals(listOf(1, 2), fields.sizes.toList())
	}

	@Test
	fun restoringKeepsEditsMadeDuringTheReplay() {
		val combos = Properties.simple("clipCombos", null, null, true)
		val width = Properties.simple("width", null, null, 1920)
		val hits = Properties.simple("comboHits", null, null, 5)
		val live = LiveConfig(Tree.tree("test.json").put(combos, width, Tree.tree("nested").put(hits)))
		live.show(code("clipCombos", false))
		assertEquals(false, combos.get())

		width.set(1280)
		hits.set(8)
		live.show(code("clipCombos", false))
		live.restore()
		assertEquals(listOf<Any?>(true, 1280, 8), listOf(combos.get(), width.get(), hits.get()))
	}

	@Test
	fun editingARecordedSettingOutlivesLaterRecordedChanges() {
		val hits = Properties.simple("comboHits", null, null, 5)
		val live = LiveConfig(Tree.tree("test.json").put(hits))
		live.show(code("comboHits", 10))
		hits.set(12)
		live.show(code("comboHits", 15))
		live.restore()
		assertEquals(12, hits.get())
	}

	@Test
	fun editingBackToTheRecordedValueIsKept() {
		val hits = Properties.simple("comboHits", null, null, 5)
		val live = LiveConfig(Tree.tree("test.json").put(hits))
		live.show(code("comboHits", 10))
		hits.set(12)
		assertEquals<Any?>(12, live.withLiveValues { hits.get() })
		hits.set(10)
		live.restore()
		assertEquals(10, hits.get())
	}

	@Test
	fun restoringBringsBackAListTheRecordingCleared() {
		val sizes = Properties.simple("sizes", null, null, arrayListOf(1, 2))
		val live = LiveConfig(Tree.tree("test.json").put(sizes))
		live.show(code("sizes", arrayListOf<Int>()))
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
		live.show(code("mode", 1))
		assertEquals(7, dependent.get())
		live.restore()
		assertEquals(listOf<Any?>(3, 0), listOf(dependent.get(), mode.get()))
	}

	@Test
	fun settingsWithTheSameIdAreKeptApart() {
		val outer = Properties.simple("enabled", null, null, true)
		val inner = Properties.simple("enabled", null, null, true)
		val live = LiveConfig(Tree.tree("test.json").put(outer, Tree.tree("nested").put(inner)))
		live.show(code("enabled", false))
		inner.set(false)
		live.restore()
		assertEquals(listOf<Any?>(true, false), listOf(outer.get(), inner.get()))
	}

	@Test
	fun aFailingGetterDoesNotStopTheRestore() {
		val on = Properties.simple("on", null, null, true)
		val fragile = Properties.functional({ check(on.get() == true); 4 }, { }, "fragile", null, null, Int::class.javaObjectType)
		val live = LiveConfig(Tree.tree("test.json").put(fragile, on))
		live.show(code("on", false))
		live.restore()
		assertEquals(true, on.get())
	}

	@Test
	fun savingDuringAReplayWritesTheUsersValues() {
		val hits = Properties.simple("comboHits", null, null, 5)
		val width = Properties.simple("width", null, null, 1920)
		val nested = Properties.simple("comboHits", null, null, 5)
		val live = LiveConfig(Tree.tree("test.json").put(hits, width, Tree.tree("nested").put(nested)))
		fun saved() = live.withLiveValues { listOf<Any?>(hits.get(), width.get(), nested.get()) }
		live.show(code("comboHits", 10))
		width.set(1280)
		assertEquals(listOf<Any?>(5, 1280, 5), saved())
		assertEquals(10, hits.get())
		hits.set(12)
		assertEquals(listOf<Any?>(12, 1280, 5), saved())
		live.show(code("comboHits", 15))
		assertEquals(listOf<Any?>(12, 1280, 5), saved())
		assertEquals(15, hits.get())
	}

	@Test
	fun savingDuringAReplayLeavesFieldsWrittenInPlaceAsRecorded() {
		val fields = Fields()
		val tree = Tree.tree("test.json").put(Properties.field<Any>(null, null, Fields::class.java.getDeclaredField("names"), fields))
		val live = LiveConfig(tree)
		live.show(code("names", arrayListOf("recorded")))
		repeat(2) {
			assertEquals(listOf("mine"), live.withLiveValues { fields.names.toList() })
			assertEquals(listOf("recorded"), fields.names)
		}
	}
}
