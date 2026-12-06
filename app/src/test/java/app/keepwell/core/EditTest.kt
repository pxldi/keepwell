package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class EditTest {
    private val day = LocalDate.of(2026, 12, 4)
    private val read = Habit("read", "Read", doneOn = setOf(day))
    private val base = GameState(store = Stock(timber = 50, embers = 30), habits = listOf(read))

    @Test fun addingAHabitTrimsItsName() {
        val s = Actions.saveHabit(base, Habit("run", "  Run ", Schedule.TimesPerWeek(3)))
        assertEquals(listOf("Read", "Run"), s.habits.map { it.name })
    }

    @Test fun editingAHabitKeepsItsHistory() {
        val s = Actions.saveHabit(base, Habit("read", "Read more", Schedule.TimesPerWeek(5), null))
        val h = s.habits.single()
        assertEquals("Read more", h.name)
        assertEquals(Schedule.TimesPerWeek(5), h.schedule)
        assertEquals(setOf(day), h.doneOn)
    }

    @Test fun deletingAHabitKeepsWhatItEarned() {
        val s = Actions.deleteHabit(base, "read")
        assertEquals(emptyList<Habit>(), s.habits)
        assertEquals(Stock(timber = 50, embers = 30), s.store)
    }
}
