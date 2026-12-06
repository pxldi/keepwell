package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The air post of roadmap C5: a defence from Kindling that shoots only fliers. */
class AirPostTest {
    private fun village(hearth: Int): GameState {
        val s = Start.village()
        return s.copy(
            buildings = s.buildings.map { if (it.kind == Kind.Hall) it.copy(level = hearth) else it },
            store = Stock(food = 999, timber = 999, iron = 999, embers = 999),
        )
    }

    @Test fun itOpensAtKindling() {
        assertNotNull(Village.blockedBuild(village(1), Kind.AirPost))
        assertNull(Village.blockedBuild(village(2), Kind.AirPost))
    }

    @Test fun inADefenceItAimsOnlyAtFliers() {
        val s = village(2).let { it.copy(buildings = it.buildings + Building(90, Kind.AirPost, 1, 30, 30)) }
        val post = Campaign.villageSites(s).first { it.label == Kind.AirPost.label }
        assertTrue(post.airOnly)
        assertEquals(Campaign.AIR_RANGE, post.range)

        val site = post.copy(x = 8f, z = 8f)
        val b = Battle(listOf(site), emptyList(), mapOf(Troop.Warden to 1, Troop.Wisp to 1), emptyMap(), seed = 1, field = Campaign.FIELD)
        assertTrue(b.deploy(Troop.Warden, 11f, 8f))
        assertTrue(b.deploy(Troop.Wisp, 13f, 8f))
        val brute = b.fighters.first { it.troop == Troop.Warden }
        val wisp = b.fighters.first { it.troop == Troop.Wisp }
        repeat(20) { if (wisp.hp == wisp.maxHp) b.step() }
        assertTrue("the wisp was shot", wisp.hp < wisp.maxHp)
        assertEquals("the brute on foot was not", brute.maxHp, brute.hp)
    }
}
