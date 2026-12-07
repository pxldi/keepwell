package app.keepwell.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/** The part of the day the village's light shows. */
enum class DayPhase { Dawn, Day, Golden, Dusk, Night }

/** When the sun rises and sets on a day, or that it does neither. */
sealed interface SunTimes {
    data class Rises(val rise: LocalTime, val set: LocalTime) : SunTimes

    /** The sun stays up all day (summer past the polar circle). */
    data object PolarDay : SunTimes

    /** The sun stays down all day (winter past the polar circle). */
    data object PolarNight : SunTimes
}

/**
 * The light over the village at a moment: [phase], [sun] from 0 at night to 1 by day, [warm] from 0
 * to 1 for the low sun of dawn and the golden hour, and [arc] for the sun's way across the sky, 0
 * at rising and 1 at setting.
 */
data class SunLight(val phase: DayPhase, val sun: Float, val warm: Float, val arc: Float)

/**
 * The sun's times and the village's light. With the owner's [LocalSky] the times come from its
 * latitude and longitude, worked out on the phone; without it the sun rises at [NightWatch.DAWN]
 * and sets at [NightWatch.BEDTIME] in the phone's own time zone.
 */
object Sun {
    /** The times used without the owner's sky. */
    val FIXED = SunTimes.Rises(NightWatch.DAWN, NightWatch.BEDTIME)

    /** Dawn starts this many minutes before sunrise, and the full day this many after it. */
    private const val DAWN_BEFORE = 40
    private const val DAY_AFTER = 60

    /** The golden hour starts this many minutes before sunset, and dusk ends this many after it. */
    private const val GOLDEN_BEFORE = 75
    private const val DUSK_AFTER = 40

    /** The sun's standard altitude at rising and setting: refraction and the disc's radius. */
    private const val HORIZON = -0.833

    /** The tilt of the earth's axis, in degrees. */
    private const val TILT = 23.4397

    /**
     * Sunrise and sunset at latitude [lat] and longitude [lon] (degrees, east positive) on [date],
     * in [zone]. This is the standard sunrise equation (the NOAA approximation): good to a minute
     * or two away from the poles, which the village does not need closer.
     */
    fun times(lat: Double, lon: Double, date: LocalDate, zone: ZoneId): SunTimes {
        // Days since the J2000 epoch at noon UTC on this date, shifted to the local solar noon.
        val days = date.toEpochDay() + 2440588.0 - 2451545.0 - lon / 360.0
        val anomaly = norm(357.5291 + 0.98560028 * days)
        val m = rad(anomaly)
        val centre = 1.9148 * sin(m) + 0.02 * sin(2 * m) + 0.0003 * sin(3 * m)
        val longitude = rad(norm(anomaly + centre + 180.0 + 102.9372))
        val transit = 2451545.0 + days + 0.0053 * sin(m) - 0.0069 * sin(2 * longitude)
        val declination = asin(sin(longitude) * sin(rad(TILT)))
        val phi = rad(lat)
        val cosHour = (sin(rad(HORIZON)) - sin(phi) * sin(declination)) / (cos(phi) * cos(declination))
        if (cosHour < -1) return SunTimes.PolarDay
        if (cosHour > 1) return SunTimes.PolarNight
        val half = acos(cosHour) / (2 * PI)
        return SunTimes.Rises(clock(transit - half, zone), clock(transit + half, zone))
    }

    /** The sun's times at [date] in [zone] for the owner's [sky], or [FIXED] without one. */
    fun times(sky: LocalSky?, date: LocalDate, zone: ZoneId): SunTimes =
        sky?.let { times(it.lat, it.lon, date, zone) } ?: FIXED

    /** The light at [now] (local time in [zone]) under the owner's [sky], or at the fixed times without one. */
    fun light(now: LocalDateTime, zone: ZoneId, sky: LocalSky?): SunLight = light(now.toLocalTime(), times(sky, now.toLocalDate(), zone))

