package app.keepwell.core

import kotlin.math.cos
import kotlin.math.sin

/** A point on the ground plane, y = 0. */
data class Ground(val x: Float, val z: Float)

/**
 * A fixed isometric camera with an orthographic projection. It looks at ([targetX], 0, [targetZ])
 * from [yawDeg] around the vertical and [pitchDeg] above the ground, and shows [halfHeight] world
 * units above and below the centre of the screen.
 *
 * The scene and the touch layer both use this, so a tap lands on the tile that was drawn under
 * the finger. Screen coordinates are normalised: u runs -1..1 left to right, v runs -1..1 bottom
 * to top.
 */
data class IsoView(
    val targetX: Float = 0f,
    val targetZ: Float = 0f,
    val yawDeg: Float = 45f,
    val pitchDeg: Float = 35f,
    val halfHeight: Float = 6f,
    val aspect: Float = 0.5f,
    val distance: Float = 40f,
) {
    private val yaw = Math.toRadians(yawDeg.toDouble())
    private val pitch = Math.toRadians(pitchDeg.toDouble())

    /** Unit vector from the target towards the eye. */
    private val back = floatArrayOf((cos(pitch) * sin(yaw)).toFloat(), sin(pitch).toFloat(), (cos(pitch) * cos(yaw)).toFloat())
    val right = floatArrayOf(cos(yaw).toFloat(), 0f, (-sin(yaw)).toFloat())
    val up = floatArrayOf((-sin(pitch) * sin(yaw)).toFloat(), cos(pitch).toFloat(), (-sin(pitch) * cos(yaw)).toFloat())

    val eye = floatArrayOf(targetX + back[0] * distance, back[1] * distance, targetZ + back[2] * distance)

    val halfWidth: Float get() = halfHeight * aspect

    /** The ground point under the normalised screen point (u, v). */
    fun groundAt(u: Float, v: Float): Ground {
        val ox = eye[0] + right[0] * u * halfWidth + up[0] * v * halfHeight
        val oy = eye[1] + right[1] * u * halfWidth + up[1] * v * halfHeight
        val oz = eye[2] + right[2] * u * halfWidth + up[2] * v * halfHeight
        // The view ray runs along -back.
        val t = oy / back[1]
        return Ground(ox - back[0] * t, oz - back[2] * t)
    }

    /** The normalised screen point of the world point (x, y, z). */
    fun screenOf(x: Float, y: Float, z: Float): Pair<Float, Float> {
        val dx = x - targetX
        val dz = z - targetZ
        val u = (dx * right[0] + y * right[1] + dz * right[2]) / halfWidth
        val v = (dx * up[0] + y * up[1] + dz * up[2]) / halfHeight
        return u to v
    }
}
