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
}
