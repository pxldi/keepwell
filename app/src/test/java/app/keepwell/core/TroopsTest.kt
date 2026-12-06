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

    @Test fun eachOpensAtItsHearthLevel() {
        assertNotNull(Actions.blockedTrain(village(1), Troop.Shield))
        assertEquals(null, Actions.blockedTrain(village(2), Troop.Shield)?.takeIf { it.startsWith("Opens") })
        assertNotNull(Actions.blockedTrain(village(2), Troop.Slinger))
        assertEquals(null, Actions.blockedTrain(village(3), Troop.Slinger)?.takeIf { it.startsWith("Opens") })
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
}
