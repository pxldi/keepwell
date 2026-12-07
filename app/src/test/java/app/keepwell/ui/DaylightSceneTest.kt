package app.keepwell.ui

import app.keepwell.core.DayPhase
import app.keepwell.core.Habit
import app.keepwell.core.Kind
import app.keepwell.core.LocalSky
import app.keepwell.core.Res
import app.keepwell.core.Start
import app.keepwell.core.Weather
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DaylightSceneTest {
    private val day = LocalDate.of(2026, 12, 7)
    private val zone = ZoneId.of("Europe/Berlin")
    private val s = Start.village().copy(habits = listOf(Habit("a", "A", yields = Res.Food)))
    private val hall = "b:${s.buildings.first { it.kind == Kind.Hall }.id}"

    @Test fun theVillageIsLitByTheClock() {
        val noon = villageScene(s, now = day.atTime(12, 0), zone = zone).daylight!!
        assertEquals("day", noon.phase)
        assertEquals(1f, noon.sun)
        val night = villageScene(s, now = day.atTime(23, 0), zone = zone).daylight!!
        assertEquals("night", night.phase)
        assertEquals(0f, night.sun)
    }

    @Test fun theOwnersSkySetsTheSunsTimesAndTheWeather() {
        // 16:30 in Berlin in December is after sunset, though the fixed times call it day.
        val sky = LocalSky(52.5, 13.4, Weather.Snow)
        val scene = villageScene(s, now = day.atTime(16, 30), zone = zone, sky = sky)
        assertEquals("dusk", scene.daylight!!.phase)
        assertEquals("snow", scene.daylight!!.weather)
    }

    @Test fun onlyFallingWeatherAsksForFrames() {
        fun fps(w: Weather?) = villageScene(s, now = day.atTime(12, 0), zone = zone, sky = LocalSky(52.5, 13.4, w)).fps
        assertNull(fps(null))
        assertNull(fps(Weather.Clear))
        assertNull(fps(Weather.Fog))
        assertEquals(30, fps(Weather.Rain))
        assertEquals(30, fps(Weather.Storm))
        assertEquals(30, fps(Weather.Snow))
    }

    @Test fun aForcedTimeOfDayMovesTheLampsWithTheLight() {
        val noon = villageScene(s, now = day.atTime(12, 0), zone = zone)
        assertEquals("waiting", noon.lamps!![hall])
        val forced = villageScene(s, now = day.atTime(12, 0), zone = zone, forced = ForcedSky(DayPhase.Night, Weather.Storm))
        assertEquals("night", forced.daylight!!.phase)
        assertEquals("storm", forced.daylight!!.weather)
        assertEquals("dark", forced.lamps!![hall])
    }
}
