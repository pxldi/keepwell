package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** F40: a held finger streams troops, so 44 troops no longer take 44 taps. */
class DeployStreamTest {
    @Test fun theFirstTroopGoesAtOnceThenOneEachInterval() {
        val s = DeployStream(every = 0.1f)
        assertEquals(0, s.due(1f))
        s.start()
        assertEquals(1, s.due(0f))
        assertEquals(0, s.due(0.05f))
        assertEquals(1, s.due(0.06f))
        assertEquals(10, s.due(1f))
    }

    @Test fun stoppingEndsTheStream() {
        val s = DeployStream(every = 0.1f)
        s.start()
        s.stop()
        assertEquals(0, s.due(5f))
    }

    @Test fun aStreamOfDeploysPlaysTheSameEveryTime() {
        fun play(): BattleResult {
            val t = Campaign.target("den")!!
            val b = Battle(t.sites, t.posts, mapOf(Troop.Warden to 20), seed = 3, field = Campaign.FIELD)
            val s = DeployStream()
            s.start()
            // A finger held at the west edge for two seconds of 60 Hz frames, then the fight plays out.
            repeat(120) { frame ->
                repeat(s.due(1f / 60)) { if (!b.deploy(Troop.Warden, -1f, 6f + frame * 0.02f)) s.stop() }
            }
            return b.run()
        }
        val a = play()
        assertTrue("a two-second hold sends more than a handful", (a.spent[Troop.Warden] ?: 0) >= 16)
        assertEquals(a, play())
    }
}
