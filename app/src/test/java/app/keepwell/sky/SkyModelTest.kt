package app.keepwell.sky

import android.app.Application
import app.keepwell.core.LocalSky
import app.keepwell.core.OpenMeteo
import app.keepwell.core.Town
import app.keepwell.core.Weather
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The sky's gate on the network, with a fake GET and clock: everything runs at once on the test thread. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SkyModelTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private var now = 10_000_000_000L
    private val asked = mutableListOf<String>()
    private var answer: String? = """{"current":{"weather_code":61,"cloud_cover":90}}"""
    private val paris = Town("Paris", "France", 48.9, 2.3)

    private fun model() = SkyModel(app, scope, get = { asked += it; answer }, clock = { now }, io = Dispatchers.Unconfined)

    @After fun stop() = scope.cancel()

    @Test fun offAsksNothing() {
        val m = model()
        m.start()
        assertNull(m.sky)
        assertEquals(emptyList<String>(), asked)
        m.stop()
    }

    @Test fun aTownTurnsItOnAndReadsTheWeatherForTheRoundedPosition() {
        val m = model()
        m.start()
        m.use(Town("Paris", "France", 48.85341, 2.3488))
        assertEquals(listOf(OpenMeteo.forecastUrl(48.9, 2.3)), asked)
        assertEquals(LocalSky(48.9, 2.3, Weather.Rain, now), m.sky)
        assertEquals("Paris", m.place)
        // A second model reads what the first stored, as the app does after a restart.
        assertEquals(m.sky, model().sky)
        assertEquals("Paris", model().place)
        m.stop()
    }

    @Test fun theWeatherIsAskedAgainOnlyAfterHalfAnHourAndOnlyWhileInFront() {
        val m = model()
        m.start()
        m.use(paris)
        asked.clear()
        now += OpenMeteo.REFRESH_MS - 1
        m.stop()
        m.start()
        assertEquals("not yet", emptyList<String>(), asked)
        m.stop()
        now += 1
        assertEquals("stopped: nothing while the app is away", emptyList<String>(), asked)
        m.start()
        assertEquals(1, asked.size)
        m.stop()
    }

    @Test fun aFailedReadKeepsTheLastWeatherAndWaitsBeforeTryingAgain() {
        val m = model()
        m.start()
        m.use(paris)
        val before = m.sky
        answer = null
        now += OpenMeteo.REFRESH_MS
        m.stop()
        m.start()
        assertEquals(before, m.sky)
        assertEquals(2, asked.size)
        m.stop()
        m.start()
        assertEquals("the failed try counts", 2, asked.size)
        m.stop()
    }

    @Test fun anOldReadingIsDroppedOnStart() {
        val m = model()
        m.start()
        m.use(paris)
        m.stop()
        val readAt = now
        answer = null
        now += OpenMeteo.STALE_MS + 1
        m.start()
        assertEquals(LocalSky(48.9, 2.3, null, readAt), m.sky)
        m.stop()
    }

    @Test fun turningOffForgetsEverything() {
        val m = model()
        m.start()
        m.use(paris)
        m.turnOff()
        assertNull(m.sky)
        assertNull(m.place)
        assertNull(model().sky)
        assertTrue(app.getSharedPreferences("sky", 0).all.isEmpty())
        m.stop()
    }

    @Test fun aTownSearchGoesThroughTheGeocoder() = runBlocking {
        answer = """{"results":[{"name":"Paris","latitude":48.85341,"longitude":2.3488,"country":"France"}]}"""
        val m = model()
        assertEquals(listOf(Town("Paris", "France", 48.9, 2.3)), m.search("Paris"))
        assertEquals(listOf(OpenMeteo.searchUrl("Paris")), asked)
        answer = null
        assertNull("no connection", m.search("Paris"))
    }
}
