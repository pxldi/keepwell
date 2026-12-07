package app.keepwell.sky

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.keepwell.core.LocalSky
import app.keepwell.core.OpenMeteo
import app.keepwell.core.Town
import app.keepwell.ui.SkyUi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

/** A plain GET with short timeouts: the body, or null on any failure. Open-Meteo needs no key. */
fun httpGet(url: String): String? = runCatching {
    val c = URL(url).openConnection() as HttpURLConnection
    c.connectTimeout = 10_000
    c.readTimeout = 10_000
    // Android's default agent names the phone's model and build; the request should carry nothing but the position.
    c.setRequestProperty("User-Agent", "Keepwell")
    try {
        if (c.responseCode == HttpURLConnection.HTTP_OK) c.inputStream.bufferedReader().use { it.readText() } else null
    } finally {
        c.disconnect()
    }
}.getOrNull()

/**
 * The owner's local sky: off until they opt in, then a rounded position and the last weather
 * read for it. It lives in its own preferences, outside the save, so an exported save carries no
 * position and an imported one turns nothing on. The weather is read only between [start] and
 * [stop], which the activity calls as it comes to the front and leaves it, so nothing is fetched
 * in the background. A failed read changes nothing and says nothing.
 */
class SkyModel(
    private val app: Application,
    private val scope: CoroutineScope,
    private val get: (String) -> String? = ::httpGet,
    private val clock: () -> Long = System::currentTimeMillis,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : SkyUi {
    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    override var sky by mutableStateOf(load())
        private set
    override var place by mutableStateOf(prefs.getString(PLACE, null))
        private set

    /** When the weather was last asked for, read or not. Kept in memory: a restart may ask once more. */
    private var triedAt = 0L
    private var started = false
    private var ticker: Job? = null

    private fun load(): LocalSky? = prefs.getString(SKY, null)?.let { runCatching { json.decodeFromString(LocalSky.serializer(), it) }.getOrNull() }

    private fun store(next: LocalSky?) {
        sky = next
        prefs.edit().apply { if (next == null) remove(SKY) else putString(SKY, json.encodeToString(LocalSky.serializer(), next)) }.apply()
    }

    /** The app is in front: read the weather if it is due, and check again every few minutes. */
    fun start() {
        started = true
        refresh()
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive) {
                delay(CHECK_MS)
                if (started) refresh()
            }
        }
    }

    /** The app left the front: no more reads until [start]. */
    fun stop() {
        started = false
        ticker?.cancel()
        ticker = null
    }

    private fun refresh() {
        val s = sky ?: return
        val now = clock()
        OpenMeteo.fresh(s, now).let { if (it != s) store(it) }
        if (started && OpenMeteo.due(s, triedAt, now)) read(s)
    }

    private fun read(at: LocalSky) {
        triedAt = clock()
        scope.launch {
            val weather = withContext(io) { get(OpenMeteo.forecastUrl(at.lat, at.lon)) }?.let(OpenMeteo::parseCurrent) ?: return@launch
            // Turned off or moved while the answer was on its way: that answer is for nothing.
            val now = sky ?: return@launch
            if (now.lat != at.lat || now.lon != at.lon) return@launch
            store(now.copy(weather = weather, readAt = clock()))
        }
    }

    private fun turnOn(next: LocalSky, name: String?) {
        place = name
        prefs.edit().apply { if (name == null) remove(PLACE) else putString(PLACE, name) }.apply()
        store(next)
        read(next)
    }

    override fun allowed(): Boolean = Locate.allowed(app)

    override suspend fun locate(): Boolean {
        val fix = Locate.coarse(app) ?: return false
        turnOn(OpenMeteo.at(fix.latitude, fix.longitude), null)
        return true
    }

    override suspend fun search(name: String): List<Town>? =
        withContext(io) { get(OpenMeteo.searchUrl(name)) }?.let(OpenMeteo::parseTowns)

    override fun use(town: Town) = turnOn(OpenMeteo.at(town.lat, town.lon), town.name)

    override fun turnOff() {
        place = null
        prefs.edit().clear().apply()
        sky = null
    }

    private companion object {
        const val PREFS = "sky"
        const val SKY = "sky"
        const val PLACE = "place"

        /** How often the app checks whether a read is due; the read itself waits for [OpenMeteo.REFRESH_MS]. */
        const val CHECK_MS = 5 * 60_000L
    }
}
