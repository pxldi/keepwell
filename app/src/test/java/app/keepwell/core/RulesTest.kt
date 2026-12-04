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

    @Test fun leavingFocusEarlyKeepsHalfAndTakesNothing() {
        val s = GameState(balance = 50)
        val after = Actions.finishFocus(s, FocusResult(minutesDone = 10, minutesPlanned = 25), today)
        assertEquals(55, after.balance)
        assertEquals(Mood.Curled, after.mood)
    }

    @Test fun finishingFocusPaysTheBonus() {
        assertEquals(30, Rules.focusReward(FocusResult(25, 25)))
    }

    @Test fun buyingNeedsBalanceAndLevel() {
        val fern = ShopItem("fern", "Fern", price = 40)
        assertNull(Actions.buy(GameState(balance = 39), fern, .5f, .5f))
        assertNull(Actions.buy(GameState(balance = 999), fern.copy(unlockLevel = 3), .5f, .5f))
        val bought = Actions.buy(GameState(balance = 40), fern, .5f, .5f)!!
        assertEquals(0, bought.balance)
        assertEquals(1, bought.world.size)
    }

    @Test fun placedThingsGrowWithActiveDaysNotMoney() {
        var s = GameState(habits = listOf(Habit("a", "Read")), world = listOf(Placed("fern", .5f, .5f)))
        repeat(6) { s = Actions.checkHabit(s, "a", today.plusDays(it.toLong())) }
        assertEquals(Growth.Grown, s.world.single().growth)
    }

    @Test fun startingATaskPaysBeforeAnyWork() {
        val s = Actions.startTask(GameState(), today)
        assertTrue(s.balance > 0)
    }
}
