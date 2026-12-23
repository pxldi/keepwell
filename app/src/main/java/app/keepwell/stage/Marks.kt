package app.keepwell.stage

/**
 * The shapes a battle shows on its field this frame: health bars, rings on the grass and the fog
 * round a raider (godot/marks.gd). Godot draws them, so they move with the ground and the fighters
 * and shake with the camera. Each takes [STRIDE] floats: kind, actor, x, y, z, size, a, b, w, rgb.
 * With an actor (0 or more) the mark stands where that actor stands, and x and z are not read.
 */
class Marks {
    private var data = FloatArray(32 * STRIDE)
    private var n = 0

    fun clear() { n = 0 }

    /** A health bar [width] tiles wide, [share] full, over (x, y, z) or over [actor]. */
    fun bar(x: Float, y: Float, z: Float, width: Float, share: Float, rgb: Float, actor: Int = -1) =
        add(BAR, actor, x, y, z, width, share.coerceIn(0f, 1f), 0f, 0f, rgb)

    /** A disc of [radius] on the grass, [fill] solid, with a rim [rim] solid and [width] tiles wide. */
    fun ring(x: Float, z: Float, radius: Float, rgb: Float, fill: Float, rim: Float = 0f, width: Float = 0f) =
        add(RING, -1, x, 0f, z, radius, fill, rim, width, rgb)

    /** A [ring] round [actor] whose rim wavers like cloud. */
    fun fog(actor: Int, radius: Float, rgb: Float, fill: Float, rim: Float, width: Float) =
        add(FOG, actor, 0f, 0f, 0f, radius, fill, rim, width, rgb)

    private fun add(kind: Int, actor: Int, x: Float, y: Float, z: Float, size: Float, a: Float, b: Float, w: Float, rgb: Float) {
        if ((n + 1) * STRIDE > data.size) data = data.copyOf(data.size * 2)
        val o = n * STRIDE
        data[o] = kind.toFloat(); data[o + 1] = actor.toFloat(); data[o + 2] = x; data[o + 3] = y; data[o + 4] = z
        data[o + 5] = size; data[o + 6] = a; data[o + 7] = b; data[o + 8] = w; data[o + 9] = rgb
        n++
    }

    fun toArray(): FloatArray = data.copyOf(n * STRIDE)

    companion object {
        const val STRIDE = 10
        const val BAR = 1
        const val RING = 2
        const val FOG = 3
    }
}

/**
 * Where a piece of the app's UI stands in the world: a chip over a yard, a plaque over a camp. The
 * app hands Godot its picture (ui/WorldPin.kt) and Godot draws it with its middle [dx], [dy] pixels
 * from where (x, y, z) shows, or from a point [y] over [actor] when that is 0 or more.
 */
data class Pin(
    val x: Float, val y: Float, val z: Float,
    val dx: Float = 0f, val dy: Float = 0f,
    val scale: Float = 1f, val alpha: Float = 1f,
    val actor: Int = -1,
) {
    companion object {
        /** Floats per pin in [Feed.pins]: id, picture, w, h, x, y, z, actor, dx, dy, scale, alpha. */
        const val STRIDE = 12
    }
}
