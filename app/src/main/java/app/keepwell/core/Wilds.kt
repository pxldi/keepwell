@file:UseSerializers(DaySerializer::class)

package app.keepwell.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate
import kotlin.random.Random

/**
 * A kind of find: something wild that grows into the village from the forest. [pays] is what one
 * gives at Spark when the owner clears it; [weight] is how often it grows against the others.
 * The names are part of the save format.
 */
@Serializable
enum class FindKind(val label: String, val model: String, val pays: Stock, val weight: Int) {
    Berries("Berry bush", "find_berries", Stock(food = 15), 30),
    Log("Fallen log", "find_log", Stock(timber = 15), 30),
    Mushrooms("Mushroom ring", "find_mushrooms", Stock(embers = 4), 18),
    Boulder("Mossy boulder", "find_boulder", Stock(iron = 3), 14),
    Chest("Lost chest", "find_chest", Stock(food = 25, timber = 25, embers = 5), 8),
}

/** One find on tile ([x], [z]), grown on [day]. */
@Serializable
data class Find(val kind: FindKind, val x: Int, val z: Int, val day: LocalDate)

/**
 * The finds standing in the village, the last day one grew ([grown], null before the first ever
 * grew) and how many the owner has cleared.
 */
@Serializable
data class Finds(
    val standing: List<Find> = emptyList(),
    val grown: LocalDate? = null,
    val cleared: Int = 0,
    /** How many grew on [grown], the seeds left out. */
    val today: Int = 0,
)

/**
 * Finds: with each habit kept a wild thing grows into the village near the Hearth, at most
 * [PER_DAY] a day, a berry bush, a fallen log, a mushroom ring, a mossy boulder or now and then a
 * lost chest. So a keep shows in the village at once. A tap clears it and
 * its dew, gold, embers or iron go straight to the store as far as it has room ([Piles.refund]),
 * since the tap was already the collect. The first time
 * the village has finds, [SEED] grow at once, so an owner who updates sees them straight away.
 *
 * Finds never take a tile from anything else: [Village.fits] does not count them, so every
 * placement and the playthrough's layout stay as they were. Whatever is built or laid on one, or
 * built in front of it, clears it, and it pays as a tap would ([settle]). The playthrough never grows or clears one,
 * so the approved pacing does not move.
 */
object Wilds {
    /** Finds that grow the first time, at once. */
    const val SEED = 3

    /** The most finds that stand at once; none grows while this many wait to be cleared. */
    const val MAX = 6

    /** The most finds a day brings, so many small habits never pay more than a few real ones. */
    const val PER_DAY = 3

    /** What a find pays at each Hearth level, as a multiple of its Spark amount, in tenths. */
    val SCALE = listOf(10, 15, 20, 30, 40)

    /**
     * Finds keep this many tiles clear of buildings and building sites where they can, so none
     * stands at a door. In a village built close this would leave only the far edge, so a tile
     * next to a building counts as [CROWDED] tiles further off.
     */
    const val GAP = 1
    const val CROWDED = 4f

    /**
     * A find grows on one of this many free tiles nearest the Hearth, so the owner sees it where the
     * camera rests. Along the fog edge of a grown village it would stand off screen.
     */
    const val NEAR = 12

    fun at(s: GameState, x: Int, z: Int): Find? = s.finds.standing.firstOrNull { it.x == x && it.z == z }

    /** What [kind] pays in the village [s]: its Spark amount scaled by the Hearth's level. */
    fun pays(s: GameState, kind: FindKind): Stock {
        val tenths = SCALE[(Village.hearth(s) - 1).coerceIn(0, SCALE.lastIndex)]
        return Res.entries.fold(Stock()) { a, r -> a + Stock.of(r, (kind.pays[r] * tenths + 5) / 10) }
    }

    /**
     * Grows the finds that are due on [day]: [SEED] the first time, then one for each habit kept
     * that day up to [PER_DAY], never past [MAX]. A day kept with a focus session alone brings one.
     * A find the full village has no room for is not made up later. Nothing grows while the tour runs.
     */
    fun grow(s: GameState, day: LocalDate): GameState {
        if (s.tour != Tour.Done) return s
        val f = s.finds
        val earned = if (day !in s.activeDays) 0 else s.habits.count { day in it.doneOn }.coerceIn(1, PER_DAY)
        val before = if (f.grown == day) f.today else 0
        val count = when {
            f.grown == null -> SEED
            f.grown <= day && earned > before -> earned - before
            else -> return s
        }
        val rnd = Random(day.toEpochDay() * 7919 + f.cleared * 31 + f.standing.size)
        var next = s
        repeat(minOf(count, MAX - f.standing.size)) {
            val (x, z) = spot(next, rnd) ?: return@repeat
            val find = Find(pick(rnd), x, z, day)
            next = next.copy(finds = next.finds.copy(standing = next.finds.standing + find))
        }
        return next.copy(finds = next.finds.copy(grown = day, today = earned))
    }

