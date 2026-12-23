package app.keepwell.widget

import app.keepwell.core.Actions
import app.keepwell.core.Gifts
import app.keepwell.core.Habit
import app.keepwell.core.HabitDay
import app.keepwell.core.HabitKind
import app.keepwell.core.Onboarding
import app.keepwell.core.Tour
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class TodayWidgetTest {
    private val day = LocalDate.of(2026, 12, 7)
    private val noon = LocalTime.of(12, 0)

    private fun village(vararg habits: Habit) =
        habits.fold(Onboarding.start().copy(tour = Tour.Done)) { s, h -> Actions.saveHabit(s, h, day) }

    private fun face(s: app.keepwell.core.GameState) = TodayWidget.face(s, day, noon)

    @Test fun theHabitsKeepTheirOrder() {
        val s = Actions.checkHabit(village(Habit("a", "Read"), Habit("b", "Walk")), "a", day, noon)
        val f = face(s)
        assertEquals("Today · 1 of 2", f.title)
        assertEquals(listOf("a" to HabitDay.Kept, "b" to HabitDay.Open), f.habits.map { (h, d) -> h.id to d })
        assertTrue(f.gift)
        assertFalse(face(s.copy(gifts = Gifts(1, 1))).gift)
        assertEquals("Every habit kept", face(Actions.checkHabit(s, "b", day, noon)).title)
    }

    @Test fun aQuitHabitIsNotShown() {
        val f = face(village(Habit("a", "Read"), Habit("q", "Smoking", kind = HabitKind.Quit)))
        assertEquals(listOf("a"), f.habits.map { it.first.id })
    }

    @Test fun aLongListKeepsWhatFits() {
        val s = Actions.checkHabit(village(*Array(7) { Habit("h$it", "Habit $it") }), "h0", day, noon)
        val f = face(s)
        assertTrue("the open ones come first", f.habits.all { it.second == HabitDay.Open })
        assertEquals(TodayWidget.MOST, f.habits.size)
        assertEquals("the title counts them all", "Today · 1 of 7", f.title)
    }

    @Test fun anEmptyVillageHasATitle() = assertEquals("Today", face(village()).title)
}
