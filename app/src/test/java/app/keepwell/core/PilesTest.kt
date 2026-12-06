package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Roadmap B1: food and timber wait in a pile at their yard until the owner taps it. */
class PilesTest {
    private val day = LocalDate.of(2026, 3, 2)

    private fun withYards(vararg kinds: Kind): GameState {
        var s = Start.village().copy(habits = listOf(Habit("cook", "Cook", yields = Res.Food), Habit("walk", "Walk", yields = Res.Timber)))
        for ((i, k) in kinds.withIndex()) {
            val spot = Village.freeSpot(s, k)!!
            s = s.copy(buildings = s.buildings + Building(900 + i, k, 1, spot.first, spot.second))
        }
        return s
    }

    @Test fun aKeptHabitFillsThePileAtItsYard() {
        val s = withYards(Kind.Farm, Kind.Lumber)
        val before = s.store
        val kept = Actions.checkHabit(s, "cook", day)
        assertEquals("the store waits for the tap", before.food, kept.store.food)
        assertTrue(kept.pile.food > 0)
        assertTrue(Piles.ready(kept, Kind.Farm))
        assertFalse(Piles.ready(kept, Kind.Lumber) && kept.pile.timber == 0)
    }

    @Test fun withoutAYardTheHabitPaysStraightIntoTheStore() {
        val s = withYards().let { it.copy(buildings = it.buildings.filter { b -> b.kind != Kind.Farm }) }
        val kept = Actions.checkHabit(s, "cook", day)
        assertEquals(0, kept.pile.food)
        assertTrue(kept.store.food > s.store.food)
    }

    @Test fun nothingIsLostAndOneTapCollectsEverything() {
        var s = withYards(Kind.Farm, Kind.Lumber)
        val start = s.store + s.pile
        var paid = Stock()
        for (n in 0L until 5) {
            val d = day.plusDays(n)
            val before = s.store + s.pile
            s = Actions.checkHabit(Actions.checkHabit(s, "cook", d), "walk", d)
            paid += s.store + s.pile - before
        }
        val collected = Piles.collect(s)
        assertEquals(start + paid, collected.store)
        assertTrue(collected.pile.isEmpty)
        assertEquals("a second tap changes nothing", collected, Piles.collect(collected))
    }

    @Test fun twoFarmsShareThePile() {
        val s = withYards(Kind.Farm, Kind.Farm).copy(pile = Stock(food = 9))
        val farms = s.buildings.count { it.kind == Kind.Farm }
        assertEquals((9 + farms - 1) / farms, Piles.at(s, Kind.Farm))
    }
}
