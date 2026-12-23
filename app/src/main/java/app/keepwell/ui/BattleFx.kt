package app.keepwell.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.keepwell.audio.BattleSfx
import app.keepwell.core.Battle
import app.keepwell.core.BattleEvent
import app.keepwell.core.Fighter
import app.keepwell.core.Models
import app.keepwell.core.Side
import app.keepwell.core.Spell
import app.keepwell.core.Spells
import app.keepwell.core.Structure
import app.keepwell.core.TrapKind
import app.keepwell.core.UnitKind
import app.keepwell.stage.Fx
import app.keepwell.stage.ShotKind
import app.keepwell.ui.kit.KwColors
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot

/**
 * Works out from each battle tick who was hurt, what fell and how hard, and queues the scene's
 * one-off effects for it in [out] (godot/fx.gd, godot/battle.gd). Health is compared before and
 * after the tick, so every source of damage counts: blows, arrows, mortars, spells and traps.
 *
 * A hit by a shot lands when the shot does on screen, [flight] seconds of battle time after the
 * tick, so its flash, its fall and the health bar's drop ([shownHp]) wait that long. Each shot
 * is sent to the scene with its shooter, its target and that time; audio/BattleSfx hears it with
 * the same [flight]. With [motion] off (the system's animations are off) nothing shakes or is knocked
 * about; the flashes, the shots and the dust stay.
 */
internal class BattleFx(private val b: Battle, private val motion: Boolean) {
    val out = Fx()

    /** Battle seconds the sim holds after the main building falls, so the blow lands. */
    var hold = 0f

    /** Battle seconds that pass in a second on screen: 2 while the fight runs fast. */
    var rate = 1f

    private val fighterHp = HashMap<Int, Int>()
    private val siteHp = IntArray(b.structures.size) { b.structures[it].hp }
    private val lands = HashMap<Int, Float>()

    /** The health a fighter's bar shows while hits on it are still in the air, and how many are. */
    private val shown = HashMap<Int, Int>()
    private val pending = HashMap<Int, Int>()

    /** The actor each tower follows, -1 for none. */
    private val aims = IntArray(b.structures.size) { -1 }

