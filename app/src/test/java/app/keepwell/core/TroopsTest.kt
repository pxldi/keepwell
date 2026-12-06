package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The troops of roadmap C3: a shield-bearer at Kindling and a sling thrower at Ember. */
class TroopsTest {
    private fun village(hearth: Int): GameState {
        val s = Start.village()
        return s.copy(buildings = s.buildings.map { if (it.kind == Kind.Hall) it.copy(level = hearth) else it })
    }

    @Test fun eachOpensWithItsWorkshopLevel() {
        fun with(hearth: Int, workshop: Int) = village(hearth).let {
            it.copy(buildings = it.buildings + Building(90, Kind.Barracks, workshop, 4, 4) + Building(91, Kind.Camp, 1, 8, 4))
        }
        assertEquals("Needs workshop level 2", Actions.blockedTrain(with(1, 1), Troop.Shield))
        assertNull(Actions.blockedTrain(with(2, 2), Troop.Shield))
        assertEquals("Needs workshop level 3", Actions.blockedTrain(with(2, 2), Troop.Slinger))
        assertNull(Actions.blockedTrain(with(3, 3), Troop.Slinger))
        // The Hearth gates the workshop's levels, so each still opens at its Hearth level.
        assertEquals(2, Troop.Shield.hearth)
        assertEquals(3, Troop.Slinger.hearth)
    }

    @Test fun aTowerAimsAtTheShieldFirst() {
        val tower = Site("tower_1", 8f, 8f, 1, 400, damage = 10, range = 8f, label = "tower")
        val b = Battle(listOf(tower), emptyList(), mapOf(Troop.Warden to 1, Troop.Shield to 1), emptyMap(), seed = 1, field = Campaign.FIELD)
        // The brute stands nearer the tower than the shield does.
        assertTrue(b.deploy(Troop.Warden, 12f, 8f))
        assertTrue(b.deploy(Troop.Shield, 14.5f, 8f))
        val brute = b.fighters.first { it.troop == Troop.Warden }
        val shield = b.fighters.first { it.troop == Troop.Shield }
        // Step until the tower's first shot lands on one of them.
        repeat(50) { if (brute.hp == brute.maxHp && shield.hp == shield.maxHp) b.step() }
        assertEquals("the brute is untouched", brute.maxHp, brute.hp)
        assertTrue("the shield took the shot", shield.hp < shield.maxHp)
    }

    @Test fun aSlingerHitsFliersTwiceAsHard() {
        assertEquals(2f, UnitKind.Slinger.vsAir)
        // A far, sturdy hut keeps the battle going.
        val hut = Site("hut", 15f, 15f, 1, 100_000)
        val b = Battle(listOf(hut), listOf(Post(UnitKind.Bats, 2f, 0f, 1)), mapOf(Troop.Slinger to 1), emptyMap(), seed = 1, field = Campaign.FIELD)
        assertTrue(b.deploy(Troop.Slinger, -1f, 0f))
        val bats = b.fighters.first { it.kind == UnitKind.Bats }
        val slinger = b.fighters.first { it.troop == Troop.Slinger }
        val full = bats.hp
        repeat(200) { if (bats.hp == full) b.step() }
        assertEquals(slinger.damage * 2, full - bats.hp)
    }

    @Test fun everyTroopHasAModelAndARole() {
        for (t in Troop.entries) assertNull("${t.name} has a unit", Models.unit(t.unit).takeIf { it.isBlank() })
    }

    @Test fun eachTroopResearchesOnItsOwnLadder() {
        for (t in Troop.entries) assertEquals("${t.name} has a cost per level", Village.LEVEL_MULT.size - 1, t.research.size)
        // The late troops lean on timber and leave the campaign's iron alone.
        assertTrue(Troop.Shield.research.all { it.timber > 0 && it.iron < Troop.Warden.research[0].iron * 2 })
        assertTrue(Troop.Slinger.research.all { it.timber > it.food / 2 })

        val start = village(3).let { it.copy(store = Stock(food = 500, timber = 500, iron = 500)) }
        val spot = Village.freeSpot(start, Kind.Forge)!!
        val withForge = start.copy(buildings = start.buildings + Building(999, Kind.Forge, 1, spot.first, spot.second))
        val after = Actions.research(withForge, Troop.Slinger)
        assertNotNull(after)
        assertEquals(withForge.store - Troop.Slinger.research[0], after!!.store)
        assertEquals(2, Village.troopLevel(after, Troop.Slinger))
    }
}
