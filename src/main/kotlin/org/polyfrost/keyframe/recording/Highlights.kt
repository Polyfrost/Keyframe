package org.polyfrost.keyframe.recording

//? if 1.8.9 {
/*import net.minecraft.block.BedBlock
import net.minecraft.world.entity.Entity
*///?}

import net.minecraft.client.Minecraft
import org.polyfrost.keyframe.KeyframeConfig
//? if <1.21.1 {
/*import org.polyfrost.keyframe.compat.tick
*///?}
//? if >=1.21.1 <26.2 {
/*import org.polyfrost.keyframe.compat.overlay
*///?}
import org.polyfrost.keyframe.editor.TICKS_PER_SECOND
import org.polyfrost.keyframe.playback.Keyframe


import net.minecraft.core.BlockPos
import net.minecraft.world.entity.player.Player
//? if >=1.21.1 {
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents
import net.fabricmc.fabric.api.event.player.AttackEntityCallback
import net.fabricmc.fabric.api.event.player.UseBlockCallback
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket
import net.minecraft.tags.BlockTags
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.damagesource.DamageTypes
import net.minecraft.world.entity.boss.enderdragon.EndCrystal
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.RespawnAnchorBlock
import net.minecraft.world.level.block.state.BlockState
//?}

private const val HIT_CONFIRM_TICKS = 10
private const val COMBO_TIMEOUT_TICKS = 60
private const val CRIT_CONFIRM_TICKS = 2
private const val EXPLOSION_TIMEOUT_TICKS = 40
private const val KILL_CREDIT_TICKS = 100
private const val DUPLICATE_TICKS = 40
private const val BREAK_CONFIRM_TICKS = 10

internal enum class HighlightKind(val colour: Int, val label: String) {
	COMBO(0xFFAA00, "Combo"),
	CRIT(0xFFFF55, "Crit chain"),
	//? if >1.8.9 {
	CRYSTAL(0xAA55FF, "Crystal chain"),
	ANCHOR(0x5555FF, "Anchor chain"),
	MACE(0x55FF55, "Mace hit"),
	//?}
	KILL(0xFF5555, "Kill"),
	FINAL_KILL(0xFF55FF, "Final kill"),
	BED(0x55FFFF, "Bed broken"),
}

private val ALWAYS_MARKED = setOf(HighlightKind.COMBO, HighlightKind.KILL, HighlightKind.FINAL_KILL, HighlightKind.BED)

private const val SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ"

// PvP servers often write their messages in small capitals.
internal fun plainLetters(text: String): String = buildString(text.length) {
	for (char in text) {
		val index = SMALL_CAPS.indexOf(char)
		append(if (index < 0) char else 'a' + index)
	}
}

internal fun isDeathOf(text: String, victim: String): Boolean {
	val player = Regex.escape(victim)
	return Regex("^$player (?:died|blew up|was (?:slain|killed|blown up)(?: by $player)?)[.!]?$", RegexOption.IGNORE_CASE).matches(text)
}

internal fun classifyMessage(text: String, name: String, ignoreCase: Boolean = false): HighlightKind? {
	val options = if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet()
	val player = Regex("\\b${Regex.escape(name)}\\b", options)
	val killer = Regex("\\bby $player", options)
	if (':' in text || player.matchesAt(text, 0) || !killer.containsMatchIn(text)) return null
	val lower = text.lowercase()
	return when {
		Regex("\\bbed\\b") in lower -> HighlightKind.BED
		"final kill" in lower -> HighlightKind.FINAL_KILL
		else -> HighlightKind.KILL
	}
}

//? if >1.8.9 {
internal fun isMelee(cause: Int, direct: Int, self: Int, generic: Boolean): Boolean =
	cause == self && direct == self || cause < 0 && direct < 0 && generic
//?}

internal fun highlightClip(now: Int, afterSeconds: Int, clipLength: Int): Clip {
	val end = now + minOf(afterSeconds, clipLength) * TICKS_PER_SECOND
	return Clip(maxOf(0, end - clipLength * TICKS_PER_SECOND), end)
}

