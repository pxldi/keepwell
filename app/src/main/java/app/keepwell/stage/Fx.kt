package app.keepwell.stage

/**
 * Moments the Godot scene plays once (godot/fx.gd, godot/battle.gd): a hurt flash, a building
 * shaking under a blow, a collapse in dust, a poof where a fighter falls, a camera shake, a shot in
 * flight, a tower turning to its target, a blow landing, a trap going off. A screen adds them as
 * they happen and IsoStage hands them to [Feed] once a frame, so each one plays once.
 * The village's sparks and dust ([BURST]) go the same way.
 * Each takes [STRIDE] floats: kind, id, x, y, z, size, u, v, w, t. What they mean is per kind.
 */
class Fx {
    private var data = FloatArray(8 * STRIDE)
    private var n = 0

    fun add(kind: Int, id: Int = 0, x: Float = 0f, y: Float = 0f, z: Float = 0f, size: Float = 0f, u: Float = 0f, v: Float = 0f, w: Float = 0f, t: Float = 0f) {
        if ((n + 1) * STRIDE > data.size) data = data.copyOf(data.size * 2)
        val o = n * STRIDE
        data[o] = kind.toFloat(); data[o + 1] = id.toFloat(); data[o + 2] = x; data[o + 3] = y; data[o + 4] = z; data[o + 5] = size
        data[o + 6] = u; data[o + 7] = v; data[o + 8] = w; data[o + 9] = t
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
        const val STRIDE = 10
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

        /**
         * A shot leaves shooter id (structure `s:<id>` for a tower, else actor id) from (x, z) for
         * (u, v), aimed at actor t (-1 for none), and lands w seconds later on screen. size is the
         * kind of shot ([ShotKind]); y 0 keeps the camera still when a shell lands.
         */
        const val SHOT = 7

        /** Tower `s:<id>` turns to follow actor size (-1: nobody in reach, it looks round). */
        const val AIM = 8

        /**
         * Fighter id's blow lands at (x, z), as hard as size 0..1. u is 1 for the Keeper's staff. y 0
         * keeps the camera still.
         */
        const val STRIKE = 9

        /** Trap `trap:<id>` went off at (x, z), as wide as size. u is 1 for a fire jar. y 0 keeps the camera still. */
        const val TRAP = 10

        /**
         * A ring spreads over the ground at (x, y, z) from radius u to size in t seconds and fades.
         * v is how solid its inside starts, w its colour ([rgb]). id 1 lifts it as it spreads.
         */
        const val RING = 11

        /**
         * Sparks fly from (x, y, z) up to size pixels on screen, over t seconds. id is the style
         * ([Motes]) times 100 plus how many; u, v and w are their colours ([rgb]).
         */
        const val BURST = 12

        /** [argb]'s red, green and blue as one float, which holds 24 bits exactly. */
        fun rgb(argb: Int): Float = (argb and 0xFFFFFF).toFloat()
    }
}

/** The kinds of shot [Fx.SHOT] draws, by what looses them. */
object ShotKind {
    const val TOWER_ARROW = 1
    const val SHELL = 2
    const val BOLT = 3
    const val ARROW = 4
    const val STONE = 5
    const val WEB = 6
    const val BOULDER = 7
}

/** How the sparks of an [Fx.BURST] fly, as the kit's bursts of the same names (ui/kit/KwCelebrate.kt). */
object Motes {
    const val SPARKS = 0
    const val PETALS = 1
    const val DUST = 2
}
