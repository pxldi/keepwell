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
data class Finds(val standing: List<Find> = emptyList(), val grown: LocalDate? = null, val cleared: Int = 0)

/**
 * Finds: on each kept day one wild thing grows into the village from the forest, a berry bush, a
 * fallen log, a mushroom ring, a mossy boulder or now and then a lost chest. A tap clears it and
 * its dew, gold, embers or iron go straight to the store as far as it has room ([Piles.refund]),
 * since the tap was already the collect. The first time
 * the village has finds, [SEED] grow at once, so an owner who updates sees them straight away.
 *
 * Finds never take a tile from anything else: [Village.fits] does not count them, so every
 * placement and the playthrough's layout stay as they were. Whatever is built or laid on one
 * clears it, and it pays as a tap would ([settle]). The playthrough never grows or clears one,
 * so the approved pacing does not move.
 */
object Wilds {
    /** Finds that grow the first time, at once. */
    const val SEED = 3

    /** The most finds that stand at once; none grows while this many wait to be cleared. */
    const val MAX = 5

    /** What a find pays at each Hearth level, as a multiple of its Spark amount, in tenths. */
    val SCALE = listOf(10, 15, 20, 30, 40)

    /** Finds keep this many tiles clear of buildings and building sites, so none stands at a door. */
    const val GAP = 1

    /** Finds grow in this many tiles along the fog edge, where the forest comes in, while there is room. */
    const val BAND = 3

    fun at(s: GameState, x: Int, z: Int): Find? = s.finds.standing.firstOrNull { it.x == x && it.z == z }

    /** What [kind] pays in the village [s]: its Spark amount scaled by the Hearth's level. */
    fun pays(s: GameState, kind: FindKind): Stock {
        val tenths = SCALE[(Village.hearth(s) - 1).coerceIn(0, SCALE.lastIndex)]
        return Res.entries.fold(Stock()) { a, r -> a + Stock.of(r, (kind.pays[r] * tenths + 5) / 10) }
    }

    /**
     * Grows the finds that are due on [day]: [SEED] the first time, then one on each kept day,
     * never past [MAX]. Nothing grows while the tour runs.
     */
    fun grow(s: GameState, day: LocalDate): GameState {
        if (s.tour != Tour.Done) return s
        val f = s.finds
        val count = when {
            f.grown == null -> SEED
            f.grown < day && day in s.activeDays -> 1
            else -> return s
        }
        val rnd = Random(day.toEpochDay() * 7919 + f.cleared * 31 + f.standing.size)
        var next = s
        repeat(minOf(count, MAX - f.standing.size)) {
            val (x, z) = spot(next, rnd) ?: return@repeat
            val find = Find(pick(rnd), x, z, day)
            next = next.copy(finds = next.finds.copy(standing = next.finds.standing + find))
        }
        return next.copy(finds = next.finds.copy(grown = day))
    }

    private fun pick(rnd: Random): FindKind {
        var n = rnd.nextInt(FindKind.entries.sumOf { it.weight })
        for (k in FindKind.entries) {
            n -= k.weight
            if (n < 0) return k
        }
        return FindKind.entries.first()
    }

    /** A free tile for a new find, by preference in the band along the fog edge, or null when none is left. */
    fun spot(s: GameState, rnd: Random): Pair<Int, Int>? {
        val lo = Village.openStart(Village.hearth(s))
        val hi = Village.openEnd(Village.hearth(s))
        val free = (lo until hi).flatMap { x -> (lo until hi).map { z -> x to z } }.filter { (x, z) -> free(s, x, z) }
        if (free.isEmpty()) return null
        val edge = free.filter { (x, z) -> minOf(x - lo, z - lo, hi - 1 - x, hi - 1 - z) < BAND }
        val from = edge.ifEmpty { free }
        return from[rnd.nextInt(from.size)]
    }

    // Open, with nothing on it, no other find on it or next to it, and a tile of grass round any building.
    private fun free(s: GameState, x: Int, z: Int): Boolean {
        if (!Village.fits(s, 1, x, z)) return false
        if (s.finds.standing.any { kotlin.math.abs(it.x - x) <= 1 && kotlin.math.abs(it.z - z) <= 1 }) return false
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
     * Clears every find that something now stands on, or that lies under the fog, and brings in
     * what each pays. Called after every change, so building on a find never loses it.
     */
    fun settle(s: GameState): GameState {
        val covered = s.finds.standing.filter { !Village.fits(s, 1, it.x, it.z) }
        return covered.fold(s) { a, f -> clear(a, f.x, f.z) ?: a }
    }
}
