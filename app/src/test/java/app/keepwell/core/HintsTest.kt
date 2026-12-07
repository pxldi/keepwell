package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** Roadmap F5: one line, once, the first time a system shows up. */
class HintsTest {
    private val day = LocalDate.of(2026, 12, 7)

    /** The first-time moments for the army, already shown, so the older hints can be tested alone. */
    private val army = setOf(Hint.Camp, Hint.Workshop, Hint.Train, Hint.Raid)

    /** A village after the tour whose army moments are spent. */
    private fun bare() = Start.village().copy(tour = Tour.Done, hints = army)

    @Test fun aPileExplainsItselfOnce() {
        val s = bare()
        assertNull(Hints.due(s, day))
        val piled = s.copy(pile = Stock(food = 5))
        assertEquals(Hint.Piles, Hints.due(piled, day))
        assertNull(Hints.due(Hints.seen(piled, Hint.Piles), day))
    }

    @Test fun nothingWhileTheTourRuns() {
        val s = Start.village().copy(pile = Stock(food = 5))
        if (s.tour != Tour.Done) assertNull(Hints.due(s, day))
    }

    @Test fun theDefenceWaitsForTheSecondDayAndATower() {
        val bare = bare().copy(activeDays = setOf(day))
        val s = bare.copy(buildings = bare.buildings + Building(50, Kind.Tower, 1, 10, 10))
        assertNull(Hints.due(s, day))
        assertNull("no tower, no word about a defence", Hints.due(bare.copy(activeDays = setOf(day, day.plusDays(1))), day))
        val next = s.copy(activeDays = setOf(day, day.plusDays(1)))
        assertEquals(Hint.Defence, Hints.due(next, day))
        assertNull(Hints.due(next.copy(defendedOn = day), day))
    }

    @Test fun aBuildingGoingUpOffersFocus() {
        val s = Start.village().copy(tour = Tour.Done, store = Stock(food = 500, timber = 500, embers = 100))
        val (x, z) = Village.freeSpot(s, Kind.Farm)!!
        val built = Actions.build(s, Kind.Farm, x, z, 0L)!!
        assertEquals(Hint.Focus, Hints.due(built, day))
    }

    @Test fun aFullStoreExplainsThePiles() {
        val s = Start.village().copy(tour = Tour.Done)
        assertEquals(Hint.Full, Hints.due(s.copy(store = Storage.cap(s)), day))
    }

    @Test fun theLockIsOfferedOnTheThirdDay() {
        val days = (0L until Hints.LOCK_DAYS).map { day.minusDays(it) }.toSet()
        val s = bare().copy(defendedOn = day, activeDays = days)
        assertEquals(Hint.Lock, Hints.due(s, day))
        assertNull(Hints.due(s.copy(activeDays = days.drop(1).toSet()), day))
    }

    @Test fun aSprungTrapExplainsTheRearm() {
        val s = Start.village().copy(tour = Tour.Done, hints = setOf(Hint.Piles), traps = listOf(Trap(10, 10, TrapKind.Spike, armed = false)))
        assertEquals(Hint.Traps, Hints.due(s, day))
    }
}