internal class HighlightDetector(
	private val onHighlight: (HighlightKind, Int) -> Unit,
	private val comboHits: () -> Int = { KeyframeConfig.comboHits },
	private val critHits: () -> Int = { KeyframeConfig.critHits },
	//? if >1.8.9 {
	private val explosionHits: () -> Int = { KeyframeConfig.explosionHits },
	private val maceHeight: () -> Int = { KeyframeConfig.maceHeight },
	//?}
	private val nameOf: (Int) -> String? = { null },
) {
	private class Hit(val tick: Int, val name: String?)

	private val lastMarked = HashMap<HighlightKind, Int>()
	private val hitPlayers = HashMap<Int, Hit>()
	private val brokenBeds = HashMap<Long, Int>()
	private var target = -1
	private var attackTick = 0
	private var hitTick = Int.MIN_VALUE / 2
	private var combo = 0
	private var critTarget = -1
	private var critTick = 0
	private var critPending = false
	private var crits = 0

	fun attacked(entity: Int, now: Int) {
		target = entity
		attackTick = now
	}

	fun damaged(entity: Int, self: Int, now: Int, melee: Boolean = true) {
		if (entity == self) {
			combo = 0
			return
		}
		if (entity != target || now - attackTick > HIT_CONFIRM_TICKS) return
		if (now - hitTick > COMBO_TIMEOUT_TICKS) combo = 0
		hitTick = now
		hitPlayers[entity] = Hit(now, nameOf(entity))
		if (++combo == comboHits()) detected(HighlightKind.COMBO, now)
		if (!melee) return
		if (critPending || entity != critTarget || now - critTick > COMBO_TIMEOUT_TICKS) crits = 0
		critTarget = entity
		critTick = now
		critPending = true
	}

	// The server sends the crit right after the damage it belongs to, without saying who dealt it.
	fun crit(entity: Int, now: Int) {
		if (!critPending || entity != critTarget || now - critTick > CRIT_CONFIRM_TICKS) return
		critPending = false
		if (++crits == critHits()) detected(HighlightKind.CRIT, now)
	}

	//? if >1.8.9 {
	private class Chain(var hits: Int = 0, var tick: Int = 0)

	private class Trigger(val tick: Int, var counted: Boolean = false)

	private val chains = HashMap<HighlightKind, Chain>()
	private val triggered = HashMap<Pair<HighlightKind, Long>, Trigger>()
	private var lastY = 0.0
	private var descent = 0.0
	private var fall = 0.0
	private var fallTarget = -1
	private var fallTick = 0

	fun triggered(kind: HighlightKind, source: Long, now: Int) {
		triggered.values.removeIf { now - it.tick > HIT_CONFIRM_TICKS }
		triggered[kind to source] = Trigger(now)
	}

	fun crystalDamage(crystal: Int, cause: Int, entity: Int, self: Int, now: Int) {
		if (cause == self) exploded(HighlightKind.CRYSTAL, crystal.toLong(), entity, self, now)
	}

	fun anchorDamage(pos: Long, entity: Int, self: Int, now: Int) = exploded(HighlightKind.ANCHOR, pos, entity, self, now)

	private fun exploded(kind: HighlightKind, source: Long, entity: Int, self: Int, now: Int) {
		if (entity == self) return
		val trigger = triggered[kind to source] ?: return
		if (now - trigger.tick > HIT_CONFIRM_TICKS) return
		hitPlayers[entity] = Hit(now, nameOf(entity))
		if (trigger.counted) return
		trigger.counted = true
		val chain = chains.getOrPut(kind, ::Chain)
		if (now - chain.tick > EXPLOSION_TIMEOUT_TICKS) chain.hits = 0
		chain.tick = now
		if (++chain.hits == explosionHits()) detected(kind, now)
	}

	// The server restarts the fall whenever the player moves up, but the client's fallDistance keeps counting.
	fun moved(y: Double) {
		descent = if (y > lastY) 0.0 else descent + lastY - y
		lastY = y
	}

	// Attacking resets the client's fallDistance, so a second click must not replace the fall of the first.
	fun swung(entity: Int, fallDistance: Double, now: Int) {
		val distance = minOf(fallDistance, descent)
		if (entity == fallTarget && now - fallTick <= HIT_CONFIRM_TICKS && distance < fall) return
		fall = distance
		fallTarget = entity
		fallTick = now
	}

	fun smashed(entity: Int, now: Int) {
		if (entity != fallTarget || now - fallTick > HIT_CONFIRM_TICKS) return
		if (fall >= maceHeight()) detected(HighlightKind.MACE, now)
		fall = 0.0
	}
	//?}

	fun bedBroken(pos: Long, now: Int) {
		brokenBeds[pos] = now
	}

	fun message(text: String, name: String, now: Int) {
		val plain = plainLetters(text)
		val kind = classifyMessage(plain, name, ignoreCase = plain != text)
		if (kind != null) {
			if (kind != HighlightKind.BED) hitPlayers.values.removeIf { it.name.equals(plain.substringBefore(' '), ignoreCase = true) }
			detected(kind, now)
			return
		}
		// Some servers end the round without a real death, or without naming the killer.
		val victim = hitPlayers.entries.firstOrNull { (_, hit) ->
			now - hit.tick <= KILL_CREDIT_TICKS && hit.name?.let { isDeathOf(plain, it) } == true
		} ?: return
		hitPlayers.remove(victim.key)
		detected(HighlightKind.KILL, now)
	}

	fun tick(now: Int, isDead: (Int) -> Boolean, isBed: (Long) -> Boolean) {
		hitPlayers.entries.removeIf { (entity, hit) ->
			val credited = now - hit.tick <= KILL_CREDIT_TICKS
			val killed = credited && isDead(entity)
			if (killed) detected(HighlightKind.KILL, now)
			killed || !credited
		}
		brokenBeds.entries.removeIf { (pos, tick) ->
			val confirmed = now - tick >= BREAK_CONFIRM_TICKS
			if (confirmed && !isBed(pos)) detected(HighlightKind.BED, now)
			confirmed
		}
	}

	private fun detected(kind: HighlightKind, now: Int) {
		val dedupe = if (kind == HighlightKind.FINAL_KILL) HighlightKind.KILL else kind
		val last = lastMarked[dedupe]
		if (last != null && now - last < DUPLICATE_TICKS) return
		lastMarked[dedupe] = now
		onHighlight(kind, now)
	}
}

