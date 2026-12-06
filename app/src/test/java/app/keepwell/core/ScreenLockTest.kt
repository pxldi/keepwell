package app.keepwell.core

import app.keepwell.core.UsageEvent.Kind.AllClosed
import app.keepwell.core.UsageEvent.Kind.Paused
import app.keepwell.core.UsageEvent.Kind.Resumed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ScreenLockTest {
    private val min = 60_000L
    private val midnight = 1_000_000_000L
    private val day = LocalDate.of(2026, 12, 6)
    private val insta = "com.instagram.android"
    private val tok = "com.zhiliaoapp.musically"
    private val maps = "com.google.android.apps.maps"

    private fun e(at: Long, pkg: String, kind: UsageEvent.Kind, cls: String = "Main") = UsageEvent(midnight + at, pkg, cls, kind)

    @Test fun bankCountsKeptHabitsAndHalfTheFocusMinutes() {
        assertEquals(3 * 20 + 12, ScreenLock.bank(kept = 3, perHabit = 20, focusMinutes = 25))
        assertEquals(0, ScreenLock.bank(kept = 0, perHabit = 20, focusMinutes = 1))
    }

    @Test fun noHabitsYetMeansNothingIsBanked() {
        val habits = emptyList<Habit>()
        val bank = ScreenLock.bank(ScreenLock.kept(habits, day), 20, 0)
        assertEquals(0, bank)
        assertEquals(0L, ScreenLock.remaining(bank, 0L))
        assertTrue(ScreenLock.open(habits, day).isEmpty())
    }

    @Test fun keptAndOpenHabitsComeFromToday() {
        val habits = listOf(
            Habit("a", "Read", doneOn = setOf(day)),
            Habit("b", "Run", doneOn = setOf(day.minusDays(1))),
            Habit("c", "Swim", Schedule.TimesPerWeek(1), doneOn = setOf(day.minusDays(1))),
        )
        assertEquals(1, ScreenLock.kept(habits, day))
        // Swim met its weekly count yesterday, so it asks nothing today.
        assertEquals(listOf("b"), ScreenLock.open(habits, day).map { it.id })
    }

    @Test fun aSnapshotCountsRemindersKeptOutsideTheApp() {
        val habits = listOf(Habit("a", "Read", doneOn = setOf(day)), Habit("b", "Run"), Habit("c", "Stretch"))
        val snap = Snapshot.of(habits, day)
        assertEquals(1 to listOf("Run", "Stretch"), snap.on(day, emptySet()))
        // Run kept from its reminder; a habit the app does not know is left out.
        assertEquals(2 to listOf("Stretch"), snap.on(day, setOf("b", "zz")))
    }

    @Test fun yesterdaysSnapshotStartsTheDayWithNothingKept() {
        val habits = listOf(Habit("a", "Read", doneOn = setOf(day)), Habit("b", "Run"))
        val snap = Snapshot.of(habits, day)
        assertEquals(0 to listOf("Read", "Run"), snap.on(day.plusDays(1), emptySet()))
    }

    @Test fun remainingIsFlooredAtZero() {
        assertEquals(40 * min, ScreenLock.remaining(60, 20 * min))
        assertEquals(0L, ScreenLock.remaining(20, 45 * min))
    }

    @Test fun onlyLockedAppsCount() {
        val t = Tally(midnight).fold(
            listOf(
                e(10 * min, insta, Resumed), e(25 * min, insta, Paused),
                e(25 * min, maps, Resumed), e(40 * min, maps, Paused),
                e(40 * min, tok, Resumed), e(45 * min, tok, Paused),
            ),
        )
        assertEquals(20 * min, t.used(setOf(insta, tok), midnight + 50 * min))
        assertTrue(t.inFront.isEmpty())
    }

    @Test fun anAppStillInFrontCountsUpToNow() {
        val t = Tally(midnight).fold(listOf(e(10 * min, insta, Resumed)))
        assertEquals(setOf(insta), t.inFront)
        assertEquals(15 * min, t.used(setOf(insta), midnight + 25 * min))
    }

    @Test fun anAppOpenAcrossMidnightCountsFromMidnight() {
        // The events start an hour before midnight: opened at 23:50, closed at 00:10.
        val t = Tally(midnight, from = midnight - 60 * min).fold(listOf(e(-10 * min, insta, Resumed), e(10 * min, insta, Paused)))
        assertEquals(10 * min, t.used(setOf(insta), midnight + 30 * min))
    }

    @Test fun aFirstPauseMeansTheAppWasInFrontSinceTheEventsStart() {
        val t = Tally(midnight).fold(listOf(e(5 * min, insta, Paused), e(20 * min, insta, Resumed), e(22 * min, insta, Paused), e(30 * min, insta, Paused)))
        // The later lone pause is a repeat and adds nothing.
        assertEquals(7 * min, t.used(setOf(insta), midnight + 40 * min))
    }

    @Test fun theNextDayStartsAtZeroAndKeepsTheAppInFront() {
        val t = Tally(midnight).fold(listOf(e(23 * 60 * min, insta, Resumed)))
        val next = t.nextDay(midnight + 24 * 60 * min).fold(listOf(e(24 * 60 * min + 5 * min, insta, Paused)))
        assertEquals(5 * min, next.used(setOf(insta), midnight + 25 * 60 * min))
    }

    @Test fun theScreenGoingOffClosesEverything() {
        val t = Tally(midnight).fold(listOf(e(0, insta, Resumed), e(5 * min, "", AllClosed)))
        assertTrue(t.inFront.isEmpty())
        assertEquals(5 * min, t.used(setOf(insta), midnight + 60 * min))
    }

    @Test fun anActivitySwitchInsideAnAppIsOneStretch() {
        val t = Tally(midnight).fold(
            listOf(e(0, insta, Resumed, "Feed"), e(3 * min, insta, Resumed, "Story"), e(3 * min, insta, Paused, "Feed"), e(9 * min, insta, Paused, "Story")),
        )
        assertEquals(9 * min, t.used(setOf(insta), midnight + 20 * min))
    }

    @Test fun foldsInBatchesAddUpLikeOne() {
        val events = listOf(e(0, insta, Resumed), e(4 * min, insta, Paused), e(6 * min, insta, Resumed), e(8 * min, insta, Paused))
        val once = Tally(midnight).fold(events)
        val twice = Tally(midnight).fold(events.take(1)).fold(events.drop(1))
        assertEquals(once.used(setOf(insta), midnight + 10 * min), twice.used(setOf(insta), midnight + 10 * min))
    }

    @Test fun addingAnAppAppliesAtOnce() {
        val plan = LockPlan(LockSettings(true, setOf(insta)))
        val next = ScreenLock.change(plan, LockSettings(true, setOf(insta, tok)), day)
        assertEquals(setOf(insta, tok), next.on(day).apps)
        assertNull(next.next)
    }

    @Test fun removingAnAppWaitsForTomorrow() {
        val plan = LockPlan(LockSettings(true, setOf(insta, tok)))
        val next = ScreenLock.change(plan, LockSettings(true, setOf(insta)), day)
        assertEquals(setOf(insta, tok), next.on(day).apps)
        assertEquals(setOf(insta), next.on(day.plusDays(1)).apps)
        assertTrue(ScreenLock.waiting(next, day))
        assertFalse(ScreenLock.waiting(next, day.plusDays(1)))
    }

    @Test fun turningTheLockOffWaitsForTomorrow() {
        val plan = LockPlan(LockSettings(true, setOf(insta)))
        val next = ScreenLock.change(plan, LockSettings(false, setOf(insta)), day)
        assertTrue(next.on(day).on)
        assertFalse(next.on(day.plusDays(1)).on)
        assertFalse(next.wanted.on)
    }

    @Test fun moreMinutesPerHabitWaitFewerApplyAtOnce() {
        val plan = LockPlan(LockSettings(true, setOf(insta), perHabit = 20))
        val more = ScreenLock.change(plan, LockSettings(true, setOf(insta), perHabit = 25), day)
        assertEquals(20, more.on(day).perHabit)
        assertEquals(25, more.on(day.plusDays(1)).perHabit)
        val fewer = ScreenLock.change(plan, LockSettings(true, setOf(insta), perHabit = 15), day)
        assertEquals(15, fewer.on(day).perHabit)
        assertNull(fewer.next)
    }

    @Test fun takingBackALooseningChangeDropsTheWait() {
        val plan = LockPlan(LockSettings(true, setOf(insta, tok)))
        val removed = ScreenLock.change(plan, LockSettings(true, setOf(insta)), day)
        val back = ScreenLock.change(removed, LockSettings(true, setOf(insta, tok)), day)
        assertEquals(LockPlan(LockSettings(true, setOf(insta, tok))), back)
    }

    @Test fun withTheLockOffEveryChangeAppliesAtOnce() {
        val plan = LockPlan(LockSettings(false, setOf(insta, tok), perHabit = 10))
        val next = ScreenLock.change(plan, LockSettings(false, setOf(insta), perHabit = 30), day)
        assertEquals(LockPlan(LockSettings(false, setOf(insta), perHabit = 30)), next)
        val on = ScreenLock.change(next, next.active.copy(on = true), day)
        assertTrue(on.on(day).on)
    }

    @Test fun minutesPerHabitStayInRange() {
        val next = ScreenLock.change(LockPlan(), LockSettings(perHabit = 90), day)
        assertEquals(ScreenLock.MAX_PER_HABIT, next.active.perHabit)
    }

    @Test fun aWaitingChangeIsTakenInOnItsDay() {
        val plan = ScreenLock.change(LockPlan(LockSettings(true, setOf(insta))), LockSettings(false), day)
        assertEquals(LockPlan(LockSettings(false)), plan.settled(day.plusDays(1)))
        assertEquals(plan, plan.settled(day))
    }
    @Test fun aLockThatHoldsNoAppTurnsOffAtOnce() {
        val on = ScreenLock.change(LockPlan(), LockSettings(true), day, midnight)
        val off = ScreenLock.change(on, LockSettings(false), day, midnight + 60 * min)
        assertEquals(LockPlan(LockSettings(false)), off)
    }

    @Test fun everyChangeAppliesAtOnceForTenMinutesAfterTheLockFirstHolds() {
        val on = ScreenLock.change(LockPlan(LockSettings(false, setOf(insta, tok))), LockSettings(true, setOf(insta, tok)), day, midnight)
        assertEquals(midnight, on.since)
        assertEquals(10 * min, ScreenLock.graceLeft(on, day, midnight))
        val fewer = ScreenLock.change(on, LockSettings(true, setOf(insta)), day, midnight + 5 * min)
        assertEquals(setOf(insta), fewer.on(day).apps)
        assertEquals(midnight, fewer.since)
        val off = ScreenLock.change(fewer, LockSettings(false, setOf(insta)), day, midnight + 9 * min)
        assertFalse(off.on(day).on)
        assertNull(off.next)
    }

    @Test fun afterTheGraceTurningOffWaitsForTomorrow() {
        val on = ScreenLock.change(LockPlan(), LockSettings(true, setOf(insta)), day, midnight)
        assertEquals(0L, ScreenLock.graceLeft(on, day, midnight + 10 * min))
        val off = ScreenLock.change(on, LockSettings(false, setOf(insta)), day, midnight + 11 * min)
        assertTrue(off.on(day).on)
        assertFalse(off.on(day.plusDays(1)).on)
    }

    @Test fun theFirstAppStartsTheGrace() {
        val empty = LockPlan(LockSettings(true))
        val first = ScreenLock.change(empty, LockSettings(true, setOf(insta)), day, midnight + 90 * min)
        assertEquals(midnight + 90 * min, first.since)
        val back = ScreenLock.change(first, LockSettings(true), day, midnight + 95 * min)
        assertEquals(LockPlan(LockSettings(true)), back)
    }

    @Test fun keepingTheLockOnAfterTheGraceDoesNotOpenItAgain() {
        val on = ScreenLock.change(LockPlan(), LockSettings(true, setOf(insta)), day, midnight)
        val off = ScreenLock.change(on, LockSettings(false, setOf(insta)), day, midnight + 30 * min)
        val kept = ScreenLock.change(off, LockSettings(true, setOf(insta)), day, midnight + 31 * min)
        assertEquals(midnight, kept.since)
        assertEquals(0L, ScreenLock.graceLeft(kept, day, midnight + 31 * min))
        assertNull(kept.next)
    }

    @Test fun aWaitingChangeKeepsWhenTheLockBeganToHold() {
        val on = ScreenLock.change(LockPlan(), LockSettings(true, setOf(insta, tok)), day, midnight)
        val fewer = ScreenLock.change(on, LockSettings(true, setOf(insta)), day, midnight + 20 * min)
        assertEquals(midnight, fewer.settled(day.plusDays(1)).since)
        val off = ScreenLock.change(on, LockSettings(false), day, midnight + 20 * min)
        assertNull(off.settled(day.plusDays(1)).since)
    }
}
