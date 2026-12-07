package app.keepwell.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import kotlin.math.roundToLong

/** A town the owner typed, as Open-Meteo's geocoding found it. [area] is its region and country. */
data class Town(val name: String, val area: String, val lat: Double, val lon: Double)

/**
 * The owner's local sky from Open-Meteo (open-meteo.com): the addresses the app asks, what their
 * answers mean, and when to ask again. Every position is rounded to one decimal (about 10 km)
 * before it is stored or sent. The network calls themselves are in `app.keepwell.sky`.
 */
object OpenMeteo {
    /** The weather is read at most this often while the app is open. */
    const val REFRESH_MS = 30 * 60_000L

    /** A reading older than this no longer says what the sky does now, so the village drops it. */
    const val STALE_MS = 3 * 60 * 60_000L

    private val json = Json { ignoreUnknownKeys = true }

    /** [x] to one decimal. Adding 0.0 turns -0.0 into 0.0, so the address never carries "-0.0". */
    fun round(x: Double): Double = (x * 10).roundToLong() / 10.0 + 0.0

    /** [lat] and [lon] rounded to one decimal, as [LocalSky] keeps them. */
    fun at(lat: Double, lon: Double): LocalSky = LocalSky(round(lat), round(lon))

    // Double.toString always writes a full stop, where "%.1f" would write "52,5" in a German locale.
    fun forecastUrl(lat: Double, lon: Double): String =
        "https://api.open-meteo.com/v1/forecast?latitude=${round(lat)}&longitude=${round(lon)}&current=weather_code,cloud_cover"

    fun searchUrl(name: String): String =
        "https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(name.trim(), "UTF-8")}&count=5&language=en&format=json"

    /**
     * A WMO weather code (what Open-Meteo reports) as the village's [Weather]. [cloudCover] in percent
     * decides "partly cloudy" and any code this table does not know. Null when neither says anything.
     */
    fun weather(code: Int?, cloudCover: Int?): Weather? = when (code) {
        0, 1 -> Weather.Clear
        2 -> if (cloudCover != null && cloudCover >= 50) Weather.Cloudy else Weather.Clear
        3 -> Weather.Cloudy
        45, 48 -> Weather.Fog
        in 51..67, in 80..82 -> Weather.Rain
        in 71..77, 85, 86 -> Weather.Snow
        in 95..99 -> Weather.Storm
        else -> cloudCover?.let { if (it >= 50) Weather.Cloudy else Weather.Clear }
    }

    /** The weather in a forecast answer, or null when the answer cannot be read. */
    fun parseCurrent(body: String): Weather? = runCatching {
        val current = (json.parseToJsonElement(body) as? JsonObject)?.get("current") as? JsonObject ?: return@runCatching null
        fun num(key: String) = (current[key]?.jsonPrimitive?.doubleOrNull)?.toInt()
        weather(num("weather_code"), num("cloud_cover"))
    }.getOrNull()

    /** The towns in a geocoding answer, their positions rounded. An answer without results is an empty list. */
    fun parseTowns(body: String): List<Town> = runCatching {
        val results = (json.parseToJsonElement(body) as? JsonObject)?.get("results") as? JsonArray ?: return@runCatching emptyList()
        results.mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            fun text(key: String) = o[key]?.jsonPrimitive?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }
            val name = text("name") ?: return@mapNotNull null
            val lat = o["latitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val lon = o["longitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            Town(name, listOfNotNull(text("admin1"), text("country")).joinToString(", "), round(lat), round(lon))
        }
    }.getOrDefault(emptyList())

    /**
     * True when the weather should be read again at [now]: the last reading and the last try are
     * both [REFRESH_MS] old. The try counts too, so a phone without a connection does not ask on
     * every check. A clock set back counts as due.
     */
    fun due(sky: LocalSky, triedAt: Long, now: Long): Boolean = old(sky.readAt, now) && old(triedAt, now)

    private fun old(at: Long, now: Long) = now - at !in 0 until REFRESH_MS

    /** [sky] without a reading older than [STALE_MS], so the village does not rain all night on yesterday's shower. */
    fun fresh(sky: LocalSky?, now: Long): LocalSky? =
        if (sky?.weather != null && now - sky.readAt !in 0..STALE_MS) sky.copy(weather = null) else sky
}