    private class Due(
        val at: Float, val kind: Int, val id: Int, val x: Float, val y: Float, val z: Float, val size: Float,
        val u: Float = 0f, val v: Float = 0f, val w: Float = 0f, val t: Float = 0f,
        /** For a hurt: the health the bar shows once it lands. */
        val hp: Int = -1,
    )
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
        for (s in shots) launch(s, now, m)
        for (f in b.fighters) {
            val old = fighterHp[f.id] ?: continue
            if (f.hp >= old) continue
            fighterHp[f.id] = f.hp
            val shot = shots.firstOrNull { hypot(it.toX - f.x, it.toZ - f.z) < if (it.mortar) MORTAR_REACH else SHOT_REACH }
            val at = if (shot != null) now + flight(shot) else now
            // Knocked away from whoever hit it: the shooter, the shell's landing, or the middle of a
            // blow, which lies towards the striker.
            var dx = 0f
            var dz = 0f
            if (shot != null) {
                if (shot.mortar) { dx = f.x - shot.toX; dz = f.z - shot.toZ } else { dx = f.x - shot.fromX; dz = f.z - shot.fromZ }
            } else blows.minByOrNull { hypot(it.x - f.x, it.z - f.z) }
                ?.takeIf { hypot(it.x - f.x, it.z - f.z) < 1.2f }?.let { dx = f.x - it.x; dz = f.z - it.z }
            val d = hypot(dx, dz)
            if (d > 1e-3f) { dx /= d; dz /= d } else { dx = 0f; dz = 0f }
            val hard = ((old - f.hp).toFloat() / f.maxHp * 2.5f).coerceIn(0.35f, 1f)
            if (at > now) {
                if (f.id !in shown) shown[f.id] = old
                pending[f.id] = (pending[f.id] ?: 0) + 1
            }
            due += Due(at, Fx.HURT, f.id, dx, m, dz, hard, hp = if (at > now) f.hp else -1)
            if (!f.alive) {
                lands[f.id] = at
                // A puff as the body hits the ground, and the dust it breaks into (place in BattleScreen.kt).
                due += Due(at + FALL, Fx.POOF, f.id, f.x, 0f, f.z, Models.height(f.kind) * 0.7f + 0.2f)
                due += Due(at + BREAK, Fx.POOF, f.id, f.x, 0f, f.z, Models.height(f.kind) + 0.35f)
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
            val at = if (shot != null) now + flight(shot) else now
            val hard = ((old - s.hp).toFloat() / s.site.hp * 6f).coerceIn(0.3f, 1f)
            if (s.site.wall) due += Due(at, Fx.HIT_WALL, s.id, floor(s.x), m, floor(s.z), hard)
            else due += Due(at, Fx.HIT_SITE, s.id, s.x, m, s.z, hard)
        }
        for (e in blows) {
            // A mortar's landing is the shell's own (godot/battle.gd); the rest are a fighter's blow.
            val by = e.by ?: continue
            val striker = striker(e, by) ?: continue
            val heavy = if (by in HEAVY) 1f else 0.55f
            due += Due(now, Fx.STRIKE, striker.id, e.x, m, e.z, heavy, if (by == UnitKind.Keeper) 1f else 0f)
        }
        // Fiery blasts from Ember Burst and Fire Jar traps kick up a dust burst and shake the camera.
        for (e in events) when {
            e is BattleEvent.Cast && e.spell == Spell.Burst -> {
                due += Due(now, Fx.POOF, 0, e.x, 0f, e.z, Spells.BURST_RADIUS)
                if (motion) due += Due(now, Fx.SHAKE, 0, 0f, 0.32f, 0f, 0.12f)
            }
            e is BattleEvent.Sprung -> {
                val fire = e.kind == TrapKind.Fire
                due += Due(now, Fx.TRAP, e.index, e.x, m, e.z, if (fire) e.kind.radius else 0.5f, if (fire) 1f else 0f)
                if (fire) {
                    due += Due(now, Fx.POOF, 0, e.x, 0f, e.z, e.kind.radius * 1.25f)
                    if (motion) due += Due(now, Fx.SHAKE, 0, 0f, 0.26f, 0f, 0.09f)
                }
            }
        }
        for (e in events) when (e) {
            // A Lantern Wisp mends nearby allies in a rising teal and gold halo.
            is BattleEvent.Heal -> {
                ring(now, e.x, e.z, 0.35f, 1.1f, Teal, fill = 0.32f, rise = true)
                ring(now, e.x, e.z, 0.23f, 0.72f, PaleGold, rise = true)
            }
            // A rally rings out gold round the Keeper.
            is BattleEvent.Rallied -> ring(now, e.x, e.z, 0.4f, 3f, KwColors.Sun)
            is BattleEvent.Cast -> when (e.spell) {
                Spell.Burst -> {
                    ring(now, e.x, e.z, Spells.BURST_RADIUS * 0.4f, Spells.BURST_RADIUS, Flare, fill = 0.55f)
                    ring(now, e.x, e.z, Spells.BURST_RADIUS, Spells.BURST_RADIUS, PaleGold)
                }
                Spell.Rally -> ring(now, e.x, e.z, 1f, 7f, KwColors.Sun)
                Spell.Lift -> ring(now, e.x, e.z, 1f, 9f, Mist)
            }
            else -> {}
        }
        aim()
    }

    private fun ring(now: Float, x: Float, z: Float, from: Float, to: Float, colour: Color, fill: Float = 0f, rise: Boolean = false) {
        due += Due(now, Fx.RING, if (rise) 1 else 0, x, if (rise) 0.25f else 0f, z, to, from, fill, Fx.rgb(colour.toArgb()), 0.6f / rate)
    }

    /** A brief ripple on the grass where a troop lands at ([x], [z]). */
    fun landed(x: Float, z: Float) =
        out.add(Fx.RING, 0, x, 0f, z, size = 1f, u = 0.25f, v = 0.18f, w = Fx.rgb(KwColors.Sun.toArgb()), t = 0.45f)

    /** Sends [s] to the scene with its shooter, its target and its flight. */
    private fun launch(s: BattleEvent.Shot, now: Float, m: Float) {
        val by = s.by
        val kind = when {
            s.mortar -> ShotKind.SHELL
            s.tower -> if (b.structures.firstOrNull { at(it, s) }?.site?.airOnly == true) ShotKind.BOLT else ShotKind.TOWER_ARROW
            by == null -> ShotKind.ARROW
            by.web > 0f -> ShotKind.WEB
            by == UnitKind.Hurler -> ShotKind.BOULDER
            by == UnitKind.Slinger || by == UnitKind.Bowman -> ShotKind.STONE
            else -> ShotKind.ARROW
        }
        val from = if (s.tower) b.structures.firstOrNull { at(it, s) }?.id ?: -1
        else b.fighters.firstOrNull { abs(it.x - s.fromX) < 1e-4f && abs(it.z - s.fromZ) < 1e-4f }?.id ?: -1
        val target = b.fighters.firstOrNull { abs(it.x - s.toX) < 1e-4f && abs(it.z - s.toZ) < 1e-4f }?.id ?: -1
        val seconds = flight(s) / rate
        due += Due(now, Fx.SHOT, from, s.fromX, m, s.fromZ, kind.toFloat(), s.toX, s.toZ, seconds, target.toFloat())
    }

