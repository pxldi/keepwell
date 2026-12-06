package app.keepwell.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreaksTest {
    private val day = LocalDate.of(2026, 12, 6)

    private fun kept(days: Int, gap: Int? = null) =
        Habit("read", "Read", doneOn = (0 until days).filter { it != gap }.map { day.minusDays(it.toLong()) }.toSet())

    @Test fun itMarksThreeSevenFourteenAndThirtyDays() {
        assertEquals(listOf(3, 7, 14, 30), (1..30).mapNotNull { Streaks.milestone(kept(it), day) })
    }

    @Test fun afterThirtyItMarksEveryThirty() {
        assertEquals(60, Streaks.milestone(kept(60), day))
        assertNull(Streaks.milestone(kept(45), day))
    }

    @Test fun aMissedDayStartsTheRunAgain() {
        assertNull(Streaks.milestone(kept(7, gap = 4), day))
        assertEquals(3, Streaks.milestone(kept(7, gap = 3), day))
    }

    @Test fun aDayNotKeptMarksNothing() {
        assertNull(Streaks.milestone(kept(7), day.plusDays(1)))
    }
}
