package org.polyfrost.keyframe.recording

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val SELF = 1
private const val ENEMY = 2

class HighlightsTest {
	private val marks = mutableListOf<Pair<HighlightKind, Int>>()
	private val names = mutableMapOf(ENEMY to "Steve")
	private val detector = HighlightDetector(
		onHighlight = { kind, tick -> marks += kind to tick },
		comboHits = { 5 },
		critHits = { 3 },
		//? if >1.8.9 {
		explosionHits = { 3 },
		maceHeight = { 50 },
		//?}
		nameOf = { names[it] },
	)

	private fun hit(now: Int, entity: Int = ENEMY) {
		detector.attacked(entity, now)
		detector.damaged(entity, SELF, now)
	}

	private fun hits(from: Int, count: Int) = repeat(count) { hit(from + it * 10) }

	private fun crit(now: Int, entity: Int = ENEMY) {
		hit(now, entity)
		detector.crit(entity, now)
	}

	private fun tick(now: Int, dead: Boolean = false, bed: Boolean = false) = detector.tick(now, { dead }, { bed })

	@Test
	fun fifthHitIsACombo() {
		hits(0, 4)
		assertEquals(emptyList(), marks)
		hit(40)
		assertEquals(listOf(HighlightKind.COMBO to 40), marks)
		hit(50)
		assertEquals(1, marks.size)
	}

	@Test
	fun hitsSpanningTheTimeoutStillCount() {
		hits(0, 4)
		hit(90)
		assertEquals(listOf(HighlightKind.COMBO to 90), marks)
	}

	@Test
	fun gapPastTheTimeoutRestartsTheCount() {
		hits(0, 4)
		hit(91)
		assertEquals(emptyList(), marks)
		hits(101, 3)
		assertEquals(emptyList(), marks)
		hit(131)
		assertEquals(listOf(HighlightKind.COMBO to 131), marks)
	}

	@Test
	fun takingDamageResetsTheCombo() {
		hits(0, 4)
		detector.damaged(SELF, SELF, 35)
		hit(40)
		assertEquals(emptyList(), marks)
		hits(50, 4)
		assertEquals(listOf(HighlightKind.COMBO to 80), marks)
	}

	@Test
	fun damageOnlyCountsSoonAfterAttackingThatEntity() {
		detector.attacked(ENEMY, 0)
		detector.damaged(ENEMY + 1, SELF, 1)
		detector.damaged(ENEMY, SELF, 11)
		tick(12, dead = true)
		assertEquals(emptyList(), marks)
		detector.attacked(ENEMY, 20)
		detector.damaged(ENEMY, SELF, 30)
		tick(31, dead = true)
		assertEquals(listOf(HighlightKind.KILL to 31), marks)
	}

	@Test
	fun killNeedsDeathWithinCreditWindow() {
		hit(0)
		tick(50)
		tick(100, dead = true)
		assertEquals(listOf(HighlightKind.KILL to 100), marks)
	}

	@Test
	fun deathAfterCreditWindowIsNotAKill() {
		hit(0)
		tick(101, dead = true)
		assertEquals(emptyList(), marks)
	}

	@Test
	fun brokenBedIsConfirmedTenTicksLater() {
		detector.bedBroken(7, 0)
		tick(9)
		assertEquals(emptyList(), marks)
		tick(10)
		assertEquals(listOf(HighlightKind.BED to 10), marks)
	}

	@Test
	fun bedStillThereIsDropped() {
		detector.bedBroken(7, 0)
		tick(10, bed = true)
		tick(20)
		assertEquals(emptyList(), marks)
	}

	@Test
	fun repeatsWithinFortyTicksAreDropped() {
		detector.message("Steve was slain by Alex", "Alex", 0)
		detector.message("Steve was slain by Alex", "Alex", 39)
		assertEquals(1, marks.size)
		detector.message("Steve was slain by Alex", "Alex", 40)
		assertEquals(listOf(HighlightKind.KILL to 0, HighlightKind.KILL to 40), marks)
	}

	@Test
	fun finalKillSharesTheKillWindow() {
		detector.message("Steve was slain by Alex", "Alex", 0)
		detector.message("Steve fell. FINAL KILL by Alex", "Alex", 10)
		assertEquals(listOf(HighlightKind.KILL to 0), marks)
		detector.message("Steve fell. FINAL KILL by Alex", "Alex", 40)
		detector.message("Steve was slain by Alex", "Alex", 50)
		assertEquals(listOf(HighlightKind.KILL to 0, HighlightKind.FINAL_KILL to 40), marks)
	}

