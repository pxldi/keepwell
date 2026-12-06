package app.keepwell.ui

import app.keepwell.core.Battle
import app.keepwell.core.BattleEvent
import app.keepwell.core.Models
import app.keepwell.core.Spell
import app.keepwell.core.Spells
import app.keepwell.core.TrapKind
import app.keepwell.stage.Fx
import kotlin.math.floor
import kotlin.math.hypot

/**
 * Works out from each battle tick who was hurt, what fell and how hard, and queues the scene's
 * one-off effects for it in [out] (godot/fx.gd). Health is compared before and after the tick, so
 * every source of damage counts: blows, arrows, mortars, spells and traps.
 *
 * A hit by an arrow or a shell lands when the shot does on screen, [FLIGHT] seconds of battle time
 * after the tick, so its flash and its fall wait that long. With [motion] off (the system's
 * animations are off) nothing shakes or is knocked about; the flashes and the dust stay.
 */
internal class BattleFx(private val b: Battle, private val motion: Boolean) {
    val out = Fx()

    /** Battle seconds the sim holds after the main building falls, so the blow lands. */
    var hold = 0f

    private val fighterHp = HashMap<Int, Int>()
    private val siteHp = IntArray(b.structures.size) { b.structures[it].hp }
    private val lands = HashMap<Int, Float>()

    private class Due(val at: Float, val kind: Int, val id: Int, val x: Float, val y: Float, val z: Float, val size: Float)
    private val due = ArrayList<Due>()

    /** Call before a tick or a cast. */
    fun before() {
        for (f in b.fighters) fighterHp[f.id] = f.hp
        for (s in b.structures) siteHp[s.id] = s.hp
    }

    /** Call after the tick or the cast, with what it did. */
    fun after(events: List<BattleEvent>) {
        val shots = events.filterIsInstance<BattleEvent.Shot>()
        val blows = events.filterIsInstance<BattleEvent.Blow>()
        val now = b.time
        val m = if (motion) 1f else 0f
        for (f in b.fighters) {
            val old = fighterHp[f.id] ?: continue
            if (f.hp >= old) continue
            fighterHp[f.id] = f.hp
            val shot = shots.firstOrNull { hypot(it.toX - f.x, it.toZ - f.z) < if (it.mortar) MORTAR_REACH else SHOT_REACH }
            val at = if (shot != null) now + FLIGHT else now
            // Knocked away from whoever hit it: the shooter, or the middle of a blow, which lies towards the striker.
            var dx = 0f
            var dz = 0f
            if (shot != null && !shot.mortar) { dx = f.x - shot.fromX; dz = f.z - shot.fromZ } else blows.minByOrNull { hypot(it.x - f.x, it.z - f.z) }
                ?.takeIf { hypot(it.x - f.x, it.z - f.z) < 1.2f }?.let { dx = f.x - it.x; dz = f.z - it.z }
            val d = hypot(dx, dz)
            if (d > 1e-3f) { dx /= d; dz /= d } else { dx = 0f; dz = 0f }
            val hard = ((old - f.hp).toFloat() / f.maxHp * 2.5f).coerceIn(0.35f, 1f)
            due += Due(at, Fx.HURT, f.id, dx, m, dz, hard)
            if (!f.alive) {
                lands[f.id] = at
                // The poof comes as the body hits the ground, a moment into the fall (place in BattleScreen.kt).
                due += Due(at + 0.25f, Fx.POOF, f.id, f.x, 0f, f.z, Models.height(f.kind) + 0.3f)
            }
        }
        for (s in b.structures) {
            val old = siteHp[s.id]
            if (s.hp >= old) continue
            siteHp[s.id] = s.hp
            if (!s.alive) {
                // A building swaps to rubble at once, so its dust does not wait for the shot.
                if (s.site.wall) {
                    due += Due(now, Fx.RAZE, s.id, s.x, -1f, s.z, 1f)
                    continue
                }
                due += Due(now, Fx.RAZE, s.id, s.x, if (s.site.main) 1f else 0f, s.z, s.site.size.toFloat())
                if (motion) {
                    val amp = SHAKE[s.site.size.coerceIn(1, SHAKE.size) - 1] * if (s.site.main) 2f else 1f
                    due += Due(now, Fx.SHAKE, 0, 0f, if (s.site.main) 0.45f else 0.3f, 0f, amp)
                }
                if (s.site.main) hold = HOLD
                continue
            }
            val shot = shots.firstOrNull { hypot(it.toX - s.x, it.toZ - s.z) < s.radius + SHOT_REACH }
            val at = if (shot != null) now + FLIGHT else now
            val hard = ((old - s.hp).toFloat() / s.site.hp * 6f).coerceIn(0.3f, 1f)
            if (s.site.wall) due += Due(at, Fx.HIT_WALL, s.id, floor(s.x), m, floor(s.z), hard)
            else due += Due(at, Fx.HIT_SITE, s.id, s.x, m, s.z, hard)
        }
        // Fiery blasts from Ember Burst and Fire Jar traps kick up a dust burst and shake the camera.
        for (e in events) when {
            e is BattleEvent.Cast && e.spell == Spell.Burst -> {
                due += Due(now, Fx.POOF, 0, e.x, 0f, e.z, Spells.BURST_RADIUS)
                if (motion) due += Due(now, Fx.SHAKE, 0, 0f, 0.32f, 0f, 0.12f)
            }
            e is BattleEvent.Sprung && e.kind == TrapKind.Fire -> {
                due += Due(now, Fx.POOF, 0, e.x, 0f, e.z, e.kind.radius * 1.25f)
                if (motion) due += Due(now, Fx.SHAKE, 0, 0f, 0.26f, 0f, 0.09f)
            }
        }
    }

    /** Battle time at which fighter [id] is seen to fall: when the blow or the shot that killed it lands. */
    fun fallsAt(id: Int): Float = lands[id] ?: b.time

    /** Moves the effects due by battle time [now] into [out]. */
    fun frame(now: Float) {
        if (due.isEmpty()) return
        val it = due.iterator()
        while (it.hasNext()) {
            val d = it.next()
            if (d.at > now) continue
            out.add(d.kind, d.id, d.x, d.y, d.z, d.size)
            it.remove()
        }
    }

    companion object {
        /** Seconds an arrow is in the air on screen (the Shot flash in BattleScreen.kt's Overlay). */
        const val FLIGHT = 0.3f
        const val SHOT_REACH = 0.45f
        /** A shell hurts everyone near where it lands (Site.splash), so they all wait for it. */
        const val MORTAR_REACH = 1.6f
        /** World units the camera shakes when a building of size 1, 2 or 3 falls; the main one shakes twice as hard. */
        val SHAKE = floatArrayOf(0.06f, 0.1f, 0.15f)
        const val HOLD = 0.08f
    }
}