    /** The light at [at] on a day with [times]. Between the key moments the light runs in a straight line. */
    fun light(at: LocalTime, times: SunTimes): SunLight {
        val t = at.toSecondOfDay() / 60f
        return when (times) {
            SunTimes.PolarDay -> SunLight(DayPhase.Day, 1f, 0f, t / MINUTES)
            SunTimes.PolarNight -> SunLight(DayPhase.Night, 0f, 0f, 0.5f)
            is SunTimes.Rises -> {
                val k = keys(times)
                val rise = k.rise
                val set = k.set
                // A sun that sets past midnight in this zone counts the small hours as the day before's evening.
                val now = if (set > MINUTES && t < k.dawn) t + MINUTES else t
                val phase = when {
                    now < k.dawn || now >= k.night -> DayPhase.Night
                    now < k.day -> DayPhase.Dawn
                    now < k.golden -> DayPhase.Day
                    now < set -> DayPhase.Golden
                    else -> DayPhase.Dusk
                }
                val points = listOf(
                    Key(k.dawn, 0f, 0f), Key(rise, 0.5f, 0.9f), Key(k.day, 1f, 0f),
                    Key(k.golden, 1f, 0f), Key(set - 25f, 0.85f, 1f), Key(set, 0.5f, 0.9f), Key(k.night, 0f, 0f),
                ).sortedBy { it.at }
                val (sun, warm) = along(points, now)
                SunLight(phase, sun, warm, ((now - rise) / (set - rise)).coerceIn(0f, 1f))
            }
        }
    }

    /**
     * A time in the middle of [phase] on a day with the fixed times, for the debug tools that show
     * each part of the day on demand.
     */
    fun middle(phase: DayPhase): LocalTime {
        val k = keys(FIXED)
        val (from, to) = when (phase) {
            DayPhase.Dawn -> k.dawn to k.day
            DayPhase.Day -> k.day to k.golden
            DayPhase.Golden -> k.golden to k.set
            DayPhase.Dusk -> k.set to k.night
            // Late in the evening, not the small hours, where the lamps still show the day before (Homes.DAY_TURNS).
            DayPhase.Night -> k.night to k.night + 300f
        }
        return LocalTime.ofSecondOfDay(((((from + to) / 2) % MINUTES) * 60).toLong())
    }

    private const val MINUTES = 24 * 60f

    private data class Key(val at: Float, val sun: Float, val warm: Float)

    /** The key moments of a day in minutes after midnight. */
    private data class Keys(val dawn: Float, val rise: Float, val day: Float, val golden: Float, val set: Float, val night: Float)

    private fun keys(times: SunTimes.Rises): Keys {
        val rise = times.rise.toSecondOfDay() / 60f
        var set = times.set.toSecondOfDay() / 60f
        if (set <= rise) set += MINUTES
        // On a short winter day the morning and the golden hour meet at noon and the full day is gone.
        val noon = (rise + set) / 2
        val day = minOf(rise + DAY_AFTER, noon)
        val golden = maxOf(set - GOLDEN_BEFORE, noon)
        return Keys(rise - DAWN_BEFORE, rise, day, golden, set, set + DUSK_AFTER)
    }

    /** The sun and the warmth at [t] on the line through [points]. */
    private fun along(points: List<Key>, t: Float): Pair<Float, Float> {
        if (t <= points.first().at || t >= points.last().at) return 0f to 0f
        val i = points.indexOfLast { it.at <= t }
        val a = points[i]
        val b = points[i + 1]
        val f = if (b.at > a.at) (t - a.at) / (b.at - a.at) else 1f
        return (a.sun + (b.sun - a.sun) * f) to (a.warm + (b.warm - a.warm) * f)
    }

    private fun clock(julian: Double, zone: ZoneId): LocalTime =
        Instant.ofEpochMilli(((julian - 2440587.5) * 86_400_000.0).toLong()).atZone(zone).toLocalTime()

    private fun rad(deg: Double) = deg * PI / 180.0

    private fun norm(deg: Double) = ((deg % 360.0) + 360.0) % 360.0
}
