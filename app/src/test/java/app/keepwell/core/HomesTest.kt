package app.keepwell.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class HomesTest {
    private val monday = LocalDate.of(2026, 12, 7)
    private val start = Start.village()
    private val hall = start.buildings.first { it.kind == Kind.Hall }.id

    private fun with(vararg b: Building) = start.copy(buildings = start.buildings + b)

    @Test fun aHabitWithNoBuildingForItLivesAtTheHearth() {
        val s = start.copy(habits = listOf(Habit("a", "A", yields = Res.Food)))
        assertEquals(mapOf("a" to hall), Homes.of(s))
    }

    @Test fun habitsSpreadOverTheYardsOfTheirResource() {
        val s = with(Building(10, Kind.Farm, 1, 0, 0), Building(11, Kind.Farm, 1, 3, 0), Building(12, Kind.Lumber, 1, 6, 0))
            .copy(habits = listOf(Habit("a", "A", yields = Res.Food), Habit("b", "B", yields = Res.Food), Habit("c", "C", yields = Res.Food), Habit("d", "D", yields = Res.Timber)))
        assertEquals(mapOf("a" to 10, "b" to 11, "c" to 10, "d" to 12), Homes.of(s))
    }

    @Test fun aGoalHabitLivesAtItsGoalBuildingOnceItStands() {
        val habit = Habit("r", "Read", yields = Res.Food, goal = Goal.Study)
        val farm = Building(10, Kind.Farm, 1, 0, 0)
        assertEquals(mapOf("r" to 10), Homes.of(with(farm).copy(habits = listOf(habit))))
        val scriptorium = Building(20, Kind.Scriptorium, 1, 6, 6)
        assertEquals(mapOf("r" to 20), Homes.of(with(farm, scriptorium).copy(habits = listOf(habit))))
    }

    @Test fun aDayIsKeptOpenOrRest() {
        val daily = Habit("a", "A", doneOn = setOf(monday))
        assertEquals(HabitDay.Kept, Homes.day(daily, monday))
        assertEquals(HabitDay.Open, Homes.day(daily, monday.plusDays(1)))
        val weekly = Habit("w", "W", schedule = Schedule.TimesPerWeek(1), doneOn = setOf(monday))
        assertEquals(HabitDay.Rest, Homes.day(weekly, monday.plusDays(1)))
    }
}
