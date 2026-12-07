package app.keepwell.core

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class HomesTest {
    private val monday = LocalDate.of(2026, 12, 7)
    private val noon = LocalTime.of(12, 0)
    private val night = LocalTime.of(21, 0)
    private val start = Start.village()
    private val hall = start.buildings.first { it.kind == Kind.Hall }.id

    private fun with(vararg b: Building) = start.copy(buildings = start.buildings + b)

    @Test fun aHabitWithNoBuildingForItLivesAtTheHearth() {
        val s = start.copy(habits = listOf(Habit("a", "A", yields = Res.Food)))
        assertEquals(mapOf("a" to hall), Homes.of(s))
    }

    @Test fun habitsLiveAtTheYardsOfTheirResource() {
        val s = with(Building(10, Kind.Farm, 1, 0, 0), Building(11, Kind.Farm, 1, 3, 0), Building(12, Kind.Lumber, 1, 6, 0))
            .copy(habits = ('a'..'h').map { Habit("$it", "$it", yields = Res.Food) } + Habit("t", "T", yields = Res.Timber))
        val homes = Homes.of(s)
        assertEquals(12, homes["t"])
        assertEquals(setOf(10, 11), homes.filterKeys { it != "t" }.values.toSet())
    }

    @Test fun reorderingAddingOrDeletingHabitsMovesNoOtherHome() {
        val farms = with(Building(10, Kind.Farm, 1, 0, 0), Building(11, Kind.Farm, 1, 3, 0), Building(12, Kind.Farm, 1, 6, 0))
        val habits = ('a'..'f').map { Habit("$it", "$it", yields = Res.Food) }
        val before = Homes.of(farms.copy(habits = habits))
        assertEquals(before, Homes.of(farms.copy(habits = habits.reversed())))
        assertEquals(before - "c", Homes.of(farms.copy(habits = habits.filterNot { it.id == "c" })))
        assertEquals(before, Homes.of(farms.copy(habits = habits + Habit("z", "Z", yields = Res.Food))) - "z")
    }

    @Test fun aGoalHabitLivesAtItsGoalBuildingOnceItStands() {
        val habit = Habit("r", "Read", yields = Res.Food, goal = Goal.Study)
        val farm = Building(10, Kind.Farm, 1, 0, 0)
        assertEquals(mapOf("r" to 10), Homes.of(with(farm).copy(habits = listOf(habit))))
        val scriptorium = Building(20, Kind.Scriptorium, 1, 6, 6)
        assertEquals(mapOf("r" to 20), Homes.of(with(farm, scriptorium).copy(habits = listOf(habit))))
    }

    @Test fun aDayIsKeptOpenMissedOrRest() {
        val daily = Habit("a", "A", doneOn = setOf(monday))
        assertEquals(HabitDay.Kept, Homes.day(daily, monday, noon))
        assertEquals(HabitDay.Open, Homes.day(daily, monday.plusDays(1), night))
        val timed = Habit("t", "T", window = Window(LocalTime.of(7, 0)))
        assertEquals(HabitDay.Open, Homes.day(timed, monday, LocalTime.of(7, 10)))
        assertEquals(HabitDay.Missed, Homes.day(timed, monday, noon))
        val weekly = Habit("w", "W", schedule = Schedule.TimesPerWeek(1), doneOn = setOf(monday))
        assertEquals(HabitDay.Rest, Homes.day(weekly, monday.plusDays(1), noon))
    }

    @Test fun aLampIsLitByAnyKeptHabitAndDarkByEveningOrWhenAllAreMissed() {
        val farm = Building(10, Kind.Farm, 1, 0, 0)
        val kept = Habit("k", "K", doneOn = setOf(monday))
        val open = Habit("o", "O")
        val missed = Habit("m", "M", window = Window(LocalTime.of(7, 0)))
        fun lamp(vararg h: Habit, at: LocalTime = noon, day: LocalDate = monday) = Homes.lamps(with(farm).copy(habits = h.map { it.copy(goal = null, yields = Res.Food) }), day, at)[10]
        assertEquals(Lamp.Lit, lamp(kept, open, at = night))
        assertEquals(Lamp.Waiting, lamp(open, missed))
        assertEquals(Lamp.Dark, lamp(open, at = night))
        assertEquals(Lamp.Dark, lamp(missed))
        val resting = Habit("w", "W", schedule = Schedule.TimesPerWeek(1), doneOn = setOf(monday))
        assertEquals(null, lamp(resting, day = monday.plusDays(1)))
    }

    @Test fun beforeTheDayTurnsTheLampsShowTheDayBeforeAsItEnded() {
        val farm = Building(10, Kind.Farm, 1, 0, 0)
        val tuesday = monday.plusDays(1)
        fun lamp(h: Habit, at: LocalTime) = Homes.lamps(with(farm).copy(habits = listOf(h.copy(yields = Res.Food))), tuesday, at)[10]
        assertEquals(Lamp.Lit, lamp(Habit("k", "K", doneOn = setOf(monday)), LocalTime.of(0, 30)))
        assertEquals(Lamp.Lit, lamp(Habit("k", "K", doneOn = setOf(monday)), LocalTime.of(3, 59)))
        assertEquals(Lamp.Dark, lamp(Habit("o", "O"), LocalTime.of(0, 30)))
        assertEquals(Lamp.Waiting, lamp(Habit("k", "K", doneOn = setOf(monday)), Homes.DAY_TURNS))
    }
}