	@Test
	fun kindsDedupeSeparately() {
		detector.message("Steve was slain by Alex", "Alex", 0)
		detector.message("Red Bed was destroyed by Alex", "Alex", 1)
		assertEquals(listOf(HighlightKind.KILL to 0, HighlightKind.BED to 1), marks)
	}

	@Test
	fun thirdCritInARowIsAChain() {
		crit(0)
		crit(20)
		assertEquals(emptyList(), marks)
		crit(40)
		assertEquals(listOf(HighlightKind.CRIT to 40), marks)
		crit(60)
		assertEquals(1, marks.size)
	}

	@Test
	fun nonCritHitBreaksTheCritChain() {
		crit(0)
		crit(20)
		hit(40)
		crit(60)
		crit(80)
		assertEquals(emptyList(), marks.filter { it.first == HighlightKind.CRIT })
		crit(100)
		assertEquals(listOf(HighlightKind.CRIT to 100), marks.filter { it.first == HighlightKind.CRIT })
	}

	@Test
	fun gapPastTheTimeoutRestartsTheCritChain() {
		crit(0)
		crit(20)
		crit(81)
		assertEquals(emptyList(), marks)
	}

	@Test
	fun critsOnAnotherPlayerStartOver() {
		crit(0)
		crit(20)
		crit(40, ENEMY + 1)
		assertEquals(emptyList(), marks)
	}

	@Test
	fun critsNeedYourOwnHitJustBefore() {
		crit(0)
		crit(20)
		detector.crit(ENEMY, 21)
		hit(40)
		detector.crit(ENEMY + 1, 40)
		detector.crit(ENEMY, 43)
		assertEquals(emptyList(), marks)
	}

	@Test
	fun nonMeleeDamageKeepsTheCritChain() {
		crit(0)
		crit(20)
		detector.damaged(ENEMY, SELF, 30, melee = false)
		detector.damaged(SELF, SELF, 35)
		crit(40)
		assertEquals(listOf(HighlightKind.CRIT to 40), marks)
	}

	//? if >1.8.9 {
	private fun crystal(id: Int, now: Int, cause: Int = SELF, entity: Int = ENEMY) {
		detector.triggered(HighlightKind.CRYSTAL, id.toLong(), now)
		detector.crystalDamage(id, cause, entity, SELF, now)
	}

	private fun anchor(pos: Long, now: Int) {
		detector.triggered(HighlightKind.ANCHOR, pos, now)
		detector.anchorDamage(pos, ENEMY, SELF, now)
	}

	private fun fall(blocks: Int, from: Double = 200.0) = repeat(blocks + 1) { detector.moved(from - it) }

	private fun smash(fallDistance: Double, now: Int) {
		detector.swung(ENEMY, fallDistance, now)
		detector.smashed(ENEMY, now)
	}

	@Test
	fun crystalAndAnchorKillsCount() {
		crystal(10, 0)
		tick(5, dead = true)
		anchor(20, 60)
		tick(65, dead = true)
		assertEquals(listOf(HighlightKind.KILL to 5, HighlightKind.KILL to 65), marks)
	}

	@Test
	fun lastHitByAnotherPlayerTakesTheKill() {
		crystal(10, 0)
		detector.damagedByOther(ENEMY)
		tick(5, dead = true)
		assertEquals(emptyList(), marks)
		crystal(11, 10)
		tick(15, dead = true)
		assertEquals(listOf(HighlightKind.KILL to 15), marks)
	}

	@Test
	fun oneCrystalCanKillTwoPlayers() {
		crystal(10, 0)
		detector.crystalDamage(10, SELF, ENEMY + 1, SELF, 0)
		detector.tick(5, { it == ENEMY + 1 }, { false })
		assertEquals(listOf(HighlightKind.KILL to 5), marks)
	}

	@Test
	fun thirdCrystalIsAChain() {
		crystal(10, 0)
		crystal(11, 40)
		assertEquals(emptyList(), marks)
		crystal(12, 80)
		crystal(13, 90)
		assertEquals(listOf(HighlightKind.CRYSTAL to 80), marks)
	}