internal fun record(kind: HighlightKind, now: Int) {
	val wanted = when (kind) {
		HighlightKind.COMBO -> KeyframeConfig.clipCombos
		HighlightKind.CRIT -> KeyframeConfig.clipCrits
		//? if >1.8.9 {
		HighlightKind.CRYSTAL -> KeyframeConfig.clipCrystals
		HighlightKind.ANCHOR -> KeyframeConfig.clipAnchors
		HighlightKind.MACE -> KeyframeConfig.clipMaceHits
		//?}
		HighlightKind.BED -> KeyframeConfig.clipBeds
		HighlightKind.KILL, HighlightKind.FINAL_KILL -> KeyframeConfig.clipKills
	}
	if (wanted || kind in ALWAYS_MARKED) Recorder.writeHighlight(kind.colour, kind.label)
	if (!ShadowReplay.keepsClips || !wanted) return
	val clip = highlightClip(now, KeyframeConfig.afterHighlight, KeyframeConfig.clipLength)
	ShadowReplay.offer(kind, Clip(maxOf(clip.start, ShadowReplay.resumedAt), clip.end))
}

//? if >=1.21.1 {
object Highlights {
	private var detector = newDetector()

	fun register() {
		ClientTickEvents.END_CLIENT_TICK.register { minecraft ->
			val level = minecraft.level
			if (level != null && !Keyframe.active) {
				minecraft.player?.let { detector.moved(it.y) }
				detector.tick(
					Recorder.currentTick,
					{ (level.getEntity(it) as? Player)?.isDeadOrDying == true },
					{ level.getBlockState(BlockPos.of(it)).`is`(BlockTags.BEDS) },
				)
			}
		}
		AttackEntityCallback.EVENT.register { player, level, _, entity, _ ->
			if (level.isClientSide && Recorder.writing && !Keyframe.active) {
				val now = Recorder.currentTick
				if (entity is Player) {
					detector.attacked(entity.id, now)
					//? if >=1.21.11 {
					detector.swung(entity.id, player.fallDistance, now)
					//?} else {
					/*if (player.mainHandItem.`is`(Items.MACE) && !player.isFallFlying) detector.swung(entity.id, player.fallDistance.toDouble(), now)
					*///?}
				} else if (entity is EndCrystal) {
					detector.triggered(HighlightKind.CRYSTAL, entity.id.toLong(), now)
				}
			}
			InteractionResult.PASS
		}
		UseBlockCallback.EVENT.register { player, level, hand, hit ->
			if (level.isClientSide && hand == InteractionHand.MAIN_HAND && Recorder.writing && !Keyframe.active && detonates(player, level.getBlockState(hit.blockPos))) {
				detector.triggered(HighlightKind.ANCHOR, hit.blockPos.asLong(), Recorder.currentTick)
			}
			InteractionResult.PASS
		}
		ClientPlayerBlockBreakEvents.AFTER.register { _, _, pos, state ->
			if (state.`is`(BlockTags.BEDS) && !Keyframe.active) detector.bedBroken(pos.asLong(), Recorder.currentTick)
		}
		ClientReceiveMessageEvents.GAME.register { message, overlay ->
			val name = Minecraft.getInstance().player?.name?.string
			if (!overlay && name != null && !Keyframe.active) {
				detector.message(message.string, name, Recorder.currentTick)
			}
		}
	}

