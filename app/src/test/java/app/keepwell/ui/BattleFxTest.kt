package app.keepwell.ui

import app.keepwell.audio.BattleSfx
import app.keepwell.audio.Cues
import app.keepwell.audio.Sfx
import app.keepwell.core.Battle
import app.keepwell.core.BattleEvent
import app.keepwell.core.Campaign
import app.keepwell.core.Troop
import app.keepwell.stage.Fx
import app.keepwell.stage.Marks
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleFxTest {
    /** Plays a whole attack on the mill through [BattleFx] and returns the effects by kind, and the battle. */
    private fun play(motion: Boolean): Pair<Map<Int, List<FloatArray>>, Battle> {
        val t = Campaign.target("mill")!!
        val army = mapOf(Troop.Warden to 8, Troop.Archer to 6)
        val b = Battle(t.sites, t.posts, army, seed = 3, field = Campaign.FIELD)
        var i = 0
        for ((troop, n) in army) repeat(n) { b.deploy(troop, -1f, 8f + ((i++ % 7) - 3) * 0.8f) }
        val fx = BattleFx(b, motion)
        val all = ArrayList<FloatArray>()
        val fell = HashSet<Int>()
        val razed = HashSet<Int>()
        while (!b.ended) {
            fx.before()
            b.step()
            fx.after(b.events)
            for (e in b.events) when (e) {
                is BattleEvent.Fell -> fell += e.id
                is BattleEvent.Razed -> razed += e.id
                else -> {}
            }
            fx.frame(b.time + BattleFx.FLIGHT + 1f)
            val f = fx.out.drain()
            for (j in 0 until f.size / Fx.STRIDE) all += f.copyOfRange(j * Fx.STRIDE, (j + 1) * Fx.STRIDE)
        }
        val byKind = all.groupBy { it[0].toInt() }
        assertEquals("a poof for every fall", fell, byKind[Fx.POOF].orEmpty().map { it[1].toInt() }.toSet())
        assertEquals("dust for every razed building", razed, byKind[Fx.RAZE].orEmpty().map { it[1].toInt() }.toSet())
        return byKind to b
    }

    @Test fun everyHurtFallAndCollapseHasItsEffect() {
        val (fx, b) = play(motion = true)
        assertTrue("units flash", fx[Fx.HURT].orEmpty().isNotEmpty())
        assertTrue("buildings shake", fx[Fx.HIT_SITE].orEmpty().isNotEmpty())
        val main = b.structures.first { it.site.main }
        if (!main.alive) assertTrue("the main building shakes the camera", fx[Fx.SHAKE].orEmpty().any { it[5] >= BattleFx.SHAKE[main.site.size - 1] * 2f })
    }

    @Test fun withoutMotionNothingShakesOrIsKnocked() {
        val (fx, _) = play(motion = false)
        assertEquals(null, fx[Fx.SHAKE])
        assertTrue(fx[Fx.HURT].orEmpty().isNotEmpty())
        assertTrue(fx[Fx.HURT].orEmpty().all { it[3] == 0f })
    }

    /** The screen's loop (BattleScreen): every shot's launch is heard once, and every shot lands once. */
    @Test fun eachShotIsHeardLeavingOnce() {
        val t = Campaign.target("mill")!!
        val army = mapOf(Troop.Warden to 8, Troop.Archer to 6)
        val b = Battle(t.sites, t.posts, army, seed = 3, field = Campaign.FIELD)
        var i = 0
        for ((troop, n) in army) repeat(n) { b.deploy(troop, -1f, 8f + ((i++ % 7) - 3) * 0.8f) }
        val fx = BattleFx(b, motion = true)
        val heard = ArrayList<Sfx>()
        val sounds = BattleSfx(b, Random(5), landsAt = fx::fallsAt, airtime = fx::flight) { v, _, _ -> heard += v.sfx }
        val launches = ArrayList<Sfx>()
        while (!b.ended) {
            fx.before()
            b.step()
            fx.after(b.events)
            sounds.heard(b.events, b.time)
            for (e in b.events) if (e is BattleEvent.Shot) Cues.battle(e)?.let { launches += it }
            fx.frame(b.time)
            sounds.frame(b.time)
            fx.out.drain()
        }
        sounds.frame(b.time + 2f)
        assertTrue("the fight has shots", launches.isNotEmpty())
        for (sfx in launches.toSet()) assertEquals("$sfx", launches.count { it == sfx }, heard.count { it == sfx })
    }

    @Test fun aShellLandsWithItsBoomAfterItsLongerFlight() {
        val t = Campaign.target("mill")!!
        val b = Battle(t.sites, t.posts, emptyMap(), seed = 1, field = Campaign.FIELD)
        val fx = BattleFx(b, motion = true)
        val out = ArrayList<Pair<Sfx, Float>>()
        var now = 0f
        val sounds = BattleSfx(b, Random(2), airtime = fx::flight) { v, _, _ -> out += v.sfx to now }
        sounds.heard(listOf(BattleEvent.Shot(6f, 2f, 1.6f, 9f, 9f, tower = true, mortar = true)), 0f)
        while (now <= 2f) { sounds.frame(now); now += 0.01f }
        assertEquals(BattleFx.MORTAR_FLIGHT, out.last().second, 0.011f)
        assertTrue(out.last().first == Sfx.MortarBoom || out.last().first == Sfx.MortarBoom2)
    }

    @Test fun theFieldIsMarkedWithBarsAndWhereNoTroopMayLand() {
        val t = Campaign.target("mill")!!
        val b = Battle(t.sites, t.posts, mapOf(Troop.Warden to 8), seed = 3, field = Campaign.FIELD)
        val marks = Marks()
        fun kinds(): Map<Int, List<FloatArray>> {
            marks.clear()
            mark(marks, b, holdAt = null, now = 1f, blockedFlashAt = -1f, started = true) { it.hp }
            val m = marks.toArray()
            return (0 until m.size / Marks.STRIDE).map { m.copyOfRange(it * Marks.STRIDE, (it + 1) * Marks.STRIDE) }.groupBy { it[0].toInt() }
        }
        assertEquals("nobody is hurt yet", null, kinds()[Marks.BAR])
        assertEquals(b.structures.count { !it.site.wall }, kinds()[Marks.RING]!!.size)
        repeat(8) { b.deploy(Troop.Warden, -1f, 6f + it * 0.6f) }
        while (!b.ended) {
            b.step()
            val bars = kinds()[Marks.BAR].orEmpty()
            val hurt = b.fighters.filter { it.alive && it.hp < it.maxHp }
            assertEquals("a bar follows each hurt fighter", hurt.map { it.id }, bars.map { it[1].toInt() }.filter { it >= 0 })
            assertEquals("and stands over each hurt building", b.structures.count { it.alive && it.hp < it.site.hp }, bars.count { it[1] < 0f })
            assertTrue(bars.all { it[6] in 0f..1f })
        }
    }
}
