package app.keepwell.audio

import app.keepwell.core.Battle
import app.keepwell.core.BattleEvent
import app.keepwell.core.Spell
import app.keepwell.core.TrapKind
import app.keepwell.core.UnitKind
import kotlin.math.hypot
import kotlin.random.Random

/**
 * The sounds of a battle. A shot is three moments: its [launch], its [flight] and its [impact];
 * a blow, a fall and a building coming down are one each. Times are battle seconds, so an impact
 * lands with the hit on screen at double speed too and waits through a hit stop: call [frame]
 * every frame with the battle time on screen. [play] voices one sound at a point on the field.
 * [landsAt] is when a fallen fighter is seen to hit the ground (BattleFx.fallsAt), and [airtime]
 * how many battle seconds a shot is in the air on screen (BattleFx.FLIGHT).
 *
 * [heard] takes a tick's events and schedules all of it. A caller that already knows when a shot
 * leaves and lands, such as the scene's own shot hooks, can call [launch], [flight] and [impact]
 * itself instead.
 */
class BattleSfx(
    private val b: Battle,
    private val random: Random = Random.Default,
    private val landsAt: (Int) -> Float = { b.time },
    private val airtime: (BattleEvent.Shot) -> Float = { FLIGHT },
    private val play: (Voice, Float, Float) -> Unit,
) {
    private class Due(val at: Float, val voice: Voice, val x: Float, val z: Float)

    private val due = ArrayList<Due>()

    /** Everything one tick or one cast did, heard at battle time [now]. */
    fun heard(events: List<BattleEvent>, now: Float) {
        for (e in events) when (e) {
            is BattleEvent.Shot -> {
                launch(e, now)
                flight(e, now)
                impact(e, now + airtime(e))
            }
            is BattleEvent.Blow -> blow(e, now)
            is BattleEvent.Fell -> fell(e, now)
            is BattleEvent.Razed -> razed(e, now)
            is BattleEvent.Sprung -> at(now, Voice(if (e.kind == TrapKind.Spike) Sfx.TrapSpike else Sfx.FireJar), e.x, e.z)
            is BattleEvent.Cast -> cast(e, now)
            is BattleEvent.Heal -> at(now, Voice(Sfx.SpellHeal), e.x, e.z)
            is BattleEvent.Rallied -> at(now, Voice(Sfx.SpellHeal), e.x, e.z)
        }
    }

    /** The shot leaves: the mortar's thump, the bow's twang, the bolt thrower, a sling or a web. */
    fun launch(shot: BattleEvent.Shot, now: Float) {
        val v = when {
            shot.tower && !shot.mortar && air(shot) -> Voice(Sfx.BoltShot)
            else -> Cues.battle(shot)?.let(::Voice) ?: return
        }
        at(now, v, shot.fromX, shot.fromZ)
    }

    /**
     * The shot in the air: a shell's falling whistle, timed to end as it lands, and the whoosh of an
     * arrow or a bolt passing. Stones and webs fly quietly.
     */
    fun flight(shot: BattleEvent.Shot, now: Float) {
        val land = now + airtime(shot)
        val midX = (shot.fromX + shot.toX) / 2f
        val midZ = (shot.fromZ + shot.toZ) / 2f
        when {
            shot.mortar -> {
                // A flight shorter than the whistle plays it faster, so it still ends near the boom.
                val start = maxOf(now + 0.05f, land - WHISTLE_S)
                val rate = (WHISTLE_S / maxOf(land - start, 0.01f)).coerceIn(1f, 2f)
                at(start, Voice(Sfx.MortarWhistle, rate), shot.toX, shot.toZ)
            }
            shot.tower && air(shot) -> at(now + 0.03f, Voice(Sfx.ArrowWhoosh, 0.8f, 0.9f), midX, midZ)
            shot.tower || shot.by == UnitKind.Archer -> at(now + 0.03f, Voice(Sfx.ArrowWhoosh, 1f, if (shot.tower) 1f else 0.7f), midX, midZ)
        }
    }

    /** The shot lands at [time]: the shell's boom, a bolt or an arrow in a body, or a spark off armour. */
    fun impact(shot: BattleEvent.Shot, time: Float) {
        val v = when {
            shot.mortar -> Voice(if (random.nextBoolean()) Sfx.MortarBoom else Sfx.MortarBoom2)
            shot.tower && air(shot) -> Voice(Sfx.BoltHit)
            (shot.by?.web ?: 0f) > 0f -> return
            shot.by == UnitKind.Slinger || shot.by == UnitKind.Bowman || shot.by == UnitKind.Hurler -> Voice(Sfx.ClubHit, 1.25f, if (shot.by == UnitKind.Hurler) 0.8f else 0.5f)
            target(shot.toX, shot.toZ)?.kind in ARMOURED -> Voice(Sfx.ArrowSpark)
            else -> Voice(Sfx.ArrowThunk, 1f, if (shot.tower) 1f else 0.8f)
        }
        at(time, v, shot.toX, shot.toZ)
    }

    /** A strike up close, by what strikes: an edge, claws, or a club or fist; a shield takes it with a knock. */
    fun blow(e: BattleEvent.Blow, now: Float) {
        // A shell's landing has its own boom (impact).
        val k = e.by ?: return
        val shield = k != UnitKind.Shield && b.fighters.any { it.alive && it.kind == UnitKind.Shield && hypot(it.x - e.x, it.z - e.z) < SHIELD_REACH }
        val low = if (k in HEAVY) 0.85f else 1f
        val v = when {
            e.wall && k.rams -> Voice(Sfx.RamWall)
            shield -> Voice(Sfx.ShieldBlock)
            k in Cues.BLADES -> Voice(if (random.nextInt(3) == 0) Sfx.SwordHit else Sfx.BladeHit, low)
            k in CLAWS -> Voice(Sfx.ClawHit, if (k == UnitKind.Spiderling) 1.2f else 1f)
            else -> Voice(if (random.nextInt(3) == 0) Sfx.BlowThud else Sfx.ClubHit, low)
        }
        at(now, v, e.x, e.z)
    }

    /** A fighter falls, heard as its body hits the ground. */
    fun fell(e: BattleEvent.Fell, now: Float) {
        val f = b.fighters.firstOrNull { it.id == e.id } ?: return
        var v = Cues.fell(f.kind, e.side)
        if (v.sfx == Sfx.UnitFall && random.nextBoolean()) v = v.copy(sfx = Sfx.UnitFall2)
        at(maxOf(now, landsAt(e.id) + LAND_S), v, f.x, f.z)
    }

    /** A wall tile drops its stones; a building caves in, a big one with a crash of timber and stone. */
    fun razed(e: BattleEvent.Razed, now: Float) {
        val s = b.structures[e.id]
        val v = when {
            s.site.wall -> Voice(Sfx.Stone, 1f, 0.6f)
            s.site.main || s.site.size >= 2 -> Voice(Sfx.CollapseBig)
            else -> Voice(Sfx.Collapse)
        }
        at(now, v, s.x, s.z)
    }

    private fun cast(e: BattleEvent.Cast, now: Float) {
        val v = when (e.spell) {
            Spell.Burst -> Voice(Sfx.MortarBoom)
            else -> Cues.battle(e)?.let(::Voice) ?: return
        }
        at(now, v, e.x, e.z)
    }

    /** Plays what is due by battle time [now]. */
    fun frame(now: Float) {
        if (due.isEmpty()) return
        val it = due.iterator()
        while (it.hasNext()) {
            val d = it.next()
            if (d.at > now) continue
            play(d.voice, d.x, d.z)
            it.remove()
        }
    }

    /** Sounds waiting for their moment. */
    val waiting: Int get() = due.size

    private fun at(time: Float, v: Voice, x: Float, z: Float) {
        due += Due(time, v, x, z)
    }

    private fun air(shot: BattleEvent.Shot) = b.structures.any { it.site.airOnly && it.x == shot.fromX && it.z == shot.fromZ }

    // The target may have just fallen to this shot, so the dead count too.
    private fun target(x: Float, z: Float) = b.fighters.minByOrNull { hypot(it.x - x, it.z - z) }?.takeIf { hypot(it.x - x, it.z - z) < TARGET_REACH }

    companion object {
        /** Battle seconds a shot is in the air when the caller does not say: BattleFx.FLIGHT today. */
        const val FLIGHT = 0.3f

        /** Length of mortar_whistle.ogg: it starts this long before the shell lands, or just after the launch and faster. */
        const val WHISTLE_S = 0.6f

        /** A fall is heard a moment into it, as the body meets the ground (the poof in BattleFx). */
        const val LAND_S = 0.25f

        const val SHIELD_REACH = 0.8f
        const val TARGET_REACH = 0.6f

        /** Fighters an arrow glances off with a spark. */
        val ARMOURED = setOf(UnitKind.Knight, UnitKind.BlightKing, UnitKind.Ram, UnitKind.Shield)

        val CLAWS = setOf(UnitKind.Wolf, UnitKind.Bats, UnitKind.Spiderling, UnitKind.Spider)

        /** Big bodies strike a little lower. */
        val HEAVY = setOf(UnitKind.Rider, UnitKind.Guard, UnitKind.Knight, UnitKind.BlightKing, UnitKind.Ram)
    }
}
