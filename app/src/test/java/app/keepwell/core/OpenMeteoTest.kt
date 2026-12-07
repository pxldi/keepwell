package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class OpenMeteoTest {
    /** A real answer from api.open-meteo.com for 48.9, 2.4 (Paris), unchanged. */
    private val forecast = """{"latitude":48.903145,"longitude":2.401556,"generationtime_ms":0.06318092346191406,"utc_offset_seconds":0,"timezone":"GMT","timezone_abbreviation":"GMT","elevation":56.0,"current_units":{"time":"iso8601","interval":"seconds","weather_code":"wmo code","cloud_cover":"%"},"current":{"time":"2026-12-07T12:30","interval":900,"weather_code":3,"cloud_cover":100}}"""

    /** A real answer from geocoding-api.open-meteo.com for "Paris": two of its three results, some fields left out. */
    private val towns = """{"results":[{"id":2988507,"name":"Paris","latitude":48.85341,"longitude":2.3488,"elevation":42.0,"feature_code":"PPLC","country_code":"FR","timezone":"Europe/Paris","population":2138551,"postcodes":["75001","75020"],"country_id":3017382,"country":"France","admin1":"Île-de-France Region","admin2":"Paris Department"},{"id":4717560,"name":"Paris","latitude":33.66094,"longitude":-95.55551,"elevation":183.0,"feature_code":"PPLA2","country_code":"US","timezone":"America/Chicago","country_id":6252001,"country":"United States","admin1":"Texas","admin2":"Lamar"}],"generationtime_ms":0.12040138}"""

    @Test fun positionsAreRoundedToOneDecimal() {
        assertEquals(52.5, OpenMeteo.round(52.5249), 0.0)
        assertEquals(13.4, OpenMeteo.round(13.4049), 0.0)
        assertEquals(-95.6, OpenMeteo.round(-95.55551), 0.0)
        assertEquals("0.0", OpenMeteo.round(-0.04).toString())
        assertEquals(LocalSky(48.9, 2.3), OpenMeteo.at(48.85341, 2.3488))
    }

    @Test fun theForecastAddressSendsOnlyTheRoundedPositionInAnyLocale() {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals(
                "https://api.open-meteo.com/v1/forecast?latitude=52.5&longitude=13.4&current=weather_code,cloud_cover",
                OpenMeteo.forecastUrl(52.5249, 13.4049),
            )
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test fun theSearchAddressEncodesTheTown() {
        assertEquals(
            "https://geocoding-api.open-meteo.com/v1/search?name=Bad+T%C3%B6lz&count=5&language=en&format=json",
            OpenMeteo.searchUrl("  Bad Tölz "),
        )
    }

    @Test fun wmoCodesMapToTheVillagesWeather() {
        val cases = mapOf(
            0 to Weather.Clear, 1 to Weather.Clear, 3 to Weather.Cloudy, 45 to Weather.Fog, 48 to Weather.Fog,
            51 to Weather.Rain, 57 to Weather.Rain, 61 to Weather.Rain, 67 to Weather.Rain, 80 to Weather.Rain, 82 to Weather.Rain,
            71 to Weather.Snow, 77 to Weather.Snow, 85 to Weather.Snow, 86 to Weather.Snow,
            95 to Weather.Storm, 96 to Weather.Storm, 99 to Weather.Storm,
        )
        for ((code, w) in cases) assertEquals("code $code", w, OpenMeteo.weather(code, null))
    }

    @Test fun cloudCoverDecidesPartlyCloudyAndUnknownCodes() {
        assertEquals(Weather.Clear, OpenMeteo.weather(2, 30))
        assertEquals(Weather.Cloudy, OpenMeteo.weather(2, 70))
        assertEquals(Weather.Clear, OpenMeteo.weather(2, null))
        assertEquals(Weather.Cloudy, OpenMeteo.weather(42, 90))
        assertEquals(Weather.Clear, OpenMeteo.weather(null, 10))
        assertNull(OpenMeteo.weather(42, null))
        assertNull(OpenMeteo.weather(null, null))
    }

    @Test fun aForecastAnswerGivesItsWeather() {
        assertEquals(Weather.Cloudy, OpenMeteo.parseCurrent(forecast))
        assertEquals(Weather.Snow, OpenMeteo.parseCurrent("""{"current":{"weather_code":73.0,"cloud_cover":100}}"""))
    }

    @Test fun aBrokenAnswerGivesNothingAndThrowsNothing() {
        for (body in listOf("", "<html>502</html>", "{}", """{"current":null}""", """{"current":{"weather_code":{"x":1}}}""", """{"error":true,"reason":"bad"}""")) {
            assertNull(body, OpenMeteo.parseCurrent(body))
            assertEquals(body, emptyList<Town>(), OpenMeteo.parseTowns(body))
        }
    }

    @Test fun aGeocodingAnswerGivesRoundedTowns() {
        assertEquals(
            listOf(Town("Paris", "Île-de-France Region, France", 48.9, 2.3), Town("Paris", "Texas, United States", 33.7, -95.6)),
            OpenMeteo.parseTowns(towns),
        )
        assertEquals(emptyList<Town>(), OpenMeteo.parseTowns("""{"generationtime_ms":0.098347664}"""))
    }

    @Test fun theWeatherIsReadAtMostEveryHalfHour() {
        val now = 10_000_000_000L
        val sky = LocalSky(48.9, 2.3, Weather.Rain, readAt = now - OpenMeteo.REFRESH_MS + 1)
        assertFalse(OpenMeteo.due(sky, 0L, now))
        assertTrue(OpenMeteo.due(sky.copy(readAt = now - OpenMeteo.REFRESH_MS), 0L, now))
        assertTrue("never read", OpenMeteo.due(LocalSky(48.9, 2.3), 0L, now))
        assertFalse("a failed try waits as long as a reading", OpenMeteo.due(LocalSky(48.9, 2.3), now - 60_000L, now))
        assertTrue("a clock set back asks again", OpenMeteo.due(sky.copy(readAt = now + 60_000L), 0L, now))
    }

    @Test fun anOldReadingIsDroppedButThePositionStays() {
        val now = 10_000_000_000L
        val sky = LocalSky(48.9, 2.3, Weather.Storm, readAt = now - OpenMeteo.STALE_MS)
        assertEquals(sky, OpenMeteo.fresh(sky, now))
        val old = sky.copy(readAt = now - OpenMeteo.STALE_MS - 1)
        assertEquals(old.copy(weather = null), OpenMeteo.fresh(old, now))
        assertNull(OpenMeteo.fresh(null, now))
    }

    @Test fun theSkyStillLoadsFromItsJson() {
        val json = kotlinx.serialization.json.Json
        val sky = LocalSky(48.9, 2.3, Weather.Fog, 42L)
        assertEquals(sky, json.decodeFromString(LocalSky.serializer(), json.encodeToString(LocalSky.serializer(), sky)))
    }
}
