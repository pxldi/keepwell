package app.keepwell.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChronicleTest {
    // A Monday.
    private val monday = LocalDate.of(2026, 12, 7)
    private val lastWeek = (1..7).map { monday.minusDays(it.toLong()) }

    private fun village(): GameState {
        val read = Habit("read", "Read 1 page", goal = Goal.Study, doneOn = lastWeek.take(5).toSet())
        val gym = Habit("gym", "Gym", schedule = Schedule.TimesPerWeek(3), doneOn = setOf(lastWeek[1], lastWeek[3], lastWeek[5]))
        val walk = Habit("walk", "Walk")
        return Start.village().copy(habits = listOf(read, gym, walk))
    }

    @Test fun theFirstOpenOnlyStartsTheLedger() {
        val s = village()
        assertTrue(Chronicle.unstarted(s))
        assertNull(Chronicle.due(s, monday))
        val started = Chronicle.close(s, monday.minusDays(3))
        assertEquals(monday.minusDays(7), started.ledger.monday)
        assertNotNull(Chronicle.due(started, monday))
    }

    @Test fun itShowsOncePerWeek() {
        val s = Chronicle.close(village(), monday.minusDays(7))
        assertNotNull(Chronicle.due(s, monday.plusDays(2)))
        val closed = Chronicle.close(s, monday.plusDays(2))
        assertNull(Chronicle.due(closed, monday.plusDays(4)))
        val kept = closed.copy(habits = closed.habits.map { it.copy(doneOn = it.doneOn + monday.plusDays(1)) })
        assertNotNull(Chronicle.due(kept, monday.plusDays(7)))
    }

    @Test fun itCountsWhatEachHabitAskedFor() {
        val w = Chronicle.week(Chronicle.close(village(), monday.minusDays(7)), monday)
        val byId = w.habits.associateBy { it.habit.id }
        assertEquals(5 to 7, byId.getValue("read").let { it.kept to it.asked })
        assertEquals(3 to 3, byId.getValue("gym").let { it.kept to it.asked })
        assertTrue("every day it was due" in byId.getValue("gym").line)
        assertTrue("on 5 of 7 days" in byId.getValue("read").line)
        assertTrue("Open again" in byId.getValue("walk").line)
        // Read was kept on the five days before Monday in a row.
        assertEquals("read" to 5, w.longest!!.let { it.first.id to it.second })
    }

    @Test fun itListsWhatWasBuiltAndTakenSinceTheLedger() {
        val before = Chronicle.close(village(), monday.minusDays(7))
        val hall = before.buildings.first { it.kind == Kind.Hall }
        val after = before.copy(
            buildings = before.buildings.map { if (it.id == hall.id) it.copy(level = 2) else it } + Building(99, Kind.Farm, 1, 4, 4),
            taken = before.taken + Campaign.TARGETS.first().id,
            banners = before.banners + 2,
        )
        val w = Chronicle.week(after, monday)
        assertEquals(2, w.built.size)
        assertTrue(w.built.any { "level 2" in it })
        assertEquals(listOf(Campaign.TARGETS.first().name), w.taken)
        assertEquals(2, w.banners)
    }

    @Test fun itNamesTheKeepsakesBoughtInTheWeek() {
        val old = Keepsake(KeepsakeKind.Fountain, x = 4, z = 4)
        val before = Chronicle.close(village().copy(keepsakes = listOf(old)), monday.minusDays(7))
        // Putting the old fountain away does not make it new.
        val after = before.copy(keepsakes = listOf(old.copy(x = null, z = null), Keepsake(KeepsakeKind.Statue, "read", "Read 1 page"), Keepsake(KeepsakeKind.Arch)))
        assertEquals(listOf("the statue of Read 1 page", "a lantern arch"), Chronicle.week(after, monday).keepsakes)
        assertTrue(Chronicle.week(before, monday).keepsakes.isEmpty())
    }

    @Test fun theTourWaitsForTheChronicle() {
        val s = Chronicle.close(village(), monday.minusDays(7)).copy(tour = Onboarding.start().tour)
        assertNull(Chronicle.due(s, monday))
    }

    @Test fun aBuildingNameTakesTheRightArticle() {
        assertEquals("an ember shrine", aOrAn("ember shrine"))
        assertEquals("a farm", aOrAn("farm"))
    }

    @Test fun aWeekWithNothingKeptIsPassedOver() {
        val monday = LocalDate.of(2026, 12, 14)
        val s = GameState(habits = listOf(Habit("a", "Read"), Habit("b", "Walk")), tour = Tour.Done, ledger = Ledger(monday.minusDays(14)))
        assertNull(Chronicle.due(s, monday))
        val one = s.copy(habits = listOf(s.habits[0], s.habits[1].copy(doneOn = setOf(monday.minusDays(2)))))
        val w = Chronicle.due(one, monday)!!
        assertEquals("the kept ones come first", listOf("Walk", "Read"), w.habits.map { it.habit.name })
        assertEquals("Open again this week.", w.habits.last().line)
    }
}
