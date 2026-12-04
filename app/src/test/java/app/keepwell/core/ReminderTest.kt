package app.keepwell.core

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderTest {
    private val friday = LocalDate.of(2026, 12, 4)
    private val vienna = ZoneId.of("Europe/Vienna")
    private val eight = LocalTime.of(8, 0)

    @Test fun laterTodayFiresToday() {
        val now = ZonedDateTime.of(friday, LocalTime.of(7, 59), vienna)
        assertEquals(ZonedDateTime.of(friday, eight, vienna), Rules.nextReminder(eight, now))
    }

    @Test fun theExactMinuteOrLaterFiresTomorrow() {
        val now = ZonedDateTime.of(friday, eight, vienna)
        assertEquals(ZonedDateTime.of(friday.plusDays(1), eight, vienna), Rules.nextReminder(eight, now))
    }

    @Test fun aTimeTheClockSkipsMovesForward() {
        // 2027-03-28 02:30 does not exist in Vienna: clocks jump from 02:00 to 03:00.
        val now = ZonedDateTime.of(LocalDate.of(2027, 3, 27), LocalTime.of(22, 0), vienna)
        val next = Rules.nextReminder(LocalTime.of(2, 30), now)
        assertEquals(LocalDate.of(2027, 3, 28), next.toLocalDate())
        assertEquals(LocalTime.of(3, 30), next.toLocalTime())
    }

    @Test fun aKeptHabitStaysQuiet() {
        val h = Habit("a", "Read", remindAt = eight, doneOn = setOf(friday))
        assertFalse(Rules.shouldRemind(h, friday))
        assertTrue(Rules.shouldRemind(h, friday.plusDays(1)))
    }

    @Test fun aWeeklyHabitWithItsTimesDoneStaysQuiet() {
        val h = Habit("a", "Run", Schedule.TimesPerWeek(2), remindAt = eight, doneOn = setOf(friday.minusDays(1), friday.minusDays(2)))
        assertFalse(Rules.shouldRemind(h, friday))
    }

    @Test fun noTimeMeansNoReminder() {
        assertFalse(Rules.shouldRemind(Habit("a", "Read"), friday))
    }

    @Test fun theTimeSurvivesASaveAndAnEdit() {
        val h = Habit("a", "Read", remindAt = LocalTime.of(7, 5))
        val s = Actions.saveHabit(GameState(), h)
        assertEquals(LocalTime.of(7, 5), Save.decode(Save.encode(s)).habits.single().remindAt)
        assertTrue(Save.encode(s).contains("\"07:05\""))
    }
}