    private fun at(st: Structure, s: BattleEvent.Shot) = st.site.damage > 0 && abs(st.x - s.fromX) < 1e-4f && abs(st.z - s.fromZ) < 1e-4f

    /** The fighter of kind [by] that dealt blow [e]: the nearest one that has just struck. */
    private fun striker(e: BattleEvent.Blow, by: UnitKind): Fighter? =
        b.fighters.filter { it.kind == by && it.alive && !it.moving && it.timer >= by.cooldown - 1e-3f }
            .minByOrNull { hypot(it.x - e.x, it.z - e.z) }

    /**
     * Tells each tower whom it follows: whom it would shoot now, by the rule of Battle.shoot. A
     * tower turns to its target before it shoots, so the shot leaves a barrel already aimed.
     */
    private fun aim() {
        for (s in b.structures) {
            if (s.site.damage <= 0 || s.site.wall) continue
            val mortar = s.site.splash > 0f
            val t = if (!s.alive) null else b.fighters.filter {
                it.alive && it.side == Side.Attack && hypot(it.x - s.x, it.z - s.z) <= s.site.range &&
                    (!mortar || (!it.kind.flies && hypot(it.x - s.x, it.z - s.z) >= s.site.blind)) && (!s.site.airOnly || it.kind.flies)
            }.minWithOrNull(compareBy<Fighter>({ !it.kind.draws }, { hypot(it.x - s.x, it.z - s.z) }))
            val id = t?.id ?: -1
            if (id == aims[s.id]) continue
            aims[s.id] = id
            out.add(Fx.AIM, s.id, s.x, 0f, s.z, id.toFloat())
        }
    }

    /** Battle seconds shot [s] is in the air on screen. */
    fun flight(s: BattleEvent.Shot): Float = if (s.mortar) MORTAR_FLIGHT else FLIGHT

    /** Battle time at which fighter [id] is seen to fall: when the blow or the shot that killed it lands. */
    fun fallsAt(id: Int): Float = lands[id] ?: b.time

    /** The health [f]'s bar shows: what it had until the hits in the air on it land. */
    fun shownHp(f: Fighter): Int = shown[f.id] ?: f.hp

    /** Moves the effects due by battle time [now] into [out]. */
    fun frame(now: Float) {
        if (due.isEmpty()) return
        val it = due.iterator()
        while (it.hasNext()) {
            val d = it.next()
            if (d.at > now) continue
            it.remove()
            out.add(d.kind, d.id, d.x, d.y, d.z, d.size, d.u, d.v, d.w, d.t)
            if (d.kind == Fx.HURT && d.hp >= 0) {
                val left = (pending[d.id] ?: 1) - 1
                if (left <= 0) { pending.remove(d.id); shown.remove(d.id) }
                else { pending[d.id] = left; shown[d.id] = minOf(shown[d.id] ?: d.hp, d.hp) }
            }
        }
    }

    companion object {
        private val Teal = Color(0xFF6CE9CE)
        private val PaleGold = Color(0xFFFFDF85)
        private val Flare = Color(0xFFFF8A3D)
        private val Mist = Color(0xFFDDEBFF)

        /** Seconds an arrow, a stone or a bolt is in the air on screen. */
        const val FLIGHT = 0.3f

        /** Seconds a mortar's shell is in the air: long enough to read its high arc. */
        const val MORTAR_FLIGHT = 0.7f

        /**
         * After a fatal hit lands: the body hits the ground, then breaks into dust (place in
         * BattleScreen.kt). The ground is hit when BattleSfx plays the fall.
         */
        const val FALL = BattleSfx.LAND_S
        const val BREAK = 1.0f
        const val SHOT_REACH = 0.45f
        /** A shell hurts everyone near where it lands (Site.splash), so they all wait for it. */
        const val MORTAR_REACH = 1.6f
        /** World units the camera shakes when a building of size 1, 2 or 3 falls; the main one shakes twice as hard. */
        val SHAKE = floatArrayOf(0.06f, 0.1f, 0.15f)
        const val HOLD = 0.08f

        /** Fighters whose blows land heavy: a bigger spark and a thud of dust. */
        private val HEAVY = setOf(UnitKind.Rider, UnitKind.Knight, UnitKind.BlightKing, UnitKind.Ram, UnitKind.Guard, UnitKind.Keeper, UnitKind.Warden)
    }
}
