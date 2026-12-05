package app.keepwell.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GatesTest {
    private val today = LocalDate.of(2026, 12, 4)
    private fun kept(vararg back: Long) = GameState(activeDays = back.map { today.minusDays(it) }.toSet())
    private val varn = Campaign.target("varn")!!

    @Test fun aGateCountsTheLastDaysWithToday() {
        val g = Gate(kept = 3, days = 5)
        assertEquals(2, g.count(kept(0, 4, 5, 9), today))
        assertFalse(g.met(kept(0, 4, 5), today))
        assertTrue(g.met(kept(0, 1, 4), today))
    }

    @Test fun theLastPlaceOfEachCampaignIsGated() {
        assertTrue(Gates.last(varn))
        assertEquals(Gates.LAST_PLACE, Gates.forTarget(varn))
        assertEquals(setOf("varn", "nest"), Campaign.TARGETS.filter { Gates.forTarget(it) != null }.map { it.id }.toSet())
    }

    @Test fun nineOfFourteenIsNotEnoughTenIs() {
        val nine = kept(0, 1, 2, 4, 5, 7, 8, 10, 13)
        assertEquals("Opens after 10 of the last 14 days are kept (9 so far)", Gates.blocked(nine, varn, today))
        assertNull(Gates.blocked(GameState(activeDays = nine.activeDays + today.minusDays(11)), varn, today))
    }

    @Test fun daysBeforeTheFortnightDoNotCount() {
        val old = GameState(activeDays = (14L..40L).map { today.minusDays(it) }.toSet())
        assertNotNull(Gates.blocked(old, varn, today))
    }

    @Test fun aPlayerWhoKeepsEveryOtherDayWaitsAtTheGate() {
        var s = Playthrough.start()
        var d = LocalDate.of(2026, 1, 1)
        repeat(120) { i ->
            // Every other day nothing is done: the builders still work, but the day is not kept.
            if (i % 2 == 0) s = Playthrough.day(s, d)
            d = d.plusDays(1)
        }
        assertTrue("abbey taken", "abbey" in s.taken)
        assertFalse("seven of fourteen never opens the city", "varn" in s.taken)
    }
}
