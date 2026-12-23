package app.keepwell.core

import kotlin.math.abs
import kotlin.math.exp

/**
 * One axis of a camera after the finger let it go: it glides on and slows down. Where it ran past
 * its edge it comes back on a spring that does not swing over. [still] is the distance and, per
 * second, the speed below which it has come to rest.
 */
class Coast(var at: Float, var speed: Float, private val lo: Float, private val hi: Float, private val still: Float) {
    /** Moves on by [dt] seconds. False once it rests, inside its edges. */
    fun step(dt: Float): Boolean {
        val edge = at.coerceIn(lo, hi)
        if (at == edge) {
            // The exact path of a speed that falls off, so the frame rate does not change where it ends.
            val left = exp(-DRAG * dt)
            at += speed * (1f - left) / DRAG
            speed *= left
            if (at in lo..hi && abs(speed) < still) speed = 0f
            return speed != 0f || at !in lo..hi
        }
        // A critically damped spring, solved for the whole step.
        val a = at - edge
        val b = speed + SPRING * a
        val left = exp(-SPRING * dt)
        at = edge + (a + b * dt) * left
        speed = (b - SPRING * (a + b * dt)) * left
        if (abs(at - edge) < still && abs(speed) < still * SPRING) {
            at = edge
            speed = 0f
            return false
        }
        return true
    }

    companion object {
        /** How fast a glide dies away, per second: it ends up speed / DRAG further on. */
        const val DRAG = 4.5f

        /** The spring's rate, per second. It is home after about a third of a second. */
        const val SPRING = 14f

        /**
         * Where a camera at [at] goes when a finger drags it by [by]. Past [lo] or [hi] it gives
         * less the further it is pulled, and never more than [room].
         */
        fun drag(at: Float, by: Float, lo: Float, hi: Float, room: Float): Float = show(pulled(at, lo, hi, room) + by, lo, hi, room)

        /** Where a camera shows when the finger has pulled it to [raw]. */
        fun show(raw: Float, lo: Float, hi: Float, room: Float): Float {
            val edge = raw.coerceIn(lo, hi)
            val over = raw - edge
            return edge + over * room / (room + abs(over))
        }

        /** How far the finger has pulled a camera that shows at [at]: [show] the other way round. */
        fun pulled(at: Float, lo: Float, hi: Float, room: Float): Float {
            val edge = at.coerceIn(lo, hi)
            val over = (at - edge).coerceIn(-0.99f * room, 0.99f * room)
            return edge + over * room / (room - abs(over))
        }
    }
}
