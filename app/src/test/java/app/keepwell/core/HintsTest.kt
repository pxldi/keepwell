package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** Roadmap F5: one line, once, the first time a system shows up. */
class HintsTest {
    private val day = LocalDate.of(2026, 12, 7)

    @Test fun aPileExplainsItselfOnce() {
        val s = Start.village().copy(tour = Tour.Done)
        assertNull(Hints.due(s, day))
        val piled = s.copy(pile = Stock(food = 5))
        assertEquals(Hint.Piles, Hints.due(piled, day))
        assertNull(Hints.due(Hints.seen(piled, Hint.Piles), day))
    }

    @Test fun nothingWhileTheTourRuns() {
        val s = Start.village().copy(pile = Stock(food = 5))
        if (s.tour != Tour.Done) assertNull(Hints.due(s, day))
    }

    @Test fun aSprungTrapExplainsTheRearm() {
        val s = Start.village().copy(tour = Tour.Done, hints = setOf(Hint.Piles), traps = listOf(Trap(10, 10, TrapKind.Spike, armed = false)))
        assertEquals(Hint.Traps, Hints.due(s, day))
    }
}
