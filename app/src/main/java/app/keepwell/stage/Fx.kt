package app.keepwell.stage

/**
 * Moments the Godot scene plays once (godot/fx.gd): a hurt flash, a building shaking under a blow,
 * a collapse in dust, a poof where a fighter falls, a camera shake. A screen adds them as they
 * happen and IsoStage hands them to [Feed] once a frame, so each one plays once.
 * Each takes [STRIDE] floats: kind, id, x, y, z, size. What id, x, y, z and size mean is per kind.
 */
class Fx {
    private var data = FloatArray(8 * STRIDE)
    private var n = 0

    fun add(kind: Int, id: Int = 0, x: Float = 0f, y: Float = 0f, z: Float = 0f, size: Float = 0f) {
        if ((n + 1) * STRIDE > data.size) data = data.copyOf(data.size * 2)
        val o = n * STRIDE
        data[o] = kind.toFloat(); data[o + 1] = id.toFloat(); data[o + 2] = x; data[o + 3] = y; data[o + 4] = z; data[o + 5] = size
        n++
    }

    /** Everything added since the last call, oldest first. */
    fun drain(): FloatArray {
        if (n == 0) return EMPTY
        val out = data.copyOf(n * STRIDE)
        n = 0
        return out
    }

    companion object {
        const val STRIDE = 6
        private val EMPTY = FloatArray(0)

        /** Actor [id] was hurt: it flashes. x and z point the way it is knocked; size 0..1 is how hard; y 0 keeps it still. */
        const val HURT = 1

        /** Item `s:<id>` was hit: it shakes by size 0..1. y 0 keeps it still. */
        const val HIT_SITE = 2

        /** The wall item on tile (x, z) was hit. y 0 keeps it still. */
        const val HIT_WALL = 3

        /** Something of size tiles fell at (x, z) and crumbles in dust. y 1 marks the main building, y -1 a wall tile. */
        const val RAZE = 4

        /** A fighter fell at (x, z): a small poof, as wide as size. */
        const val POOF = 5

        /** The camera shakes by size world units for y seconds. */
        const val SHAKE = 6
    }
}
