package app.keepwell.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutinesTest {
    private val day = LocalDate.of(2026, 12, 7)
    private val cue = "After I wake up"
    private fun village() = GameState(
        habits = listOf(
            Habit("water", "Drink water", routine = cue),
            Habit("stretch", "Stretch", routine = cue),
            Habit("read", "Read"),
        ),
    )

    @Test fun keepingTheWholeRoutinePaysOnce() {
        var s = Actions.checkHabit(village(), "water", day)
        val embers = s.store.embers
        s = Actions.checkHabit(s, "stretch", day)
        assertEquals("two habits, five embers each", embers + 2 * Routines.EMBERS_PER_HABIT, s.store.embers)
        assertTrue(Routines.complete(s, cue, day))
        // A habit outside the routine pays no routine bonus.
        val before = s.store.embers
        s = Actions.checkHabit(s, "read", day)
        assertEquals(before, s.store.embers)
    }

    @Test fun halfARoutinePaysNoBonus() {
        val s = Actions.checkHabit(village(), "water", day)
        assertEquals("only the kept day's embers", Rules.DAY_EMBERS, s.store.embers)
    }

    @Test fun aCueOnOneHabitIsNoRoutine() {
        val s = GameState(habits = listOf(Habit("a", "Walk", routine = "After lunch"), Habit("b", "Read")))
        assertTrue(Routines.cues(s).isEmpty())
        assertEquals("only the kept day's embers", Rules.DAY_EMBERS, Actions.checkHabit(s, "a", day).store.embers)
    }

    @Test fun theEditorTrimsTheCue() {
        val s = Actions.saveHabit(GameState(), Habit("a", "Walk", routine = "  After lunch "))
        assertEquals("After lunch", s.habits.single().routine)
        assertNull(Actions.saveHabit(GameState(), Habit("b", "Read", routine = "   ")).habits.single().routine)
    }

    @Test fun theCueSurvivesASave() {
        val s = village()
        assertEquals(cue, Save.decode(Save.encode(s)).habits.first().routine)
    }
}
