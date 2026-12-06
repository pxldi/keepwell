package app.keepwell.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class FocusTest {
    private val today = LocalDate.of(2026, 12, 4)
    private val t0 = 1_800_000_000_000L
    private val min = 60_000L
    private val session = FocusSession(minutes = 25, startedAt = t0)

    @Test fun runningSessionIsNotSettled() {
        assertNull(Rules.settleFocus(session, t0 + 10 * min, left = false))
    }

    @Test fun leavingEarlyPaysWholeMinutesDone() {
        assertEquals(FocusResult(10, 25), Rules.settleFocus(session, t0 + 10 * min + 59_000, left = true))
    }

    @Test fun aSessionPastItsEndIsHeldEvenIfTheOwnerLeftAfterwards() {
        assertEquals(FocusResult(25, 25), Rules.settleFocus(session, t0 + 25 * min, left = false))
        assertEquals(FocusResult(25, 25), Rules.settleFocus(session, t0 + 90 * min, left = true))
    }

    @Test fun secondsLeftRoundUpAndStopAtZero() {
        assertEquals(25 * 60, session.secondsLeft(t0))
        assertEquals(1, session.secondsLeft(session.endsAt - 1))
        assertEquals(0, session.secondsLeft(session.endsAt + 5_000))
    }

    @Test fun aSecondStartDoesNotResetTheClock() {
        val running = Actions.startFocus(GameState(), 25, t0)
        assertSame(running, Actions.startFocus(running, 50, t0 + min))
    }

    @Test fun finishingClearsTheSession() {
        val running = Actions.startFocus(GameState(), 25, t0)
        assertNull(Actions.finishFocus(running, FocusResult(25, 25), today).focus)
    }

    @Test fun aRunningSessionSurvivesASave() {
        val running = Actions.startFocus(GameState(), 25, t0)
        assertEquals(session, Save.decode(Save.encode(running)).focus)
    }

    @Test fun aHeldSessionBanksHalfItsMinutesAndAnEarlyOneNone() {
        val held = Rules.focusOutcome(FocusResult(25, 25), emptyList(), trained = false)
        assertEquals(30, held.embers)
        assertEquals(12, held.banked)
        assertEquals(false, held.sped)
        val left = Rules.focusOutcome(FocusResult(10, 25), emptyList(), trained = true)
        assertEquals(5, left.embers)
        assertEquals(0, left.banked)
        assertEquals(true, left.sped)
    }

    @Test fun anOutcomeNamesEachSiteOnce() {
        val farm = Construction(7, Kind.Farm, 1, 2, 2, left = 1000L)
        val o = Rules.focusOutcome(FocusResult(1, 1), listOf(farm, farm.copy(left = 10L)), trained = false)
        assertEquals(listOf(farm), o.sites)
    }
}
