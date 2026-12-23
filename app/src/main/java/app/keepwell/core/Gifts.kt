@file:UseSerializers(DaySerializer::class)

package app.keepwell.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate

/**
 * An animal that moves into the village with gift number [at] and stays for good. [line] is what its
 * card says. Nothing about it is saved: who lives in the village follows from how many gifts are open.
 */
enum class Friend(val label: String, val at: Int, val critter: CritterKind, val line: String) {
    Hedgehog("Hedgehog", 1, CritterKind.Hedgehog, "Found a warm spot by the Hearth and unpacked."),
    Squirrel("Squirrel", 3, CritterKind.Squirrel, "Carries one acorn and shows it to everyone."),
    Fox("Fox", 6, CritterKind.Fox, "Walks the village once each evening."),
    Duckling("Duckling", 10, CritterKind.Duckling, "Follows the first person it sees in the morning."),
    Cat("Cat", 15, CritterKind.Cat, "Sleeps where the sun is."),
    Owl("Owl", 21, CritterKind.Owl, "Stays up late, so nobody else has to."),
    Badger("Badger", 28, CritterKind.Badger, "Sweeps the paths and says little."),
    Lamb("Lamb", 36, CritterKind.Lamb, "Very soft and well aware of it."),
    Fawn("Fawn", 45, CritterKind.Fawn, "Took a while to come out of the woods."),
    Bear("Bear cub", 60, CritterKind.Bear, "Came for the honey and stayed for the people."),
}

/**
 * The gifts of full days: how many were [won] and how many of them are [opened], and the last full
 * day that brought one. Neither number ever goes down.
 */
@Serializable
data class Gifts(val won: Int = 0, val opened: Int = 0, val last: LocalDate? = null) {
    val waiting: Int get() = (won - opened).coerceAtLeast(0)
}

/** What gift [number] held: the [stock], and the animal that moved in with it, if one did. */
data class Present(val number: Int, val stock: Stock, val friend: Friend?)

/**
 * A full day, one on which every daily habit was kept ([Keeper.steady]), brings a gift to open. The
 * very first habit ever kept brings one too, so a new village meets its first animal in its first
 * minute. Each gift holds something for the store, and some bring an animal that moves in.
 *
 * Whoever comes back after [RETURN] days or more gets one for the first habit kept ([returning]).
 *
 * Gifts count full days and not days in a row. A missed day delays the next one and takes nothing
 * away, and a gift waits until it is opened. The playthrough never opens one, so the approved
 * pacing does not move.
 */
object GiftRules {
    /** Every gift with a number that this divides is a big one and holds twice as much. */
    const val BIG = 7

    /** After this many days without a keep the first habit kept brings a gift by itself. */
    const val RETURN = 4L

    /** What the gifts hold at Spark, in turn. The Hearth's level scales it as it does finds ([Wilds.SCALE]). */
    val HOLDS = listOf(
        // The first gift comes while a new store is nearly full of dew and gold.
        Stock(embers = 6),
        Stock(food = 25, timber = 25),
        Stock(food = 40),
        Stock(timber = 40),
        Stock(food = 15, timber = 15, embers = 3),
    )

    /** True on [day] when the owner is back after [RETURN] days or more and has kept nothing yet. */
    fun returning(s: GameState, day: LocalDate): Boolean =
        s.gifts.won > 0 && s.habits.none { day in it.doneOn } && back(s, day)

    private fun back(s: GameState, day: LocalDate): Boolean =
        s.activeDays.filter { it.isBefore(day) }.maxOrNull()?.let { !it.isAfter(day.minusDays(RETURN)) } ?: false

    /** After a habit was kept on [day]: a gift comes for the first keep ever, for the first after a long break, and for each day that is full. */
    fun kept(s: GameState, day: LocalDate): GameState {
        val g = s.gifts
        val full = Keeper.steady(s, day)
        return when {
            g.won == 0 -> s.copy(gifts = Gifts(won = 1, last = if (full) day else null))
            back(s, day) && s.habits.count { day in it.doneOn } == 1 -> s.copy(gifts = g.copy(won = g.won + 1, last = if (full) day else g.last))
            full && g.last != day && (g.last == null || g.last.isBefore(day)) -> s.copy(gifts = g.copy(won = g.won + 1, last = day))
            else -> s
        }
    }

    fun big(number: Int): Boolean = number % BIG == 0

    /** What gift [number] holds for the store in the village [s]. */
    fun holds(s: GameState, number: Int): Stock {
        val tenths = Wilds.SCALE[(Village.hearth(s) - 1).coerceIn(0, Wilds.SCALE.lastIndex)] * if (big(number)) 2 else 1
        val base = HOLDS[(number - 1).mod(HOLDS.size)]
        return Res.entries.fold(Stock()) { a, r -> a + Stock.of(r, (base[r] * tenths + 5) / 10) }
    }

    /** Opens the oldest waiting gift: its stock goes to the store, and what does not fit waits in the piles. Null when none waits. */
    fun open(s: GameState): Pair<GameState, Present>? {
        if (s.gifts.waiting == 0) return null
        val n = s.gifts.opened + 1
        val present = Present(n, holds(s, n), Friend.entries.firstOrNull { it.at == n })
        return Piles.refund(s.copy(gifts = s.gifts.copy(opened = n)), present.stock) to present
    }

    /** The animals that live in the village [s], in the order they came. */
    fun friends(s: GameState): List<Friend> = Friend.entries.filter { it.at <= s.gifts.opened }

    /** The animal that comes next, or null once all of them live here. */
    fun next(s: GameState): Friend? = Friend.entries.firstOrNull { it.at > s.gifts.opened }

    /** Gifts still to open until [next] comes, 0 when nobody is left to come. */
    fun toNext(s: GameState): Int = next(s)?.let { it.at - s.gifts.opened } ?: 0

    /** How far the village is from the last animal that came to the next one, from 0 to 1. */
    fun progress(s: GameState): Float {
        val to = next(s) ?: return 1f
        val from = friends(s).lastOrNull()?.at ?: 0
        return (s.gifts.opened - from).toFloat() / (to.at - from)
    }
}
