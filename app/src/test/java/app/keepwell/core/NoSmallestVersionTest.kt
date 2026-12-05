package app.keepwell.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The smallest version is gone: a day counts only when the habit is done, and old saves lose nothing. */
class NoSmallestVersionTest {
    private val today = LocalDate.of(2026, 12, 4)

    /** A save from before, with a smallest version and days ticked while it existed. */
    private val old = """{"version":4,"state":{"habits":[{"id":"read","name":"Read","smallestVersion":"1 page",
        |"doneOn":["2026-12-01","2026-12-02","2026-12-03"],"yields":"Lore"}],"activeDays":["2026-12-01","2026-12-02","2026-12-03"]}}""".trimMargin()

    @Test fun anOldSaveStillLoads() {
        val s = Save.decode(old)
        assertEquals("Read", s.habits.single().name)
    }

    @Test fun daysKeptWithTheSmallestVersionStayKept() {
        val s = Save.decode(old)
        val plain = s.copy(habits = s.habits.map { it.copy(smallestVersion = null) })
        assertEquals(3, Rules.momentum(s.habits.single(), today))
        assertEquals(Rules.momentum(plain.habits.single(), today), Rules.momentum(s.habits.single(), today))
        assertEquals(3, s.activeDays.size)
    }

    @Test fun theOldValueChangesNothing() {
        val s = Save.decode(old)
        val plain = s.copy(habits = s.habits.map { it.copy(smallestVersion = null) })
        assertEquals(plain.habits.map { it.copy(smallestVersion = "x") }.let { plain.copy(habits = it) }.let { Actions.checkHabit(it, "read", today).store },
            Actions.checkHabit(plain, "read", today).store)
        assertEquals(Actions.checkHabit(plain, "read", today).store, Actions.checkHabit(s, "read", today).store)
    }

    @Test fun savingAHabitDropsTheOldValue() {
        val s = Save.decode(old)
        assertNull(Actions.saveHabit(s, s.habits.single()).habits.single().smallestVersion)
        assertNull(Actions.saveHabit(s, Habit("walk", "Walk", smallestVersion = "to the door")).habits.last().smallestVersion)
        assertTrue("history stays", Actions.saveHabit(s, s.habits.single()).habits.single().doneOn.size == 3)
    }

    @Test fun aTimedHabitCountsOnlyInsideItsWindow() {
        val wake = Habit("wake", "Get up", window = Window(java.time.LocalTime.of(7, 0)), smallestVersion = "feet on the floor")
        val s = GameState(habits = listOf(wake))
        assertEquals(s, Actions.checkHabit(s, "wake", today, java.time.LocalTime.of(8, 0)))
    }
}
