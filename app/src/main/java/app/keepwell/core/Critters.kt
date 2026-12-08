package app.keepwell.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** A kind of small animal in the village, with its model, how long one hop takes and how high it goes. */
enum class CritterKind(val model: String, val hop: Float, val height: Float, val hops: Int, val rest: Float) {
    Hare("critter_hare", 0.32f, 0.22f, 3, 4.5f),
    Robin("critter_robin", 0.14f, 0.07f, 4, 2.4f),
}

/**
 * One animal of the village: it hops between [spots], free tiles near its home, and rests at each.
 * [seed] staggers it against the others.
 */
data class Critter(val kind: CritterKind, val spots: List<Pair<Float, Float>>, val seed: Int)

/** Where an animal is at a moment: on the ground at ([x], [z]) and [y] up, facing [facing] (radians), pitched [tilt] degrees. */
data class CritterPose(val x: Float, val z: Float, val y: Float, val facing: Float, val tilt: Float, val visible: Boolean = true)

/**
 * The village's hares and robins. They are scenery and keep no state: a hare comes for each berry
 * bush and a robin for each fallen log and mushroom ring, besides one hare and two robins that
 * live along the fog edge anyway. They hop from free tile to free tile and rest between. A tap
 * makes one flee: a hare bounds off to the forest, a robin flies up and away, and each comes back
 * after a while.
 */
object Critters {
    /** The most animals at once, so a village full of finds does not turn into a farmyard. */
    const val MAX = 7

    /** Seconds a frightened animal stays away. */
    const val AWAY = 25f

    /** Seconds a flight or a run takes before the animal is out of sight. */
    const val FLEE = 1.6f

    /** The animals of the village [s], the same for the same village. */
    fun of(s: GameState): List<Critter> {
        val lo = Village.openStart(Village.hearth(s))
        val hi = Village.openEnd(Village.hearth(s))
        val rnd = Random(Village.hearth(s) * 131 + s.finds.standing.size * 17 + s.buildings.size)
        val homes = mutableListOf<Pair<CritterKind, Pair<Float, Float>>>()
        for (f in s.finds.standing) when (f.kind) {
            FindKind.Berries -> homes += CritterKind.Hare to (f.x + 0.5f to f.z + 0.5f)
            FindKind.Log, FindKind.Mushrooms -> homes += CritterKind.Robin to (f.x + 0.5f to f.z + 0.5f)
            else -> {}
        }
        val edge = (lo until hi).flatMap { x -> (lo until hi).map { z -> x to z } }
            .filter { (x, z) -> minOf(x - lo, z - lo, hi - 1 - x, hi - 1 - z) < 2 && Village.fits(s, 1, x, z) }
        for (k in listOf(CritterKind.Hare, CritterKind.Robin, CritterKind.Robin)) {
            if (edge.isEmpty()) break
            val (x, z) = edge[rnd.nextInt(edge.size)]
            homes += k to (x + 0.5f to z + 0.5f)
        }
        return homes.take(MAX).mapIndexed { i, (k, home) -> Critter(k, spots(s, home, rnd), i * 37 + 11) }
    }

    // Up to five free tiles within two of home, the home itself first, each a little off its middle.
    private fun spots(s: GameState, home: Pair<Float, Float>, rnd: Random): List<Pair<Float, Float>> {
        val near = (-2..2).flatMap { dx -> (-2..2).map { dz -> dx to dz } }.shuffled(rnd)
            .map { (dx, dz) -> (home.first + dx).toInt() to (home.second + dz).toInt() }
            .filter { (x, z) -> Village.fits(s, 1, x, z) && Wilds.at(s, x, z) == null }
            .take(4)
            .map { (x, z) -> x + 0.3f + rnd.nextFloat() * 0.4f to z + 0.3f + rnd.nextFloat() * 0.4f }
        // Beside its find, toward the camera, so the animal is seen at it.
        return listOf(home.first + 0.55f to home.second + 0.35f) + near
    }

    /**
     * Where [c] is at [t] seconds. [fled] is the second it was frightened, or null; it is gone from
     * [FLEE] after that until [AWAY] has passed, then hops on as before.
     */
    fun pose(c: Critter, t: Float, fled: Float? = null): CritterPose {
        val k = c.kind
        val move = k.hop * k.hops
        val cycle = k.rest + move
        val local = t + c.seed * 0.73f
        val n = (local / cycle).toInt()
        val into = local - n * cycle
        val a = c.spots[Math.floorMod(n * 3 + c.seed, c.spots.size)]
        val b = c.spots[Math.floorMod((n + 1) * 3 + c.seed, c.spots.size)]
        val base = if (into < k.rest) {
            // Resting: a hare's ears twitch as it nibbles, a robin pecks.
            val peck = when (k) {
                CritterKind.Robin -> if (sin(local * 5f) > 0.75f) 28f else 0f
                CritterKind.Hare -> if (sin(local * 1.7f) > 0.6f) 14f else 0f
            }
            val back = c.spots[Math.floorMod((n - 1) * 3 + c.seed, c.spots.size)]
            val facing = if (a == back) PI.toFloat() / 4 else atan2(a.first - back.first, a.second - back.second)
            CritterPose(a.first, a.second, 0f, facing, peck)
        } else {
            val f = (into - k.rest) / move
            val hop = (into - k.rest) / k.hop
            val arc = sin((hop - hop.toInt()) * PI.toFloat())
            CritterPose(
                a.first + (b.first - a.first) * f, a.second + (b.second - a.second) * f,
                k.height * arc, atan2(b.first - a.first, b.second - a.second), -12f * arc,
            )
        }
        if (fled == null || t < fled) return base
        val since = t - fled
        if (since >= AWAY) return base
        if (since >= FLEE) return base.copy(visible = false)
        return flee(c, base, since)
    }

    // Away from the camera and out: a hare in long bounds along the ground, a robin up into the sky.
    private fun flee(c: Critter, from: CritterPose, since: Float): CritterPose {
        val dx = -0.7f
        val dz = -0.7f
        val facing = atan2(dx, dz)
        return when (c.kind) {
            CritterKind.Hare -> {
                val bound = since / 0.28f
                val arc = sin((bound - bound.toInt()) * PI.toFloat())
                val d = since * 4.5f
                CritterPose(from.x + dx * d, from.z + dz * d, 0.35f * arc, facing, -18f * arc)
            }
            CritterKind.Robin -> {
                val d = since * 3.2f
                CritterPose(from.x + dx * d, from.z + dz * d, 0.2f + since * since * 2.2f, facing, -30f)
            }
        }
    }

    /** How near, in tiles, a tap on the ground has to land to an animal's feet to frighten it. */
    const val REACH = 0.45f

    /** The index in [spots] (x and z of each animal) of the animal a tap on the ground at ([gx], [gz]) lands on, or null. */
    fun pick(spots: FloatArray, count: Int, gx: Float, gz: Float): Int? {
        var best: Int? = null
        var nearest = REACH
        for (i in 0 until minOf(count, spots.size / 2)) {
            val x = spots[i * 2] - gx
            val z = spots[i * 2 + 1] - gz
            // The view ray climbs as it comes toward the camera, so a small animal's body sits a little up the ray.
            val up = ((x + z) / 2f).coerceIn(0f, 0.2f)
            val d = hypot(x - up, z - up)
            if (d < nearest && abs(x) < 2f) { nearest = d; best = i }
        }
        return best
    }
}