	@Test
	fun gapBetweenCrystalsRestartsTheChain() {
		crystal(10, 0)
		crystal(11, 20)
		crystal(12, 61)
		crystal(13, 70)
		assertEquals(emptyList(), marks)
		crystal(14, 80)
		assertEquals(listOf(HighlightKind.CRYSTAL to 80), marks)
	}

	@Test
	fun crystalsSetOffByOthersDoNotCount() {
		crystal(10, 0)
		crystal(11, 10)
		crystal(12, 20, cause = ENEMY + 1)
		detector.crystalDamage(13, SELF, ENEMY, SELF, 25)
		assertEquals(emptyList(), marks)
	}

	@Test
	fun selfDamageNeitherCountsNorBreaksTheChain() {
		crystal(10, 0)
		crystal(11, 10, entity = SELF)
		crystal(12, 20)
		assertEquals(emptyList(), marks)
		detector.triggered(HighlightKind.CRYSTAL, 13, 30)
		detector.crystalDamage(13, SELF, SELF, SELF, 30)
		detector.crystalDamage(13, SELF, ENEMY, SELF, 30)
		assertEquals(listOf(HighlightKind.CRYSTAL to 30), marks)
	}

	@Test
	fun oneExplosionCountsOnce() {
		crystal(10, 0)
		detector.crystalDamage(10, SELF, ENEMY + 1, SELF, 0)
		crystal(11, 10)
		assertEquals(emptyList(), marks)
	}

	@Test
	fun lateExplosionDoesNotCount() {
		crystal(10, 0)
		crystal(11, 10)
		detector.triggered(HighlightKind.CRYSTAL, 12, 20)
		detector.crystalDamage(12, SELF, ENEMY, SELF, 31)
		assertEquals(emptyList(), marks)
	}

	@Test
	fun anchorsChainOnTheirOwn() {
		crystal(10, 0)
		anchor(5, 10)
		anchor(5, 30)
		detector.anchorDamage(6, ENEMY, SELF, 40)
		assertEquals(emptyList(), marks)
		anchor(5, 50)
		assertEquals(listOf(HighlightKind.ANCHOR to 50), marks)
	}

	@Test
	fun maceHitNeedsTheFullFall() {
		fall(49)
		smash(49.0, 0)
		assertEquals(emptyList(), marks)
		fall(50)
		smash(50.0, 100)
		assertEquals(listOf(HighlightKind.MACE to 100), marks)
	}

	@Test
	fun movingUpRestartsTheFall() {
		fall(40)
		detector.moved(161.0)
		fall(30, from = 161.0)
		smash(70.0, 0)
		assertEquals(emptyList(), marks)
	}

	@Test
	fun resetFallDistanceIsNotAMaceHit() {
		fall(60)
		smash(5.0, 0)
		assertEquals(emptyList(), marks)
	}

	@Test
	fun secondClickKeepsTheFall() {
		fall(60)
		detector.swung(ENEMY, 60.0, 0)
		detector.swung(ENEMY, 0.0, 2)
		detector.smashed(ENEMY, 4)
		detector.smashed(ENEMY, 5)
		assertEquals(listOf(HighlightKind.MACE to 4), marks)
	}

	@Test
	fun unconfirmedSwingIsNotAMaceHit() {
		fall(60)
		detector.swung(ENEMY, 60.0, 0)
		detector.smashed(ENEMY + 1, 1)
		detector.smashed(ENEMY, 11)
		assertEquals(emptyList(), marks)
	}
	//?}

	//? if >1.8.9 {
	@Test
	fun genericDamageWithoutAnAttackerCanBeMelee() {
		assertTrue(isMelee(SELF, SELF, SELF, false))
		assertTrue(isMelee(-1, -1, SELF, true))
		assertFalse(isMelee(-1, -1, SELF, false))
		assertFalse(isMelee(SELF, 9, SELF, false))
		assertFalse(isMelee(ENEMY, ENEMY, SELF, true))
	}
	//?}

	@Test
	fun systemMessagesAreClassified() {
		assertEquals(HighlightKind.BED, classifyMessage("BED DESTRUCTION > Red Bed was torn apart by Alex!", "Alex"))
		assertEquals(HighlightKind.FINAL_KILL, classifyMessage("Steve was knocked off by Alex. FINAL KILL!", "Alex"))
		assertEquals(HighlightKind.KILL, classifyMessage("Steve was slain by Alex", "Alex"))
		assertEquals(HighlightKind.KILL, classifyMessage("BedrockFan was slain by Alex", "Alex"))
	}

