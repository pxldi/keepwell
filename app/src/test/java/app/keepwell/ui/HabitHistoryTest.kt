package app.keepwell.ui

import app.keepwell.core.Habit
import app.keepwell.core.Schedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The editor's history of one habit counts from the day it was made. */
class HabitHistoryTest {
    // A Sunday.
    private val today = LocalDate.of(2026, 12, 6)

    @Test fun aHabitMadeTodayShowsOneWeekAndSaysMomentumStartsTomorrow() {
        val h = Habit("read", "Read", doneOn = setOf(today), since = today)
        assertEquals(1, historyWeeks(h, today))
        assertEquals("only Sunday counts in its first week", 1, weekGoal(h, today.minusDays(6)))
        val text = momentumText(h, today)
        assertTrue(text, text.startsWith("New today. Momentum counts the days kept before today, so it starts tomorrow."))
    }

    @Test fun aYoungHabitCountsTheDaysSinceItBegan() {
        val h = Habit("read", "Read", doneOn = setOf(today.minusDays(3), today.minusDays(1), today), since = today.minusDays(3))
        assertEquals(
            "Momentum 2: kept 2 of the 3 days since it began, so its share of the harvest is 4% bigger. Today's keep counts from tomorrow.",
            momentumText(h, today),
        )
        val weekly = h.copy(schedule = Schedule.TimesPerWeek(3), doneOn = setOf(today.minusDays(2)))
        assertTrue(momentumText(weekly, today), "kept once in the 3 days since it began" in momentumText(weekly, today))
    }

    @Test fun anOldHabitShowsEightWeeksAndTheLastFourteenDays() {
        val h = Habit("read", "Read", doneOn = (1L..14L).map { today.minusDays(it) }.toSet(), since = today.minusDays(100))
        assertEquals(8, historyWeeks(h, today))
        assertEquals(7, weekGoal(h, today.minusDays(6)))
        assertTrue(momentumText(h, today).startsWith("Momentum 10: kept 14 of the 14 days it asked for in the last 14"))
        assertEquals("no start day shows the whole history", 8, historyWeeks(h.copy(since = null), today))
    }
}
