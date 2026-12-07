package app.keepwell.core

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SunTest {
    private val solstice = LocalDate.of(2024, 6, 21)
    private val winter = LocalDate.of(2024, 12, 21)

    /** Checks [times] against published sunrise and sunset, to within a few minutes. */
    private fun near(rise: String, set: String, times: SunTimes) {
        val t = times as SunTimes.Rises
        val within = { a: LocalTime, b: String -> abs(a.toSecondOfDay() - LocalTime.parse(b).toSecondOfDay()) <= 4 * 60 }
        assertTrue("rise ${t.rise}, not $rise", within(t.rise, rise))
        assertTrue("set ${t.set}, not $set", within(t.set, set))
    }

    @Test fun sunriseAndSunsetMatchKnownCities() {
        near("04:43", "21:21", Sun.times(51.5, -0.1, solstice, ZoneId.of("Europe/London")))
        near("08:04", "15:53", Sun.times(51.5, -0.1, winter, ZoneId.of("Europe/London")))
        near("04:43", "21:33", Sun.times(52.5, 13.4, solstice, ZoneId.of("Europe/Berlin")))
        near("05:41", "20:05", Sun.times(-33.9, 151.2, winter, ZoneId.of("Australia/Sydney")))
    }

    @Test fun pastThePolarCircleTheSunStaysUpOrDown() {
        val tromso = ZoneId.of("Europe/Oslo")
        assertEquals(SunTimes.PolarDay, Sun.times(69.6, 19.0, solstice, tromso))
        assertEquals(SunTimes.PolarNight, Sun.times(69.6, 19.0, winter, tromso))
        assertEquals(DayPhase.Day, Sun.light(LocalTime.of(1, 0), SunTimes.PolarDay).phase)
        assertEquals(0f, Sun.light(LocalTime.of(12, 0), SunTimes.PolarNight).sun)
    }

    @Test fun withoutTheOwnersSkyTheDayRunsFromDawnToBedtime() {
        val zone = ZoneId.of("Europe/Berlin")
        assertEquals(Sun.FIXED, Sun.times(null, winter, zone))
        fun at(h: Int, m: Int) = Sun.light(winter.atTime(h, m), zone, null)
        assertEquals(DayPhase.Night, at(5, 0).phase)
        assertEquals(DayPhase.Dawn, at(7, 0).phase)
        assertEquals(DayPhase.Day, at(13, 0).phase)
        assertEquals(1f, at(13, 0).sun)
        assertEquals(DayPhase.Golden, at(19, 30).phase)
        assertTrue(at(19, 30).warm > 0.5f)
        assertEquals(DayPhase.Dusk, at(20, 0).phase)
        assertEquals(DayPhase.Night, at(23, 0).phase)
        assertEquals(0f, at(23, 0).sun)
    }

    @Test fun theLightRisesAndFallsWithoutJumps() {
        var last = Sun.light(LocalTime.MIDNIGHT, Sun.FIXED)
        for (minute in 1 until 24 * 60) {
            val now = Sun.light(LocalTime.ofSecondOfDay(minute * 60L), Sun.FIXED)
            assertTrue("sun jumps at minute $minute", abs(now.sun - last.sun) < 0.05f)
            assertTrue("warmth jumps at minute $minute", abs(now.warm - last.warm) < 0.05f)
            last = now
        }
    }

    @Test fun aShortWinterDayHasNoFullDayButStaysInOrder() {
        val short = SunTimes.Rises(LocalTime.of(11, 0), LocalTime.of(13, 0))
        val phases = (0 until 24 * 60 step 10).map { Sun.light(LocalTime.ofSecondOfDay(it * 60L), short).phase }
            .filterIndexed { i, p -> i == 0 || p != Sun.light(LocalTime.ofSecondOfDay((i - 1) * 600L), short).phase }
        assertEquals(listOf(DayPhase.Night, DayPhase.Dawn, DayPhase.Golden, DayPhase.Dusk, DayPhase.Night), phases)
    }

    @Test fun theMiddleOfEachPartOfTheDayIsInThatPart() {
        for (phase in DayPhase.entries) assertEquals(phase, Sun.light(Sun.middle(phase), Sun.FIXED).phase)
        // Late enough for the evening's dark lamps, before the lamps turn to the next day.
        assertTrue(Sun.middle(DayPhase.Night).isAfter(Homes.EVENING))
    }
}
