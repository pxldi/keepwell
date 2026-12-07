package app.keepwell.core

import kotlinx.serialization.Serializable

/** The weather over the owner, as the village shows it. */
@Serializable
enum class Weather { Clear, Cloudy, Rain, Storm, Snow, Fog }

/**
 * The owner's sky, for a village lit and rained on like the place they are in. Keepwell reads it
 * only when the owner opts in. [lat] and [lon] are rounded to one decimal (about 10 km); the sun's
 * times are worked out from them on the phone. [weather] is null until it has been read, and
 * [readAt] (epoch milliseconds) says when it was.
 */
@Serializable
data class LocalSky(val lat: Double, val lon: Double, val weather: Weather? = null, val readAt: Long = 0L)
