package app.keepwell.core

import kotlin.math.atan2
import kotlin.math.hypot

/**
 * The patrol post's troops: a clay brute who fights up close and a wicker archer who shoots from
 * range. They are the building's own, so the camps lose nothing to them: how many there are and
 * how strong both come from the post's level ([Level.patrol]), never from the forge, so research
 * for the camps does not make them stronger. Nothing about them is saved, so a troop that falls in
 * a defence is back for the next one, held or lost. In the village they walk a round on the free
 * tiles next to the post; in a defence they start from the same round and fight raiders that come
 * near it ([Battle]).
 */
object Patrol {
    /** The troops of a patrol in turn: walker i is TROOPS[i % 2]. */
    val TROOPS = listOf(Troop.Warden, Troop.Archer)

    fun troop(i: Int): Troop = TROOPS[i % TROOPS.size]

    /** Tiles a second on the round: an amble, slower than a march into battle. */
    const val SPEED = 0.55f

    /** A walk through tile centres. A [loop] closes on its first point; otherwise it is walked there and back. */
    data class Route(val points: List<Pair<Float, Float>>, val loop: Boolean) {
        /** Length of one pass, in tiles: once round a loop, or from end to end. */
        val length: Float = points.zipWithNext { a, b -> hypot(b.first - a.first, b.second - a.second) }.sum() +
            if (loop && points.size > 1) hypot(points.first().first - points.last().first, points.first().second - points.last().second) else 0f
    }

    /** One troop on its round: walker [i] of [n] on [route], a [troop]. */
    data class Walker(val post: Int, val route: Route, val i: Int, val n: Int) {
        val troop: Troop get() = troop(i)
    }

    /** The tiles that touch [b]'s footprint, corners included, clockwise from the corner before ([Building.x], [Building.z]). */
    fun ring(b: Building): List<Pair<Int, Int>> {
        val lo = -1
        val hi = b.kind.size
        val out = mutableListOf<Pair<Int, Int>>()
        for (dx in lo until hi) out += b.x + dx to b.z + lo
        for (dz in lo until hi) out += b.x + hi to b.z + dz
        for (dx in hi downTo lo + 1) out += b.x + dx to b.z + hi
        for (dz in hi downTo lo + 1) out += b.x + lo to b.z + dz
        return out
    }

    /**
     * The round for [b]'s patrol: every ring tile when all are free, else the longest stretch of free
     * ones, walked there and back. A post hemmed in on every side keeps its troops at its front corner.
     */
    fun route(s: GameState, b: Building): Route {
        val ring = ring(b)
        val free = ring.map { (x, z) -> Village.fits(s, 1, x, z, traps = false) }
        fun centre(t: Pair<Int, Int>) = t.first + 0.5f to t.second + 0.5f
        if (free.all { it }) return Route(ring.map(::centre), loop = true)
        // Start the count just after a blocked tile, so a stretch that wraps round the start stays whole.
        val start = (free.indexOfFirst { !it } + 1) % ring.size
        var best = emptyList<Pair<Int, Int>>()
        var run = mutableListOf<Pair<Int, Int>>()
        for (k in ring.indices) {
            val i = (start + k) % ring.size
            if (free[i]) run += ring[i] else run = mutableListOf()
            if (run.size > best.size) best = run.toList()
        }
        if (best.isEmpty()) return Route(listOf(b.x + b.kind.size - 0.25f to b.z + b.kind.size - 0.25f), loop = false)
        return Route(best.map(::centre), loop = false)
    }

    /** The troops of every patrol post that stands, but none for the post [skip], which is being moved. */
    fun walkers(s: GameState, skip: Int? = null): List<Walker> = s.buildings
        .filter { it.kind == Kind.PatrolPost && it.id != skip }
        .flatMap { b ->
            val r = route(s, b)
            val n = b.spec.patrol
            List(n) { Walker(b.id, r, it, n) }
        }

    /** Where walker [i] of [n] on [route] is at [t] seconds; the walkers keep evenly apart. */
    fun pose(route: Route, i: Int, n: Int, t: Float): Camps.Pose {
        val pts = route.points
        val walked = t * SPEED
        if (pts.size < 2 || route.length <= 0f) {
            val (x, z) = pts.first()
            // Standing, the troops face the camera's way in a short row across it.
            val o = (i - (n - 1) / 2f) * 0.3f
            return Camps.Pose(x + o, z - o, FRONT, false, 0f)
        }
        val len = route.length
        val cycle = if (route.loop) len else 2 * len
        val u = ((walked + i * cycle / n.coerceAtLeast(1)) % cycle + cycle) % cycle
        val back = !route.loop && u > len
        val d = if (back) cycle - u else u
        val path = if (route.loop) pts + pts.first() else pts
        var left = d
        for (k in 0 until path.size - 1) {
            val (ax, az) = path[k]
            val (bx, bz) = path[k + 1]
            val seg = hypot(bx - ax, bz - az)
            if (left <= seg || k == path.size - 2) {
                val f = if (seg <= 0f) 0f else (left / seg).coerceIn(0f, 1f)
                val facing = if (back) atan2(ax - bx, az - bz) else atan2(bx - ax, bz - az)
                return Camps.Pose(ax + (bx - ax) * f, az + (bz - az) * f, facing, true, walked + i * 1.7f)
            }
            left -= seg
        }
        val (x, z) = path.last()
        return Camps.Pose(x, z, FRONT, false, walked)
    }

    /** Where [w] is at [t] seconds. */
    fun pose(w: Walker, t: Float): Camps.Pose = pose(w.route, w.i, w.n, t)

    /**
     * The troops in a defence, where their round has them as it starts. They fight at the post's
     * level, and the training yard makes them tougher as it does every troop. At the forge's level
     * three brutes at Flame held 95 defences in 100 where the village alone held 70, so the post
     * keeps its own, lower level (PatrolTest).
     */
    fun posts(s: GameState): List<Post> {
        val levels = s.buildings.associate { it.id to it.level }
        return walkers(s).map { w ->
            val p = pose(w, 0f)
            Post(w.troop.unit, p.x, p.z, levels[w.post] ?: 1, w.troop)
        }
    }

    /** Facing +x and +z, towards the camera. */
    private const val FRONT = 0.7854f
}
