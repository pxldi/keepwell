package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** A habit knows the day it was made, so its history and momentum start there. */
class HabitStartTest {
    private val day = LocalDate.of(2026, 12, 6)

    @Test fun aNewHabitStartsTodayAndAnEditKeepsItsStart() {
        var s = Actions.saveHabit(Start.village(), Habit("read", "Read"), day)
        assertEquals(day, s.habits.single().since)
        s = Actions.saveHabit(s, Habit("read", "Read more"), day.plusDays(9))
        assertEquals(day, s.habits.single().since)
    }

    @Test fun anOlderFileStartsEachHabitOnItsFirstKeptDay() {
        val s = GameState(
            habits = listOf(
                Habit("read", "Read", doneOn = setOf(day, day.minusDays(4), day.minusDays(2))),
                Habit("run", "Run"),
            ),
        )
        val old = Save.encode(s).replace("\"version\":${Save.CURRENT}", "\"version\":8")
        val habits = Save.decode(old).habits.associateBy { it.id }
        assertEquals(day.minusDays(4), habits.getValue("read").since)
        assertNull("never kept: no start to guess", habits.getValue("run").since)
        assertEquals("a current file keeps what it says", s, Save.decode(Save.encode(s)))
    }

    @Test fun theFrozenSavesStartOnTheirFirstKeptDay() {
        val s = Save.decode(javaClass.getResource("/saves/v7-mid.json")!!.readText())
        for (h in s.habits) assertEquals(h.id, h.doneOn.minOrNull(), h.since)
    }

    @Test fun momentumGrowsADayAtATimeFromTheStart() {
        // Momentum is the days kept in the last 14, so a new habit ramps up; it is not a rate since the start.
        var h = Habit("read", "Read", since = day)
        assertEquals(0, Rules.momentum(h, day))
        h = h.copy(doneOn = setOf(day, day.plusDays(1), day.plusDays(2)))
        assertEquals(3, Rules.momentum(h, day.plusDays(3)))
        assertEquals("today's keep counts from tomorrow", 2, Rules.momentum(h, day.plusDays(2)))
    }
}
