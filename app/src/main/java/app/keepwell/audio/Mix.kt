package app.keepwell.audio

import app.keepwell.core.IsoView
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.random.Random

/** How loud a sound is and where it sits left to right, -1 to 1. */
data class Heard(val gain: Float, val pan: Float) {
    /** SoundPool's left and right volumes for a sound at [volume]. */
    fun left(volume: Float) = volume * gain * (1f - pan.coerceAtLeast(0f))
    fun right(volume: Float) = volume * gain * (1f + pan.coerceAtMost(0f))
}

/**
 * The battle heard from the camera. A sound in the middle of the screen plays in full, one at the
 * edge a little softer and one off screen softer still; a camera zoomed out hears everything a
 * little further off. Sounds lean towards the side of the screen they are on.
 */
object Ear {
    /** Screen half-widths from the centre within which a sound plays in full. */
    const val INNER = 0.5f
    /** Screen half-widths past [INNER] over which a sound fades to [FLOOR]. */
    const val SPAN = 2f
    /** Something far off screen is still heard, so a fight out of view is not silent. */
    const val FLOOR = 0.2f
    /** The view's half height at which zoom costs nothing; the attack camera starts here. */
    const val NEAR_HALF = 11f
    const val MIN_ZOOM = 0.6f
    const val MAX_PAN = 0.6f

    fun hear(view: IsoView, x: Float, z: Float): Heard {
        val (u, v) = view.screenOf(x, 0f, z)
        val off = (hypot(u, v) - INNER).coerceAtLeast(0f)
        val place = (1f - off / SPAN).coerceIn(FLOOR, 1f)
        val zoom = sqrt(NEAR_HALF / view.halfHeight).coerceIn(MIN_ZOOM, 1f)
        return Heard(place * zoom, (u * 0.5f).coerceIn(-MAX_PAN, MAX_PAN))
    }
}

/**
 * Everything heard on the battlefield sits this far under its trim, so a busy defence stays under
 * the music (tools/audio/mix_battle.py measures it).
 */
const val BATTLE_DB = -5f

/** A sound that [Sfx.varies] plays at a pitch up to this far either side of its own. */
const val VARY_RATE = 0.06f

/** And at a volume up to this much under its own. */
const val VARY_VOLUME = 0.15f

/** The rate and volume factors for one start of [s]: (1, 1) for a sound that does not vary. */
fun vary(s: Sfx, random: Random): Pair<Float, Float> =
    if (!s.varies) 1f to 1f
    else (1f + (random.nextFloat() * 2f - 1f) * VARY_RATE) to (1f - random.nextFloat() * VARY_VOLUME)

/**
 * Which sounds are playing, so no more than [Sfx.voices] of one sound play at once. When all are
 * taken, a louder new start takes the place of the quietest one and a quieter one is dropped: in a
 * volley the arrows nearest the camera are the ones heard.
 */
class Polyphony {
    private class Playing(val stream: Int, val until: Long, val gain: Float)

    private val playing = HashMap<Sfx, ArrayList<Playing>>()

    /** [PLAY], [SKIP], or the stream to stop before [s] at [gain] starts at [now] (ms). */
    fun admit(s: Sfx, gain: Float, now: Long): Int {
        if (s.voices == 0) return PLAY
        val list = playing.getOrPut(s) { ArrayList() }
        list.removeAll { it.until <= now }
        if (list.size < s.voices) return PLAY
        val quietest = list.minBy { it.gain }
        if (quietest.gain >= gain) return SKIP
        list.remove(quietest)
        return quietest.stream
    }

    /** [s] started as [stream] at [now] and plays for [lengthMs]. */
    fun started(s: Sfx, stream: Int, gain: Float, now: Long, lengthMs: Long) {
        if (s.voices == 0) return
        playing.getOrPut(s) { ArrayList() } += Playing(stream, now + lengthMs, gain)
    }

    /** How many of [s] are playing at [now]. */
    fun count(s: Sfx, now: Long): Int = playing[s]?.count { it.until > now } ?: 0

    companion object {
        const val PLAY = 0
        const val SKIP = -1
    }
}
