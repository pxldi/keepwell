package app.keepwell.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    private val today = LocalDate.of(2026, 12, 4)
    private fun days(vararg back: Long) = back.map { today.minusDays(it) }.toSet()

    @Test fun firstCheckPaysBase() {
        assertEquals(Rules.HABIT_BASE, Rules.habitReward(Habit("a", "Read"), today))
    }

    @Test fun momentumGrowsAndCaps() {
        val h = Habit("a", "Read", doneOn = (1L..14L).map { today.minusDays(it) }.toSet())
        assertEquals(Rules.MOMENTUM_CAP, Rules.momentum(h, today))
    }

    @Test fun aMissDentsMomentumByOne() {
        val kept = Habit("a", "Read", doneOn = days(1, 2, 3, 4, 5))
        val missed = Habit("a", "Read", doneOn = days(2, 3, 4, 5))
        assertEquals(Rules.momentum(kept, today) - 1, Rules.momentum(missed, today))
    }

    @Test fun dayAfterAMissPaysTheComebackBonus() {
        val h = Habit("a", "Read", doneOn = days(2, 3))
        assertEquals(Rules.HABIT_BASE + 2 + Rules.COMEBACK_BONUS, Rules.habitReward(h, today))
    }

    @Test fun timesPerWeekStopsBeingDueOnceMet() {
        // 2026-12-04 is a Friday; Monday is 2026-11-30.
        val h = Habit("r", "Run", Schedule.TimesPerWeek(2), doneOn = days(1, 3))
        assertEquals(false, Rules.isDue(h, today))
        assertEquals(true, Rules.isDue(h.copy(doneOn = days(1, 6)), today))
    }

    @Test fun aWeeklyHabitKeptOnEveryAskedDayReachesTheCap() {
        // Three a week asks six days in two weeks; all six kept is full momentum, like 14 of 14 for a daily one.
        val h = Habit("r", "Run", Schedule.TimesPerWeek(3), doneOn = days(1, 3, 5, 8, 10, 12))
        assertEquals(6, Rules.asked(h))
        assertEquals(Rules.MOMENTUM_CAP, Rules.momentum(h, today))
        // Half its days kept is half of the scale.
        assertEquals(7, Rules.momentum(h.copy(doneOn = days(1, 8, 10)), today))
    }

    @Test fun aWeeklyHabitComesBackAfterAShortWeek() {
        // 2026-12-04 is a Friday. Last week (23 to 29 Nov) had one run of three.
        val short = Habit("r", "Run", Schedule.TimesPerWeek(3), doneOn = days(9))
        assertTrue(Rules.comeback(short, today))
        // A full last week is no comeback, and neither is a second keep this week.
        assertEquals(false, Rules.comeback(short.copy(doneOn = days(7, 9, 11)), today))
        assertEquals(false, Rules.comeback(short.copy(doneOn = days(1, 9)), today))
        // A habit never kept has nothing to come back from.
        assertEquals(false, Rules.comeback(short.copy(doneOn = emptySet()), today))
    }

    @Test fun aWeeklyHabitPastItsCountPaysNothingButIsStillKept() {
        val h = Habit("r", "Run", Schedule.TimesPerWeek(2), doneOn = days(1, 3))
        assertEquals(0, Rules.pays(h, today))
        val s = GameState(habits = listOf(h))
        val after = Actions.checkHabit(s, "r", today)
        assertEquals("nothing paid once the count is met", s.store.food, after.store.food)
        assertTrue("the day is still on the record", today in after.habits.single().doneOn)
        assertTrue(Rules.pays(h.copy(doneOn = days(1)), today) > 0)
    }

    @Test fun leavingFocusEarlyKeepsHalfAndTakesNothing() {
        val s = GameState(store = Stock(embers = 50))
        val after = Actions.finishFocus(s, FocusResult(minutesDone = 10, minutesPlanned = 25), today)
        assertEquals(55, after.store.embers)
    }

    @Test fun finishingFocusPaysTheBonus() {
        assertEquals(30, Rules.focusReward(FocusResult(25, 25)))
    }

    @Test fun aWeeklyHabitWithItsCountMetLeavesTheDaysCount() {
        // Friday: Tuesday and Thursday already met twice a week.
        val met = Habit("r", "Run", Schedule.TimesPerWeek(2), doneOn = days(1, 3))
        val keptToday = Habit("w", "Walk", doneOn = days(0))
        val open = Habit("d", "Read")
        assertEquals(listOf(keptToday, open), Rules.forToday(listOf(met, keptToday, open), today))
    }

    @Test fun aHabitPaysTheResourceItYields() {
        val s = GameState(habits = listOf(Habit("a", "Walk", yields = Res.Timber)))
        val after = Actions.checkHabit(s, "a", today)
        assertEquals(Rules.HABIT_BASE, after.store.timber)
        assertEquals(0, after.store.food)
    }
}