    private fun pick(rnd: Random): FindKind {
        var n = rnd.nextInt(FindKind.entries.sumOf { it.weight })
        for (k in FindKind.entries) {
            n -= k.weight
            if (n < 0) return k
        }
        return FindKind.entries.first()
    }

    /** A free tile for a new find, one of the [NEAR] nearest the Hearth, or null when none is left. */
    fun spot(s: GameState, rnd: Random): Pair<Int, Int>? {
        val from = nearest(s, NEAR, { x, z -> if (roomy(s, x, z)) 0f else CROWDED }) { x, z -> free(s, x, z) }
        return if (from.isEmpty()) null else from[rnd.nextInt(from.size)]
    }

    /**
     * Up to [count] open tiles that pass [ok], nearest the Hearth's middle on screen first, plus
     * [extra] tiles for each. The camera looks along the diagonal and the screen is tall, so a
     * tile up or down the screen counts a third as far as one to the side.
     */
    fun nearest(s: GameState, count: Int, extra: (Int, Int) -> Float = { _, _ -> 0f }, ok: (Int, Int) -> Boolean): List<Pair<Int, Int>> {
        val lo = Village.openStart(Village.hearth(s))
        val hi = Village.openEnd(Village.hearth(s))
        val hall = s.buildings.firstOrNull { it.kind == Kind.Hall }
        val cx = hall?.let { it.x + it.kind.size / 2f } ?: ((lo + hi) / 2f)
        val cz = hall?.let { it.z + it.kind.size / 2f } ?: ((lo + hi) / 2f)
        return (lo until hi).flatMap { x -> (lo until hi).map { z -> x to z } }
            .filter { (x, z) -> ok(x, z) }
            .sortedBy { (x, z) ->
                val across = (x + 0.5f - cx) - (z + 0.5f - cz)
                val down = (x + 0.5f - cx) + (z + 0.5f - cz)
                kotlin.math.hypot(across, down / 3f) + extra(x, z)
            }
            .take(count)
    }

    // Open, in sight, with nothing on it and no other find on it or next to it.
    private fun free(s: GameState, x: Int, z: Int): Boolean =
        Village.fits(s, 1, x, z) && !hidden(s, x, z) &&
            s.finds.standing.none { kotlin.math.abs(it.x - x) <= 1 && kotlin.math.abs(it.z - z) <= 1 }

    // The camera looks from +x and +z, so a building on one of these tiles stands between it and
    // the find. A tap there would open the building, so the find could never be cleared.
    private val FRONT = listOf(1 to 0, 0 to 1, 1 to 1, 2 to 1, 1 to 2, 2 to 2)

    /** True when a building or a building site stands in front of tile ([x], [z]) as the camera sees it. */
    fun hidden(s: GameState, x: Int, z: Int): Boolean = FRONT.any { (dx, dz) ->
        val tx = x + dx
        val tz = z + dz
        s.buildings.any { tx >= it.x && tx < it.x + it.kind.size && tz >= it.z && tz < it.z + it.kind.size } ||
            s.sites.any { tx >= it.x && tx < it.x + it.kind.size && tz >= it.z && tz < it.z + it.kind.size }
    }

    // A tile of grass between it and any building or site.
    private fun roomy(s: GameState, x: Int, z: Int): Boolean {
        fun near(bx: Int, bz: Int, size: Int) = x >= bx - GAP && x < bx + size + GAP && z >= bz - GAP && z < bz + size + GAP
        return s.buildings.none { near(it.x, it.z, it.kind.size) } && s.sites.none { near(it.x, it.z, it.kind.size) }
    }

    /** Clears the find on ([x], [z]) and brings in what it pays, or null when none stands there. */
    fun clear(s: GameState, x: Int, z: Int): GameState? {
        val find = at(s, x, z) ?: return null
        val left = s.copy(finds = s.finds.copy(standing = s.finds.standing - find, cleared = s.finds.cleared + 1))
        return Piles.refund(left, pays(s, find.kind))
    }

    /**
     * Clears every find that something now stands on or in front of, or that lies under the fog,
     * and brings in what each pays. Called after every change, so building on a find or hiding
     * it never loses it.
     */
    fun settle(s: GameState): GameState {
        val covered = s.finds.standing.filter { !Village.fits(s, 1, it.x, it.z) || hidden(s, it.x, it.z) }
        return covered.fold(s) { a, f -> clear(a, f.x, f.z) ?: a }
    }
}
