package app.keepwell.core

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VillagersTest {
    private val monday = LocalDate.of(2026, 12, 7)
    private val noon = monday.atTime(12, 0)
    private val start = Start.village()
    private val hall = start.buildings.first { it.kind == Kind.Hall }
    private val farm = Building(10, Kind.Farm, 1, hall.x - 4, hall.z)
    private val scriptorium = Building(11, Kind.Scriptorium, 1, hall.x + 5, hall.z)

    private fun village(vararg habits: Habit) = start.copy(buildings = start.buildings + farm + scriptorium, habits = habits.toList())

    private fun inside(b: Building, x: Float, z: Float) = x > b.x && x < b.x + b.kind.size && z > b.z && z < b.z + b.kind.size

    @Test fun everyHabitHasAVillagerAtItsHomeAndTheOldestKeepThemPastTheCap() {
        val habits = (1..6).map { Habit("h$it", "H$it", yields = Res.Food) }
        val s = village(*habits.toTypedArray())
        val all = Villagers.of(s, noon, 18)
        assertEquals(habits.map { it.id }, all.map { it.habit.id })
        assertTrue(all.all { it.home.id == Homes.of(s).getValue(it.habit.id) })
        assertEquals(listOf("h1", "h2", "h3", "h4"), Villagers.of(s, noon, 4).map { it.habit.id })
    }

    @Test fun eachGoalHasItsOwnModelAndTheRestArePlain() {
        assertEquals("villager_reader", Models.villager(Goal.Study))
        assertEquals("villager_sleeper", Models.villager(Goal.Sleep))
        assertEquals("villager_runner", Models.villager(Goal.Exercise))
        assertEquals("villager", Models.villager(Goal.Other))
        assertEquals("villager", Models.villager(null))
        assertEquals("villager_reader_f", Models.villager(Goal.Study, woman = true))
        assertEquals("villager_f", Models.villager(null, woman = true))
    }

    @Test fun aHabitsVillagerIsAManOrAWomanByItsIdAlone() {
        val habits = (1..40).map { Habit("habit-$it", "H$it", yields = Res.Food) }
        val picked = habits.map { Villagers.woman(it) }
        // The same id gives the same villager, whatever else the habit holds.
        assertEquals(picked, habits.map { Villagers.woman(it.copy(name = "Renamed", goal = Goal.Sleep)) })
        assertTrue("some men and some women", picked.any { it } && picked.any { !it })
        val s = village(*habits.take(6).toTypedArray())
        assertEquals(picked.take(6), Villagers.of(s, noon, 18).map { it.woman })
    }

    @Test fun anOpenHabitWaitsAtTheDoorAndAMissedOneSitsThere() {
        val open = Habit("o", "Read", yields = Res.Food, goal = Goal.Study)
        val timed = Habit("t", "Wake", yields = Res.Food, goal = Goal.Study, window = Window(LocalTime.of(7, 0)))
        val s = village(open, timed)
        val (o, t) = Villagers.of(s, noon, 18)
        assertEquals(HabitDay.Open, o.day)
        assertEquals(HabitDay.Missed, t.day)
        for (time in listOf(0f, 3.3f, 40f)) {
            val p = Villagers.pose(s, o, time)
            assertEquals(Villagers.Act.Stand, p.act)
            assertEquals(Villagers.door(o), p.x to p.z)
            assertEquals(Villagers.Act.Sit, Villagers.pose(s, t, time).act)
        }
        // In front of the scriptorium's door, which is on its +x face, and the two side by side.
        val (x, z) = Villagers.door(o)
        assertTrue(x > scriptorium.x + scriptorium.kind.size && x < scriptorium.x + scriptorium.kind.size + 1f)
        assertTrue(z > scriptorium.z && z < scriptorium.z + scriptorium.kind.size)
        assertNotEquals(Villagers.door(o), Villagers.door(t))
        // Other homes have theirs on the +z face.
        val (fx, fz) = Villagers.door(Villagers.of(village(Habit("f", "Cook", yields = Res.Food)), noon, 18).single())
        assertTrue(fz > farm.z + farm.kind.size && fz < farm.z + farm.kind.size + 1f)
        assertTrue(fx > farm.x && fx < farm.x + farm.kind.size)
    }

    @Test fun aKeptHabitsVillagerWorksRoundItsHomeOutsideIt() {
        val kept = Habit("k", "Read", yields = Res.Food, goal = Goal.Study, doneOn = setOf(monday))
        val s = village(kept)
        val v = Villagers.of(s, noon, 18).single()
        assertEquals(HabitDay.Kept, v.day)
        var walked = false
        var stood = false
        for (step in 0 until 400) {
            val p = Villagers.pose(s, v, step * 0.25f)
            assertFalse("at ${p.x},${p.z} inside its home", inside(scriptorium, p.x, p.z))
            assertTrue("at ${p.x},${p.z} strays from its home", kotlin.math.hypot(p.x - scriptorium.cx, p.z - scriptorium.cz) < 3.2f)
            assertNotEquals(Villagers.Act.Sit, p.act)
            // It passes in front of the villagers waiting at the door, never through them.
            for (slot in 0..2) {
                val (dx, dz) = Villagers.door(v.copy(slot = slot))
                assertTrue("at ${p.x},${p.z} walks into the door row", kotlin.math.hypot(p.x - dx, p.z - dz) > 0.3f)
            }
            if (p.act == Villagers.Act.Walk) walked = true else stood = true
        }
        assertTrue(walked && stood)
        assertEquals(Villagers.pose(s, v, 9.25f), Villagers.pose(s, v, 9.25f))
    }

    @Test fun keptWhileTheOwnerLooksItWalksOutOfTheDoor() {
        val kept = Habit("k", "Read", yields = Res.Food, goal = Goal.Study, doneOn = setOf(monday))
        val s = village(kept)
        val v = Villagers.of(s, noon, 18).single()
        val first = Villagers.pose(s, v, 30f, keptAt = 30f)
        assertEquals(Villagers.door(v), first.x to first.z)
        assertEquals(Villagers.Act.Walk, first.act)
        // Once out, it carries on as if it had always been at work.
        val out = 30f + Villagers.WALK_OUT
        val arrived = Villagers.pose(s, v, out, keptAt = 30f)
        val working = Villagers.pose(s, v, out)
        assertEquals(working.x, arrived.x, 1e-4f)
        assertEquals(working.z, arrived.z, 1e-4f)
        assertEquals(Villagers.pose(s, v, 50f), Villagers.pose(s, v, 50f, keptAt = 30f))
    }

    @Test fun aWalkOutStillToComeWaitsAtTheDoor() {
        // The tour sets the walk a second ahead, so the camera reaches the home first.
        val kept = Habit("k", "Read", yields = Res.Food, goal = Goal.Study, doneOn = setOf(monday))
        val s = village(kept)
        val v = Villagers.of(s, noon, 18).single()
        val waiting = Villagers.pose(s, v, 29f, keptAt = 30f)
        assertEquals(Villagers.door(v), waiting.x to waiting.z)
        assertEquals(Villagers.Act.Stand, waiting.act)
        assertEquals(Villagers.Act.Walk, Villagers.pose(s, v, 30.5f, keptAt = 30f).act)
    }

    @Test fun aRestingHabitStrollsAndNeverSits() {
        val weekly = Habit("w", "Swim", schedule = Schedule.TimesPerWeek(1), yields = Res.Food, doneOn = setOf(monday))
        val s = village(weekly)
        val v = Villagers.of(s, monday.plusDays(2).atTime(12, 0), 18).single()
        assertEquals(HabitDay.Rest, v.day)
        var walked = false
        for (step in 0 until 200) {
            val p = Villagers.pose(s, v, step * 0.25f)
            assertNotEquals(Villagers.Act.Sit, p.act)
            if (p.act == Villagers.Act.Walk) walked = true
        }
        assertTrue(walked)
    }

    @Test fun beforeTheDayTurnsTheyShowYesterdayAsItEnded() {
        val keptYesterday = Habit("a", "A", yields = Res.Food, doneOn = setOf(monday))
        val openYesterday = Habit("b", "B", yields = Res.Food)
        val s = village(keptYesterday, openYesterday)
        val night = Villagers.of(s, monday.plusDays(1).atTime(2, 30), 18)
        assertEquals(listOf(HabitDay.Kept, HabitDay.Missed), night.map { it.day })
        val morning = Villagers.of(s, monday.plusDays(1).atTime(Rhythms.starts(s)), 18)
        assertEquals(listOf(HabitDay.Open, HabitDay.Open), morning.map { it.day })
        // An owner whose day starts at midnight sees the new day at once, as the lamps do.
        val midnight = s.copy(rhythm = s.rhythm.copy(starts = LocalTime.MIDNIGHT))
        assertEquals(listOf(HabitDay.Open, HabitDay.Open), Villagers.of(midnight, monday.plusDays(1).atTime(2, 30), 18).map { it.day })
    }

    @Test fun inANewVillageEveryHabitLivesAtTheHearthWithItsOwnSpot() {
        val habits = (1..7).map { Habit("h$it", "H$it", yields = Res.Food) }
        val s = start.copy(habits = habits)
        val roster = Villagers.of(s, noon, 18)
        assertTrue(roster.all { it.home.id == hall.id })
        val doors = roster.map { Villagers.door(it) }
        assertEquals(doors.size, doors.toSet().size)
        for ((x, z) in doors) assertFalse("door spot $x,$z inside the Hearth", inside(hall, x, z))
    }

    @Test fun deletingAHabitMovesNoVillagerBeforeIt() {
        val habits = (1..4).map { Habit("h$it", "H$it", yields = Res.Food) }
        val before = Villagers.of(start.copy(habits = habits), noon, 18).associate { it.habit.id to Villagers.door(it) }
        val after = Villagers.of(start.copy(habits = habits.filterNot { it.id == "h4" }), noon, 18).associate { it.habit.id to Villagers.door(it) }
        assertEquals(before - "h4", after)
        val added = Villagers.of(start.copy(habits = habits + Habit("h5", "H5", yields = Res.Food)), noon, 18).associate { it.habit.id to Villagers.door(it) }
        assertEquals(before, added - "h5")
    }

    @Test fun theLanternComesWithDaysKeptAndStays() {
        val days = (1..Villagers.LANTERN_DAYS.toLong()).map { monday.minusDays(it * 3) }.toSet()
        val s = village(Habit("a", "A", yields = Res.Food, doneOn = days.drop(1).toSet()), Habit("b", "B", yields = Res.Food, doneOn = days))
        val (a, b) = Villagers.of(s, noon, 18)
        assertFalse(a.lantern)
        // Kept 14 days, every third one: the misses between them take nothing back.
        assertTrue(b.lantern)
    }
}
