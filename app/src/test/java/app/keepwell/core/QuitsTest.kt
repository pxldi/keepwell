package app.keepwell.core

import app.keepwell.remind.Reminders
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class QuitsTest {
    private val day = LocalDate.of(2026, 12, 7)
    private val noon = LocalTime.of(12, 0)
    private val evening = LocalTime.of(21, 0)
    private val walk = Habit("walk", "Walk round the block", since = day)
    private val smoking = Habit("smoke", "Smoking", kind = HabitKind.Quit, replacement = "walk", since = day)

    /** A village with the walk and the quit habit saved through the editor's path, so the cairn stands. */
    private fun village(): GameState = Actions.saveHabit(Actions.saveHabit(Start.village(), walk, day), smoking, day)

    private fun quit(s: GameState) = s.habits.first { it.id == "smoke" }

    @Test fun aTapOrAReminderNeverKeepsAQuitHabit() {
        val s = village()
        assertSame(s, Actions.checkHabit(s, "smoke", day, evening))
        assertSame(s, Actions.checkHabit(s, "smoke", day, null))
    }

    @Test fun theDayIsConfirmedOnlyInTheEvening() {
        val s = village()
        assertSame(s, Quits.confirm(s, "smoke", day, LocalTime.of(17, 59)))
        assertTrue(day in quit(Quits.confirm(s, "smoke", day, Rhythms.CLOSE_OPENS)).doneOn)
        assertTrue(day in quit(Quits.confirm(s, "smoke", day, LocalTime.of(23, 59))).doneOn)
    }

    @Test fun aConfirmAfterMidnightKeepsTheEveningItBelongsTo() {
        val s = village()
        val next = day.plusDays(1)
        // The owner's day starts at 04:00 by default, so 03:59 is still the evening before.
        val late = Quits.confirm(s, "smoke", next, LocalTime.of(3, 59))
        assertEquals(setOf(day), quit(late).doneOn)
        // At 04:00 the new day has begun and its evening has not come.
        assertSame(s, Quits.confirm(s, "smoke", next, LocalTime.of(4, 0)))
    }

    @Test fun aDayThatStartsAtMidnightClosesAtMidnight() {
        val s = Rhythms.setStarts(village(), LocalTime.MIDNIGHT)
        assertSame(s, Quits.confirm(s, "smoke", day.plusDays(1), LocalTime.of(0, 30)))
        assertEquals(setOf(day), quit(Quits.confirm(s, "smoke", day, LocalTime.of(23, 0))).doneOn)
    }

    @Test fun aKeptQuitDayPaysLikeAKeptNormalHabit() {
        val s = village().copy(deeds = 0)
        val asNormal = s.copy(habits = s.habits.map { if (it.id == "smoke") it.copy(kind = HabitKind.Do, replacement = null) else it })
        val kept = Quits.confirm(s, "smoke", day, evening)
        val normal = Actions.checkHabit(asNormal, "smoke", day, evening)
        assertEquals(normal.store, kept.store)
        assertEquals(normal.pile, kept.pile)
        assertEquals(1, kept.deeds)
        assertEquals(normal.deeds, kept.deeds)
    }

    @Test fun aSlipMarksTheDayAndTakesNothingAway() {
        val s = Quits.confirm(village(), "smoke", day.minusDays(1), evening)
        val slipped = Quits.slip(s, "smoke", day, noon)
        assertEquals(setOf(day), quit(slipped).slipped)
        assertEquals(1, Quits.days(quit(slipped)))
        assertEquals(s.store, slipped.store)
        assertEquals(s.pile, slipped.pile)
        assertEquals(s.deeds, slipped.deeds)
        assertEquals(s.buildings, slipped.buildings)
        assertEquals(s.steady, slipped.steady)
        assertEquals(s.cairns, slipped.cairns)
        // A slipped day cannot be confirmed after all.
        assertSame(slipped, Quits.confirm(slipped, "smoke", day, evening))
    }

    @Test fun aConfirmedDayStaysKept() {
        val kept = Quits.confirm(village(), "smoke", day, evening)
        assertSame(kept, Quits.slip(kept, "smoke", day, LocalTime.of(22, 0)))
    }

    @Test fun theTotalCountsKeptDaysAndNeverResets() {
        var s = village()
        for (i in 0 until 5) s = Quits.confirm(s, "smoke", day.plusDays(i.toLong()), evening)
        s = Quits.slip(s, "smoke", day.plusDays(5), noon)
        s = Quits.confirm(s, "smoke", day.plusDays(6), evening)
        assertEquals(6, Quits.days(quit(s)))
        assertNull(Streaks.milestone(quit(s), day.plusDays(2)))
    }

    @Test fun milestonesAreOneThreeSevenFourteenThirtyAndNinety() {
        fun at(n: Int) = smoking.copy(doneOn = (0 until n).map { day.minusDays(it.toLong()) }.toSet())
        assertEquals(listOf(0, 1, 1, 2, 2, 2, 2, 3), (0..7).map { Quits.stage(at(it)) })
        assertEquals(4, Quits.stage(at(14)))
        assertEquals(5, Quits.stage(at(30)))
        assertEquals(6, Quits.stage(at(90)))
        assertEquals(6, Quits.stage(at(200)))
        assertEquals(14, Quits.next(at(7)))
        assertNull(Quits.next(at(90)))
    }

    @Test fun anUrgeHeldToTheEndPaysAtMostThreeTimesADay() {
        var s = village()
        var t = 1_000_000L
        val paid = mutableListOf<Int>()
        repeat(4) {
            s = Quits.startUrge(s, "smoke", t, day, noon)
            assertNull(Quits.settleUrge(s, t + Quits.URGE_MS - 1, stopped = false))
            val before = s.store.embers + s.pile.embers
            s = Quits.settleUrge(s, t + Quits.URGE_MS, stopped = false)!!
            paid += s.store.embers + s.pile.embers - before
            t += Quits.URGE_MS * 2
        }
        assertEquals(listOf(3, 3, 3, 0), paid)
        assertEquals(4, Quits.held(quit(s), day))
        assertNull(s.urge)
    }

    @Test fun stoppingAnUrgeEarlyCostsNothing() {
        val s = village()
        val running = Quits.startUrge(s, "smoke", 0L, day, noon)
        val stopped = Quits.settleUrge(running, 60_000L, stopped = true)!!
        assertNull(stopped.urge)
        assertEquals(s.store, stopped.store)
        assertEquals(s.habits, stopped.habits)
    }

    @Test fun anUrgeCountsForTheOwnersDayAndANewDayStartsTheCountAgain() {
        var s = village()
        // 02:00 is still the evening before.
        s = Quits.startUrge(s, "smoke", 0L, day.plusDays(1), LocalTime.of(2, 0))
        assertEquals(day, s.urge!!.day)
        s = Quits.settleUrge(s, Quits.URGE_MS, stopped = false)!!
        assertEquals(1, Quits.held(quit(s), day))
        assertEquals(0, Quits.held(quit(s), day.plusDays(1)))
    }

    @Test fun aSecondUrgeWaitsForTheFirst() {
        val s = Quits.startUrge(village(), "smoke", 0L, day, noon)
        assertSame(s, Quits.startUrge(s, "smoke", 5_000L, day, noon))
        // A normal habit has no urge to sit out.
        assertNull(Quits.startUrge(village(), "walk", 0L, day, noon).urge)
    }

    @Test fun aQuitHabitIsOpenUntilConfirmedAndNeverMissedByTheClock() {
        val s = village()
        assertEquals(HabitDay.Open, Homes.day(quit(s), day, LocalTime.of(23, 59)))
        assertEquals(HabitDay.Kept, Homes.day(quit(Quits.confirm(s, "smoke", day, evening)), day, evening))
        assertEquals(HabitDay.Missed, Homes.day(quit(Quits.slip(s, "smoke", day, noon)), day, noon))
    }

    @Test fun itsLampWaitsUntilTheEveningConfirmAndStaysUntilTheDayTurns() {
        val s = village()
        assertEquals(Lamp.Waiting, Homes.quitLamps(s, day, LocalTime.of(22, 30))["smoke"])
        assertEquals(Lamp.Waiting, Homes.quitLamps(s, day.plusDays(1), LocalTime.of(2, 0))["smoke"])
        assertEquals(Lamp.Lit, Homes.quitLamps(Quits.confirm(s, "smoke", day, evening), day.plusDays(1), LocalTime.of(2, 0))["smoke"])
        assertEquals(Lamp.Dark, Homes.quitLamps(Quits.slip(s, "smoke", day, noon), day, noon)["smoke"])
        // It has no building: the lamps of the yards and the Hearth never count it.
        assertFalse("smoke" in Homes.of(s))
        assertEquals(setOf(Homes.of(s).getValue("walk")), Homes.lamps(s, day, noon).keys)
    }

    @Test fun itsVillagerKeepsToTheCairnAndStandsWatchOnAKeptDay() {
        val s = village()
        val cairn = Cairns.of(s, "smoke")!!
        val open = Villagers.of(s, LocalDateTime.of(day, noon), 10).first { it.habit.id == "smoke" }
        assertEquals(HabitDay.Open, open.day)
        assertEquals(cairn.x, open.home.x)
        // Before the owner's day starts the quit day is still open, not missed.
        val early = Villagers.of(s, LocalDateTime.of(day.plusDays(1), LocalTime.of(2, 0)), 10).first { it.habit.id == "smoke" }
        assertEquals(HabitDay.Open, early.day)
        val kept = Quits.confirm(s, "smoke", day, evening)
        val v = Villagers.of(kept, LocalDateTime.of(day, evening), 10).first { it.habit.id == "smoke" }
        val p = Villagers.pose(kept, v, 3f)
        assertEquals(Villagers.Act.Stand, p.act)
        assertTrue(p.x > cairn.x + Cairns.SIZE)
    }

    @Test fun theMorningLineNeverNamesAQuitHabit() {
        val s = village()
        val m = Rhythms.morning(s, day, LocalTime.of(8, 0))!!
        assertFalse(m.line.contains("Smoking"))
        assertEquals(listOf("walk"), m.open.map { it.id })
    }

    @Test fun theEveningListsTheQuitHabitUntilTheDayTurns() {
        val s = village()
        val e = Rhythms.evening(s, day, evening)!!
        assertEquals(listOf("smoke"), e.quits.map { it.id })
        assertFalse(e.left.any { it.quit })
        val late = Rhythms.evening(s, day.plusDays(1), LocalTime.of(1, 0))!!
        assertEquals(day, late.day)
        assertEquals(listOf("smoke"), late.quits.map { it.id })
        val confirmed = Quits.confirm(s, "smoke", day, evening)
        assertEquals(emptyList<Habit>(), Rhythms.evening(confirmed, day, evening)!!.quits)
    }

    @Test fun aKeptQuitDayCountsTowardsAFullDayAndASlipDoesNot() {
        val s = village()
        val walked = Actions.checkHabit(s, "walk", day, noon)
        assertEquals(0, walked.steady.days)
        assertEquals(1, Quits.confirm(walked, "smoke", day, evening).steady.days)
        assertEquals(0, Quits.slip(walked, "smoke", day, noon).steady.days)
    }

    @Test fun aQuitHabitHasNoHarderVersionAndNoStatueRun() {
        val long = smoking.copy(doneOn = (0 until 40).map { day.minusDays(it.toLong()) }.toSet())
        assertNull(Growth.suggest(long, day))
        assertTrue(Keepsakes.earned(Start.village().copy(habits = listOf(long)), day).none { it.kind == KeepsakeKind.Statue })
    }

    @Test fun theEditorCannotGiveAQuitHabitATimeAGoalOrAWeeklyCount() {
        val shaped = quit(
            Actions.saveHabit(
                village(),
                smoking.copy(schedule = Schedule.TimesPerWeek(3), window = Window(LocalTime.of(7, 0)), goal = Goal.Sleep, routine = "Morning"),
                day,
            ),
        )
        assertEquals(Schedule.Daily, shaped.schedule)
        assertNull(shaped.window)
        assertNull(shaped.goal)
        assertNull(shaped.routine)
    }

    @Test fun savingKeepsHistorySlipsUrgesAndKind() {
        var s = Quits.confirm(village(), "smoke", day.minusDays(1), evening)
        s = Quits.slip(s, "smoke", day, noon)
        s = Quits.settleUrge(Quits.startUrge(s, "smoke", 0L, day, noon), Quits.URGE_MS, false)!!
        val edited = quit(Actions.saveHabit(s, Habit("smoke", "Cigarettes", replacement = "walk"), day))
        assertEquals("Cigarettes", edited.name)
        assertTrue(edited.quit)
        assertEquals(setOf(day.minusDays(1)), edited.doneOn)
        assertEquals(setOf(day), edited.slipped)
        assertEquals(1, Quits.held(edited, day))
    }

    @Test fun theReplacementIsANormalHabitAndNeverItself() {
        val s = village()
        assertEquals("walk", Quits.replacement(s, quit(s))?.id)
        assertNull(quit(Actions.saveHabit(s, smoking.copy(replacement = "smoke"), day)).replacement)
        val other = Habit("porn", "Porn", kind = HabitKind.Quit, replacement = "walk")
        assertNull(quit(Actions.saveHabit(Actions.saveHabit(s, other, day), smoking.copy(replacement = "porn"), day)).replacement)
    }

    @Test fun aReplacementMadeOnTheSpotIsANormalHabitWithDefaults() {
        val s = Actions.saveQuit(Start.village(), smoking.copy(replacement = null), Habit("tea", "Make tea"), day)
        val tea = s.habits.first { it.id == "tea" }
        assertFalse(tea.quit)
        assertEquals(Schedule.Daily, tea.schedule)
        assertEquals("tea", quit(s).replacement)
    }

    @Test fun deletingTheReplacementLeavesTheQuitHabitWorkingAndAskingForANewOne() {
        val s = Actions.deleteHabit(village(), "walk")
        assertNull(quit(s).replacement)
        assertTrue(Quits.needsReplacement(s, quit(s)))
        assertTrue(day in quit(Quits.confirm(s, "smoke", day, evening)).doneOn)
    }

    @Test fun aCairnStandsOnFreeGroundAndNothingIsBuiltOverIt() {
        val s = village()
        val c = Cairns.of(s, "smoke")!!
        assertFalse(Village.fits(s, 1, c.x, c.z))
        assertTrue(Village.fits(s.copy(cairns = emptyList()), Cairns.SIZE, c.x, c.z))
        val moved = Cairns.move(s, "smoke", c.x + 3, c.z)
        assertNotNull(moved)
        assertEquals(c.x + 3, Cairns.of(moved!!, "smoke")!!.x)
        assertNull(Actions.deleteHabit(s, "smoke").cairns.firstOrNull())
    }

    @Test fun aQuitHabitWorksWithoutACairnWhenTheVillageIsFull() {
        val s = Actions.saveHabit(Start.village().copy(cairns = emptyList()), smoking, day)
        val full = s.copy(cairns = emptyList())
        assertTrue(day in quit(Quits.confirm(full, "smoke", day, evening)).doneOn)
        assertTrue(Villagers.of(full, LocalDateTime.of(day, noon), 10).none { it.habit.id == "smoke" })
    }

    @Test fun noReminderOrLockScreenCarriesTheName() {
        val h = quit(village()).copy(remindAt = LocalTime.of(21, 0))
        assertFalse(Reminders.title(h).contains("Smoking"))
        assertFalse(Reminders.text(h).contains("Smoking"))
        assertEquals("Time for the evening check.", Reminders.text(h))
        assertNotEquals(h.name, Reminders.title(h))
        // The lock shows over other apps, and an old snapshot lists every habit not kept.
        val snap = Snapshot.of(village().habits, day)
        assertFalse(snap.on(day, emptySet()).second.contains("Smoking"))
        assertFalse(snap.on(day.plusDays(1), emptySet()).second.contains("Smoking"))
        assertTrue(ScreenLock.open(village().habits, day).none { it.quit })
    }

    @Test fun aSlippedDayIsNotReminded() {
        val h = quit(Quits.slip(village(), "smoke", day, noon)).copy(remindAt = LocalTime.of(21, 0))
        assertFalse(Rules.shouldRemind(h, day, LocalTime.of(21, 0)))
        assertTrue(Rules.shouldRemind(h, day.plusDays(1), LocalTime.of(21, 0)))
    }

    @Test fun oldSavesLoadWithoutQuitFieldsAndNewOnesRoundTrip() {
        val old = """{"version":9,"state":{"habits":[{"id":"a","name":"Read","doneOn":["2026-12-06"]}]}}"""
        val loaded = Save.decode(old)
        val a = loaded.habits.single()
        assertEquals(HabitKind.Do, a.kind)
        assertNull(a.replacement)
        assertTrue(a.slipped.isEmpty())
        assertTrue(loaded.cairns.isEmpty())
        assertNull(loaded.urge)
        var s = Quits.confirm(village(), "smoke", day.minusDays(1), evening)
        s = Quits.slip(s, "smoke", day, noon)
        s = Quits.startUrge(s, "smoke", 42L, day, noon)
        assertEquals(s, Save.decode(Save.encode(s)))
    }
}