	private fun detonates(player: Player, state: BlockState): Boolean {
		if (!state.`is`(Blocks.RESPAWN_ANCHOR)) return false
		val charge = state.getValue(RespawnAnchorBlock.CHARGE)
		val charging = charge < RespawnAnchorBlock.MAX_CHARGES && player.isHolding(Items.GLOWSTONE)
		val sneaking = player.isSecondaryUseActive && !(player.mainHandItem.isEmpty && player.offhandItem.isEmpty)
		return charge > 0 && !charging && !sneaking
	}

	fun onDamage(packet: ClientboundDamageEventPacket) {
		val minecraft = Minecraft.getInstance()
		val self = minecraft.player?.id ?: return
		if (Keyframe.active) return
		val now = Recorder.currentTick
		val entity = packet.entityId()
		val cause = packet.sourceCauseId()
		val type = packet.sourceType()
		val melee = isMelee(cause, packet.sourceDirectId(), self, type.`is`(DamageTypes.GENERIC)) && !type.`is`(DamageTypes.THORNS)
		detector.damaged(entity, self, now, melee)
		if (minecraft.level?.getEntity(entity) !is Player) return
		// 1.21.1 has no smash damage type, so there the mace is checked when attacking.
		//? if >=1.21.11 {
		val smash = melee && type.`is`(DamageTypes.MACE_SMASH)
		//?} else {
		/*val smash = melee && cause == self
		*///?}
		if (smash) detector.smashed(entity, now)
		detector.crystalDamage(packet.sourceDirectId(), cause, entity, self, now)
		if (type.`is`(DamageTypes.BAD_RESPAWN_POINT)) {
			packet.sourcePosition().ifPresent { detector.anchorDamage(BlockPos.containing(it).asLong(), entity, self, now) }
		}
	}

	fun onCrit(entity: Int) {
		if (!Keyframe.active) detector.crit(entity, Recorder.currentTick)
	}

	fun reset() {
		detector = newDetector()
	}

	private fun newDetector() = HighlightDetector(::record, nameOf = { (Minecraft.getInstance().level?.getEntity(it) as? Player)?.name?.string })
}
//?}

//? if 1.8.9 {
/*object Highlights {
	private var detector = newDetector()

	@JvmStatic
	fun tick() {
		val world = Minecraft.getInstance().level
		if (world != null && !Keyframe.active) {
			detector.tick(
				Recorder.currentTick,
				{ (world.getEntity(it) as? Player)?.let { player -> player.health <= 0f } == true },
				{ world.getBlockState(BlockPos.fromLong(it)).block is BedBlock },
			)
		}
	}

	@JvmStatic
	fun onAttack(entity: Entity) {
		if (entity is Player && Recorder.writing && !Keyframe.active) detector.attacked(entity.id, Recorder.currentTick)
	}

	@JvmStatic
	fun onBreak(pos: BlockPos) {
		val world = Minecraft.getInstance().level ?: return
		if (world.getBlockState(pos).block is BedBlock && !Keyframe.active) detector.bedBroken(pos.toLong(), Recorder.currentTick)
	}

	@JvmStatic
	fun onMessage(message: String) {
		val name = Minecraft.getInstance().player?.name
		if (name != null && !Keyframe.active) {
			detector.message(message, name, Recorder.currentTick)
		}
	}

	@JvmStatic
	fun onDamage(entity: Int) {
		val self = Minecraft.getInstance().player ?: return
		if (!Keyframe.active) detector.damaged(entity, self.id, Recorder.currentTick)
	}

	@JvmStatic
	fun onCrit(entity: Int) {
		if (!Keyframe.active) detector.crit(entity, Recorder.currentTick)
	}

	@JvmStatic
	fun reset() {
		detector = newDetector()
	}

	private fun newDetector() = HighlightDetector(::record, nameOf = { (Minecraft.getInstance().level?.getEntity(it) as? Player)?.name })
}
*///?}
