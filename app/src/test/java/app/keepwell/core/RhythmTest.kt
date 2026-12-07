package app.keepwell.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RhythmTest {
    // A Monday.
    private val monday = LocalDate.of(2026, 12, 7)
    private val tuesday = monday.plusDays(1)
    private val nine = LocalTime.of(9, 0)
    private val start = Start.village()
    private val hall = start.buildings.first { it.kind == Kind.Hall }

    private fun village(vararg h: Habit) = start.copy(habits = h.toList())
    private fun at(h: Int, m: Int = 0) = LocalTime.of(h, m)

    @Test fun theOwnersDayStartsAtTheHourTheyChose() {
        val s = village(Habit("a", "A"))
        assertEquals(Homes.DAY_TURNS, Rhythms.starts(s))
        assertEquals(monday, Rhythms.day(s, tuesday, at(3, 59)))
        assertEquals(tuesday, Rhythms.day(s, tuesday, at(4)))
        val midnight = Rhythms.setStarts(s, at(0))
        assertEquals(tuesday, Rhythms.day(midnight, tuesday, at(0, 10)))
        assertEquals("kept to the last hour on offer", at(6), Rhythms.starts(Rhythms.setStarts(s, at(9, 30))))
        assertEquals(at(2), Rhythms.starts(Rhythms.setStarts(s, at(2, 45))))
    }

    @Test fun theSettingNeverMovesWhichDayAKeepCountsFor() {
        val s = Rhythms.setStarts(village(Habit("a", "A")), at(6))
        val kept = Actions.checkHabit(s, "a", tuesday, at(5))
        assertEquals(setOf(tuesday), kept.habits.single().doneOn)
    }

    @Test fun theLampsFollowTheOwnersStartHour() {
        val farm = Building(10, Kind.Farm, 1, 0, 0)
        val s = start.copy(buildings = start.buildings + farm, habits = listOf(Habit("k", "K", yields = Res.Food, doneOn = setOf(monday))))
        assertEquals(Lamp.Lit, Homes.lamps(s, tuesday, at(5), turns = at(6))[10])
        assertEquals(Lamp.Waiting, Homes.lamps(s, tuesday, at(6), turns = at(6))[10])
        assertEquals(Lamp.Waiting, Homes.lamps(s, tuesday, at(0, 30), turns = at(0))[10])
        assertEquals("the default is unchanged", Lamp.Lit, Homes.lamps(s, tuesday, at(3))[10])
    }

    @Test fun theMorningLineComesWhenTheDayStartsAndGoesAtEvening() {
        val s = village(Habit("a", "Cook"), Habit("b", "Read"))
        assertNull("the village still shows the day before", Rhythms.morning(s, tuesday, at(3)))
        assertNotNull(Rhythms.morning(s, tuesday, at(4)))
        assertNotNull(Rhythms.morning(s, tuesday, at(17, 59)))
        assertNull(Rhythms.morning(s, tuesday, Rhythms.CLOSE_OPENS))
        assertEquals("Cook and Read are due. Each one brings a deed.", Rhythms.morning(s, tuesday, nine)!!.line)
    }

    @Test fun theMorningLineShowsOnceADay() {
        val s = village(Habit("a", "Cook"))
        val greeted = Rhythms.greet(s, tuesday, nine)
        assertNull(Rhythms.morning(greeted, tuesday, at(11)))
        assertNotNull(Rhythms.morning(greeted, tuesday.plusDays(1), nine))
        assertNull("no habit, no line", Rhythms.morning(start, tuesday, nine))
        assertNull("not during the tour", Rhythms.morning(s.copy(tour = Tour.Keep), tuesday, nine))
    }

    @Test fun aKeepOrASpentDeedPutsTheLineAwayAndNothingElseDoes() {
        val s = village(Habit("a", "Cook"))
        assertTrue(Rhythms.acted(s, Actions.checkHabit(s, "a", tuesday, nine)))
        assertTrue(Rhythms.acted(s, Deeds.spend(s)))
        assertFalse(Rhythms.acted(s, s.copy(defendedOn = tuesday)))
        assertFalse(Rhythms.acted(s, Rhythms.setStarts(s, at(2))))
    }

    @Test fun theLineNamesUpToThreeHabits() {
        val h = ('a'..'e').map { Habit("$it", "H$it") }
        assertEquals("Ha is due.", Rhythms.due(h.take(1)))
        assertEquals("Ha, Hb and Hc are due.", Rhythms.due(h.take(3)))
        assertEquals("Ha, Hb and 3 more are due.", Rhythms.due(h))
    }

    @Test fun itLeavesOutKeptRestingAndClosedHabits() {
        val kept = Habit("k", "Kept", doneOn = setOf(tuesday))
        val resting = Habit("w", "Weekly", schedule = Schedule.TimesPerWeek(1), doneOn = setOf(monday))
        val closed = Habit("t", "Wake", window = Window(at(7)))
        val open = Habit("o", "Walk")
        assertEquals(listOf(open), Rhythms.morning(village(kept, resting, closed, open), tuesday, nine)!!.open)
        assertEquals("Every habit is kept today.", Rhythms.morning(village(kept, resting), tuesday, nine)!!.line)
        assertEquals("No habit is due today. The village rests.", Rhythms.morning(village(resting), tuesday, nine)!!.line)
        assertNull("a closed window is never the only news", Rhythms.morning(village(kept, closed), tuesday, nine))
    }

    @Test fun itPromisesAGoalBuildingsLevelAndTheKeepDeliversIt() {
        val read = Habit("r", "Read", goal = Goal.Study)
        val s = start.copy(
            habits = listOf(Habit("c", "Cook"), read),
            buildings = start.buildings + Building(20, Kind.Scriptorium, 1, 2, 2),
            goals = mapOf(Goal.Study to GoalDays(kept = Goals.DAYS[1] - 1, last = monday)),
        )
        assertEquals("Cook and Read are due. Read raises the scriptorium to level 2.", Rhythms.morning(s, tuesday, nine)!!.line)
        assertEquals(2, Goals.level(Actions.checkHabit(s, "r", tuesday, nine), Goal.Study))
    }

    @Test fun itPromisesARunWorthMarkingAndTheKeepDeliversIt() {
        val walk = Habit("w", "Walk", doneOn = (1L..6L).map { tuesday.minusDays(it) }.toSet())
        val s = village(Habit("c", "Cook"), walk)
        assertEquals("Cook and Walk are due. Walk makes 7 days in a row.", Rhythms.morning(s, tuesday, nine)!!.line)
        val kept = Actions.checkHabit(s, "w", tuesday, nine).habits.first { it.id == "w" }
        assertEquals(7, Streaks.milestone(kept, tuesday))
    }

    @Test fun itPromisesARoutinesEventAtTheTimeATimedHabitWillBeKept() {
        val cook = Habit("c", "Cook", routine = "After coffee", doneOn = setOf(tuesday))
        val read = Habit("r", "Read", routine = "After coffee")
        val s = village(cook, read)
        val line = Rhythms.morning(s, tuesday, nine)!!.line
        assertEquals("Read is due. Read brings the ${Festivals.kindAt(nine).label.lowercase()}.", line)
        assertNotNull(Festivals.today(Actions.checkHabit(s, "r", tuesday, nine), tuesday))
    }

    @Test fun theEveningCloseOpensAtSixAndLastsUntilTheDayTurns() {
        val s = village(Habit("a", "Cook", doneOn = setOf(monday)), Habit("b", "Read"))
        assertNull(Rhythms.evening(s, monday, at(17, 59)))
        val e = Rhythms.evening(s, monday, Rhythms.CLOSE_OPENS)!!
        assertEquals(monday, e.day)
        assertEquals(listOf("a"), e.kept.map { it.id })
        assertEquals(listOf("b"), e.left.map { it.id })
        assertEquals("Kept 1 of 2.", e.line)
        val late = Rhythms.evening(s, tuesday, at(2))!!
        assertEquals("after midnight it is still the evening of the day before", monday, late.day)
        assertTrue("a keep now counts for the new day, so nothing is left to keep", late.left.isEmpty())
        assertNull(Rhythms.evening(s, tuesday, at(4)))
        assertNull("a day starting at midnight ends its evening there", Rhythms.evening(Rhythms.setStarts(s, at(0)), tuesday, at(2)))
    }

    @Test fun theEveningCloseShowsOncePerEvening() {
        val s = village(Habit("a", "Cook"))
        val closed = Rhythms.close(s, monday, at(21))
        assertNull(Rhythms.evening(closed, monday, at(22)))
        assertNull(Rhythms.evening(closed, tuesday, at(1)))
        assertNotNull(Rhythms.evening(closed, tuesday, at(19)))
        assertNull(Rhythms.evening(s.copy(tour = Tour.Keep), monday, at(21)))
        // Opened before the day turned and closed just after it: the evening it showed is the one marked.
        val late = Rhythms.close(s, tuesday, at(4, 1))
        assertEquals(monday, late.rhythm.closed)
        assertNotNull(Rhythms.evening(late, tuesday, at(19)))
    }

    @Test fun theEveningLineNeverScolds() {
        assertEquals("A day of rest.", Rhythms.line(0, 0, 0))
        assertEquals("Every habit kept. A full day.", Rhythms.line(3, 3, 0))
        assertEquals("Nothing kept yet. Each habit still brings a deed.", Rhythms.line(0, 2, 2))
        assertEquals("A quiet day. Tomorrow starts fresh.", Rhythms.line(0, 2, 0))
        assertEquals("Kept 2 of 3.", Rhythms.line(2, 3, 1))
    }

    @Test fun theEveningSaysWhatTheDaysDeedsStarted() {
        val farm = Building(10, Kind.Farm, 1, 2, 2)
        val before = start.copy(habits = listOf(Habit("a", "Cook")), buildings = start.buildings + farm)
        val after = before.copy(
            buildings = before.buildings + Building(11, Kind.Lumber, 1, 6, 6),
            sites = listOf(
                Construction(farm.id, Kind.Farm, 2, farm.x, farm.z, 1000L, upgrade = true),
                Construction(12, Kind.House, 1, 9, 9, 1000L),
            ),
            taken = setOf(Campaign.of(1).first().id),
        )
        val begun = Rhythms.begin(before, after, monday, nine)
        assertEquals(monday, begun.rhythm.start.day)
        val built = Rhythms.evening(begun, monday, at(19))!!.built
        val expected = listOf(
            "the ${Kind.Farm.label.lowercase()} to level 2", aOrAn(Kind.Lumber.label.lowercase()), aOrAn(Kind.House.label.lowercase()),
            "took ${Campaign.of(1).first().name}",
        )
        assertEquals(expected.sorted(), built.sorted())
        assertEquals("a later change keeps the day's start", begun.rhythm.start, Rhythms.begin(after, begun, monday, at(15)).rhythm.start)
        assertTrue("a snapshot from another day says nothing", Rhythms.built(begun, tuesday).isEmpty())
    }

    @Test fun theEveningPointsToTheDefenceAndThePiles() {
        val bare = village(Habit("a", "Cook")).copy(pile = Stock(food = 5))
        assertEquals("no tower, no defence to point to", listOf(Open.Piles), Rhythms.evening(bare, monday, at(19))!!.open)
        val s = bare.copy(buildings = bare.buildings + Building(50, Kind.Tower, 1, 10, 10))
        assertEquals(listOf(Open.Defence, Open.Piles), Rhythms.evening(s, monday, at(19))!!.open)
        assertEquals(listOf(Open.Piles), Rhythms.evening(s.copy(defendedOn = monday), monday, at(19))!!.open)
        assertEquals("after midnight the defence belongs to the new day", listOf(Open.Piles), Rhythms.evening(s, tuesday, at(1))!!.open)
    }

    @Test fun theRhythmIsSavedAndAnOlderSaveStartsAtFour() {
        val s = Rhythms.close(Rhythms.greet(Rhythms.setStarts(village(Habit("a", "A")), at(2)), monday, nine), monday, at(21))
        assertEquals(s.rhythm, Save.decode(Save.encode(s)).rhythm)
        // A save from before the rhythm: the same file without its key.
        val file = Json.parseToJsonElement(Save.encode(village(Habit("a", "A")))).jsonObject
        val state = JsonObject(file.getValue("state").jsonObject - "rhythm")
        val old = JsonObject(file + ("state" to state)).toString()
        assertFalse(old.contains("rhythm"))
        assertEquals(Rhythm(), Save.decode(old).rhythm)
        assertEquals(Homes.DAY_TURNS, Rhythms.starts(Save.decode(old)))
    }
}