	@Test
	fun unrelatedMessagesAreIgnored() {
		assertNull(classifyMessage("<Steve> killed by Alex: gg", "Alex"))
		assertNull(classifyMessage("Alex was slain by Alex", "Alex"))
		assertNull(classifyMessage("Steve was slain by Alexander", "Alex"))
		assertNull(classifyMessage("Steve was slain by Zombie", "Alex"))
	}

	@Test
	fun smallCapitalMessagesAreRead() {
		detector.message("Steve ᴡᴀs sʟᴀɪɴ ʙʏ Alex", "Alex", 0)
		detector.message("Alex ᴡᴀs sʟᴀɪɴ ʙʏ Steve", "Alex", 100)
		assertEquals(listOf(HighlightKind.KILL to 0), marks)
	}

	@Test
	fun smallCapitalNamesAreRead() {
		detector.message("sᴛᴇᴠᴇ ᴡᴀs sʟᴀɪɴ ʙʏ ᴀʟᴇx", "Alex", 0)
		detector.message("ᴀʟᴇx ᴡᴀs sʟᴀɪɴ ʙʏ ᴀʟᴇx", "Alex", 100)
		hit(200)
		detector.message("sᴛᴇᴠᴇ ᴅɪᴇᴅ", "Alex", 201)
		assertEquals(listOf(HighlightKind.KILL to 0, HighlightKind.KILL to 201), marks)
	}

	@Test
	fun announcedDeathOfAPlayerYouHitIsAKill() {
		detector.message("Steve ᴅɪᴇᴅ", "Alex", 0)
		hit(10)
		detector.message("Steve » died", "Alex", 11)
		detector.message("Steve ᴡᴀs sʟᴀɪɴ ʙʏ Bob", "Alex", 12)
		detector.message("Bob ᴅɪᴇᴅ", "Alex", 13)
		assertEquals(emptyList(), marks)
		detector.message("Steve ᴅɪᴇᴅ", "Alex", 14)
		hit(200)
		detector.message("Steve ᴡᴀs sʟᴀɪɴ ʙʏ Steve", "Alex", 201)
		hit(400)
		detector.message("Steve ᴅɪᴇᴅ", "Alex", 501)
		assertEquals(listOf(HighlightKind.KILL to 14, HighlightKind.KILL to 201), marks)
	}

	@Test
	fun sameDeathAnnouncedTwiceIsOneKill() {
		hit(0)
		detector.message("Steve was slain by Alex", "Alex", 1)
		detector.message("Steve died", "Alex", 60)
		assertEquals(listOf(HighlightKind.KILL to 1), marks)
	}

	@Test
	fun announcedDeathCountsAfterThePlayerIsRemoved() {
		hit(0)
		names.clear()
		detector.message("Steve ᴅɪᴇᴅ", "Alex", 1)
		assertEquals(listOf(HighlightKind.KILL to 1), marks)
	}

	//? if >1.8.9 {
	@Test
	fun announcedCrystalKillCountsAfterThePlayerIsRemoved() {
		detector.triggered(HighlightKind.CRYSTAL, 9, 0)
		detector.crystalDamage(9, SELF, ENEMY, SELF, 1)
		names.clear()
		detector.message("Steve ᴅɪᴇᴅ", "Alex", 2)
		assertEquals(listOf(HighlightKind.KILL to 2), marks)
	}
	//?}

	@Test
	fun nameIsMatchedLiterally() {
		assertEquals(HighlightKind.KILL, classifyMessage("Steve was slain by A.ex", "A.ex"))
		assertEquals(HighlightKind.KILL, classifyMessage("Alexander was slain by Alex", "Alex"))
		assertNull(classifyMessage("Steve was slain by Alex", "A.ex"))
	}

	@Test
	fun clipEndsAfterTheEvent() {
		assertEquals(Clip(1000 + 60 - 600, 1060), highlightClip(1000, 3, 30))
	}

	@Test
	fun clipStartStopsAtZero() {
		assertEquals(Clip(0, 160), highlightClip(100, 3, 30))
	}

	@Test
	fun afterIsCappedAtClipLength() {
		assertEquals(Clip(1000, 1100), highlightClip(1000, 15, 5))
	}

	@Test
	fun zeroAfterEndsOnTheEvent() {
		assertEquals(Clip(500, 1000), highlightClip(1000, 0, 25))
	}
}
