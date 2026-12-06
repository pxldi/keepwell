package app.keepwell.ui

import app.keepwell.core.Battle
import app.keepwell.core.BattleEvent
import app.keepwell.core.Campaign
import app.keepwell.core.Troop
import app.keepwell.stage.Fx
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
}
