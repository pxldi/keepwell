package app.keepwell.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    private val today = LocalDate.of(2026, 12, 4)
    private fun days(vararg back: Long) = back.map { today.minusDays(it) }.toSet()

    @Test fun aKeptHabitBringsInItsShareOfTheHarvest() {
        // Two habits due and no yards: each brings in half of the Hearth's garden, rounded up.
        val s = GameState(habits = listOf(Habit("a", "Read"), Habit("b", "Walk")))
        assertEquals(Village.BASE_HARVEST, Village.harvest(s))
        assertEquals(Stock(food = 13, timber = 13), Rules.harvestShare(s, s.habits[0], today))
        val after = Actions.checkHabit(s, "a", today)
        // The day's first keep also makes it a kept day, which pays its embers.
        assertEquals(Stock(food = 13, timber = 13, embers = Rules.DAY_EMBERS), after.store - s.store)
    }

    @Test fun keepingEveryHabitBringsInTheWholeHarvest() {
        val farm = Building(1, Kind.Farm, 2, 4, 4)
        val camp = Building(2, Kind.Lumber, 1, 8, 4)
        var s = GameState(buildings = listOf(farm, camp), habits = listOf(Habit("a", "Read"), Habit("b", "Walk"), Habit("c", "Stretch")))
        val harvest = Village.harvest(s)
        assertEquals(Village.BASE_HARVEST + farm.spec.yields + camp.spec.yields, harvest)
        for (id in listOf("a", "b", "c")) s = Actions.checkHabit(s, id, today)
        val got = s.store + s.pile - GameState().store
        // Each share rounds up, so three thirds can come to a little more than the whole.
        for (r in listOf(Res.Food, Res.Timber)) assertTrue("$r: ${got[r]} of ${harvest[r]}", got[r] in harvest[r]..harvest[r] + 2)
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
        // Two days of momentum add 4 percent, coming back 10 more: 114 percent of 25 is 28.5, rounded up.
        assertEquals(2 * Rules.MOMENTUM_PERCENT + Rules.COMEBACK_PERCENT, Rules.bonusPercent(h, today))
        assertEquals(Stock(food = 29, timber = 29), Rules.harvestShare(GameState(habits = listOf(h)), h, today))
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
        // Already active today, so showing up brings nothing in either.
        val s = GameState(habits = listOf(h), activeDays = setOf(today))
        assertTrue(Rules.pays(s, h, today).isEmpty)
        val after = Actions.checkHabit(s, "r", today)
        assertEquals("nothing paid once the count is met", s.store.food, after.store.food)
        assertTrue("the day is still on the record", today in after.habits.single().doneOn)
        assertTrue(!Rules.pays(s, h.copy(doneOn = days(1)), today).isEmpty)
    }

    @Test fun leavingFocusEarlyKeepsHalfAndTakesNothing() {
        val s = GameState(store = Stock(embers = 50))
        val after = Actions.finishFocus(s, FocusResult(minutesDone = 10, minutesPlanned = 25), today)
        // Half the 10 minutes, and the kept day the minutes made.
        assertEquals(55 + Rules.DAY_EMBERS, after.store.embers)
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

    @Test fun aDayWithNothingDueBringsInTheWholeHarvestOnShowingUp() {
        val met = Habit("r", "Run", Schedule.TimesPerWeek(2), doneOn = days(1, 3))
        val s = GameState(habits = listOf(met))
        assertEquals(Village.harvest(s), Actions.arrival(s, today))
        assertTrue(Actions.arrival(GameState(habits = listOf(Habit("a", "Read"))), today).isEmpty)
    }
}
