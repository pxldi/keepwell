package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Roadmap B2: the Hearth holds a base, and granaries, timber yards and ember chests add to it. */
class StorageTest {
    private val day = LocalDate.of(2026, 3, 2)

    private fun hearth(level: Int, vararg more: Building): GameState {
        val s = Start.village()
        return s.copy(buildings = s.buildings.map { if (it.kind == Kind.Hall) it.copy(level = level) else it } + more)
    }

    @Test fun theHearthHoldsABaseAndStoragesAddToIt() {
        val bare = hearth(1)
        assertEquals(Stock(food = 200, timber = 200, iron = 20, embers = 60), Storage.cap(bare))
        val stored = hearth(1, Building(20, Kind.Granary, 1, 2, 2), Building(21, Kind.TimberYard, 1, 6, 2))
        assertEquals(350, Storage.cap(stored).food)
        assertEquals(350, Storage.cap(stored).timber)
        // Iron is held only by the Hearth and the forge.
        val forged = hearth(4, Building(22, Kind.Forge, 2, 2, 6))
        assertEquals(Kind.Hall.levels[3].holds.iron + Kind.Forge.levels[1].holds.iron, Storage.cap(forged).iron)
    }

    @Test fun eachStorageLevelIsGatedByTheHearth() {
        for (k in Storage.KINDS) for (h in 1..5) {
            val top = Village.maxLevel(hearth(h), k)
            assertTrue("$k at Hearth $h: $top", top <= k.levels.size)
        }
        assertEquals(1, Village.maxLevel(hearth(1), Kind.Granary))
        assertEquals(4, Village.maxLevel(hearth(4), Kind.Granary))
        assertEquals(0, Village.maxLevel(hearth(1), Kind.EmberChest))
    }

    @Test fun everyHearthCostFitsTheStoreItsStoragesCanHold() {
        // A plain village can always save for the next Hearth: the Hearth's base plus every storage at
        // its top level holds the next Hearth's cost.
        for (h in 1 until Kind.Hall.levels.size) {
            val cost = Kind.Hall.levels[h].cost
            var s = hearth(h)
            for (k in Storage.KINDS + Kind.Forge) {
                val top = Village.maxLevel(s, k)
                repeat(k.counts[h - 1]) { i -> if (top > 0) s = s.copy(buildings = s.buildings + Building(100 + s.buildings.size + i, k, top, 0, 0)) }
            }
            assertNull("Hearth ${h + 1}: ${Storage.tooBig(s, cost)}", Storage.tooBig(s, cost))
        }
    }

    @Test fun aFullStoreLeavesTheHarvestInThePile() {
        val s = hearth(1).copy(store = Stock(food = 200, timber = 190), habits = listOf(Habit("a", "Read")))
        assertTrue(Storage.full(s, Res.Food))
        val kept = Actions.checkHabit(s, "a", day)
        assertEquals(200, kept.store.food)
        assertEquals(200, kept.store.timber)
        // Nothing is taken away: what does not fit waits in a pile until there is room.
        assertEquals(Village.harvest(s).food, kept.pile.food)
        assertEquals(Village.harvest(s).timber - 10, kept.pile.timber)
    }

    @Test fun aCostTheStoreCannotHoldSaysWhatToBuild() {
        val s = hearth(1)
        assertEquals("The store holds only 200 dew. Build or upgrade a dew basin", Storage.tooBig(s, Stock(food = 300)))
        assertNull(Storage.tooBig(s, Stock(food = 200)))
    }
}
