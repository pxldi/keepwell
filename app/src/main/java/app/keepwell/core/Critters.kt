package app.keepwell.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * A kind of small animal in the village, with its model, how long one hop takes and how high it goes.
 * A [tame] one came with a gift ([Friend]): a tap makes it hop for joy where a wild one runs off.
 */
enum class CritterKind(val model: String, val hop: Float, val height: Float, val hops: Int, val rest: Float, val tame: Boolean = true) {
    Hare("critter_hare", 0.32f, 0.22f, 3, 4.5f, tame = false),
    Robin("critter_robin", 0.14f, 0.07f, 4, 2.4f, tame = false),
    Hedgehog("friend_hedgehog", 0.26f, 0.03f, 8, 5f),
    Squirrel("friend_squirrel", 0.2f, 0.16f, 5, 3f),
    Fox("friend_fox", 0.24f, 0.08f, 6, 5f),
    Duckling("friend_duckling", 0.2f, 0.04f, 8, 3f),
    Cat("friend_cat", 0.26f, 0.05f, 6, 9f),
    Owl("friend_owl", 0.45f, 0.4f, 3, 7f),
    Badger("friend_badger", 0.3f, 0.04f, 7, 5f),
    Lamb("friend_lamb", 0.3f, 0.18f, 4, 4f),
    Fawn("friend_fawn", 0.32f, 0.2f, 4, 5f),
    Bear("friend_bear", 0.34f, 0.07f, 6, 6f),
}

/**
 * One animal of the village: it hops between [spots], free tiles near its home, and rests at each.
 * [seed] staggers it against the others.
 */
data class Critter(val kind: CritterKind, val spots: List<Pair<Float, Float>>, val seed: Int)

/** Where an animal is at a moment: on the ground at ([x], [z]) and [y] up, facing [facing] (radians), pitched [tilt] degrees. */
data class CritterPose(val x: Float, val z: Float, val y: Float, val facing: Float, val tilt: Float, val visible: Boolean = true)

/**
 * The village's animals. The hares and robins are scenery and keep no state: a hare comes for each berry
 * bush and a robin for each fallen log and mushroom ring, besides one hare and two robins that
 * live about the Hearth anyway. The tame ones came with gifts and live near the Hearth too
 * ([GiftRules.friends]). All of them hop from free tile to free tile and rest between. A tap
 * makes a wild one flee: a hare bounds off to the forest, a robin flies up and away, and each comes back
 * after a while. A tame one hops on the spot and stays.
 */
object Critters {
    /** The most wild animals at once, so a village full of finds does not turn into a farmyard. */
    const val WILD = 7

    /** The most animals there can be, the tame ones included. */
    val MAX = WILD + Friend.entries.size

    /** The animals without a find live on one of this many open tiles nearest the Hearth, in view. */
    private const val AROUND = 30

    /** Seconds a frightened animal stays away. */
    const val AWAY = 25f

    /** Seconds a flight or a run takes before the animal is out of sight. */
    const val FLEE = 1.6f

    /** Seconds a tame animal hops for joy after a tap. */
    const val JOY = 1.35f

    /** Seconds after a tap until [k] can be tapped again. */
    fun busy(k: CritterKind): Float = if (k.tame) JOY else AWAY

    /** The animals of the village [s], the same for the same village. */
    fun of(s: GameState): List<Critter> {
        // Seeded without the finds, so clearing one leaves the other animals where they were.
        val rnd = Random(Village.hearth(s) * 131 + s.buildings.size)
        val homes = mutableListOf<Pair<CritterKind, Pair<Float, Float>>>()
        for (f in s.finds.standing) when (f.kind) {
            FindKind.Berries -> homes += CritterKind.Hare to (f.x + 0.5f to f.z + 0.5f)
            FindKind.Log, FindKind.Mushrooms -> homes += CritterKind.Robin to (f.x + 0.5f to f.z + 0.5f)
            else -> {}
        }
        val open = Wilds.nearest(s, AROUND) { x, z -> Village.fits(s, 1, x, z) && Wilds.at(s, x, z) == null }
        for (k in listOf(CritterKind.Hare, CritterKind.Robin, CritterKind.Robin)) {
            if (open.isEmpty()) break
            val (x, z) = open[rnd.nextInt(open.size)]
            homes += k to (x + 0.5f to z + 0.5f)
        }
        val wild = homes.take(WILD).map { (k, home) ->
            val seed = (home.first * 7f + home.second * 13f).toInt()
            Critter(k, spots(s, home, Random(seed)), seed)
        }
        // Each tame one has a seed of its own, so a new arrival moves nobody who was here before.
        val tame = if (open.isEmpty()) emptyList() else GiftRules.friends(s).map { f ->
            val own = Random(f.at * 977 + Village.hearth(s) * 131 + s.buildings.size)
            val (x, z) = open[own.nextInt(open.size)]
            val seed = f.at * 5 + 3
            Critter(f.critter, spots(s, x + 0.5f to z + 0.5f, Random(seed)), seed)
        }
        return wild + tame
    }

    // Up to five free tiles within two of home, the home itself first, each a little off its middle.
    private fun spots(s: GameState, home: Pair<Float, Float>, rnd: Random): List<Pair<Float, Float>> {
        val near = (-2..2).flatMap { dx -> (-2..2).map { dz -> dx to dz } }.shuffled(rnd)
            .map { (dx, dz) -> (home.first + dx).toInt() to (home.second + dz).toInt() }
            .filter { (x, z) -> Village.fits(s, 1, x, z) && Wilds.at(s, x, z) == null }
            .take(4)
            .map { (x, z) -> x + 0.3f + rnd.nextFloat() * 0.4f to z + 0.3f + rnd.nextFloat() * 0.4f }
        // Beside its find, toward the camera and still on its tile, so the animal is seen at it.
        return listOf(home.first + 0.38f to home.second + 0.3f) + near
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
                else -> if (sin(local * 1.1f) > 0.8f) 8f else 0f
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
        if (k.tame) return if (since >= JOY) base else joy(base, since)
        if (since >= AWAY) return base
        if (since >= FLEE) return base.copy(visible = false)
        return flee(c, base, since)
    }

    // Three hops on the spot, turned to the camera.
    private fun joy(from: CritterPose, since: Float): CritterPose {
        val hop = since / (JOY / 3f)
        val arc = sin((hop - hop.toInt()) * PI.toFloat())
        return from.copy(y = 0.28f * arc, facing = PI.toFloat() / 4, tilt = -8f * arc)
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
            else -> {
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
