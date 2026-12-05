@file:UseSerializers(DaySerializer::class)

package app.keepwell.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate
import java.time.LocalTime

/** What the trader sold on [day]. Only the last day anyone traded is kept, so the save stays small. */
@Serializable
data class Trade(val day: LocalDate? = null, val embers: Int = 0, val offer: Boolean = false)

/**
 * The trader's offer besides embers. One a day, by date, so every owner sees the same rotation and a
 * test can name the day. Not saved by name: only whether today's was bought.
 */
enum class Offer(val label: String, val blurb: String, val cost: Stock) {
    Brute("A clay brute", "One clay brute, ready in camp", Stock(food = 4)),
    BuildersHour("A builder's hour", "The site nearest to done moves an hour on", Stock(food = 20, timber = 10)),
    Iron("A sack of iron", "5 iron", Stock(stone = 40)),
    Books("Old books", "20 lore", Stock(timber = 30)),
}

/**
 * The trader's cart stands by the Hearth while a timed habit's window is open, and a little after so
 * a tick in the last minute still gets its trade. He sells embers, found nowhere else, but only to an
 * owner who kept a timed habit in its window that day: opening the app in the window is not enough.
 */
object Trader {
    const val MODEL = "trader_cart"

    /** Minutes the cart stays after a window closes. */
    const val STAYS = 20

    /** Embers on sale for each timed habit kept in its window that day. */
    const val EMBERS_PER_HABIT = 3

    /** An ember costs this much food, or [EMBER_WORK] instead: the owner picks. Both provisional. */
    val EMBER_PRICE = Stock(food = 5)

    /** The price in work, the builders' pay, for an owner who focuses more than they farm. */
    val EMBER_WORK = Stock(work = 3)

    val EMBER_PRICES = listOf(EMBER_PRICE, EMBER_WORK)

    private fun minute(t: LocalTime) = t.hour * 60 + t.minute

    /** True when the cart stands in the village at [at]. Counted in minutes of the day, so a late window does not wrap. */
    fun here(s: GameState, at: LocalTime): Boolean = s.habits.any { h ->
        val w = h.window ?: return@any false
        minute(at) in minute(w.opens)..minute(w.closes) + STAYS
    }

    /** What was sold on [day] so far. */
    fun sold(s: GameState, day: LocalDate): Trade = if (s.trade.day == day) s.trade else Trade(day)

    /** Embers the trader brought for [day]: a few for each timed habit kept. */
    fun embersFor(s: GameState, day: LocalDate): Int = EMBERS_PER_HABIT * s.habits.count { it.window != null && day in it.doneOn }

    fun embersLeft(s: GameState, day: LocalDate): Int = (embersFor(s, day) - sold(s, day).embers).coerceAtLeast(0)

    fun offer(day: LocalDate): Offer = Offer.entries[Math.floorMod(day.toEpochDay(), Offer.entries.size.toLong()).toInt()]

    /** Why no ember can be bought now at [price], or null. */
    fun blockedEmbers(s: GameState, day: LocalDate, at: LocalTime, price: Stock = EMBER_PRICE): String? {
        val open = s.habits.firstOrNull { it.window != null && day !in it.doneOn && it.window.contains(at) }
        return when {
            !here(s, at) -> "The trader has moved on. He comes with your timed habits."
            embersFor(s, day) == 0 -> if (open != null) "Keep ${open.name} and he sells you embers" else "He sells embers to those who keep a timed habit"
            embersLeft(s, day) == 0 -> if (open != null) "Keep ${open.name} for more embers" else "No more embers today"
            price !in EMBER_PRICES -> "He does not sell at that price"
            !s.store.covers(price) -> "Not enough ${if (price.work > 0) "work" else "food"} for an ember"
            else -> null
        }
    }

    /** Buys up to [n] embers at [price], as many as are left and affordable. Null when none can be bought. */
    fun buyEmbers(s: GameState, day: LocalDate, at: LocalTime, n: Int = 1, price: Stock = EMBER_PRICE): GameState? {
        if (blockedEmbers(s, day, at, price) != null) return null
        var count = 0
        while (count < minOf(n, embersLeft(s, day)) && s.store.covers(price * (count + 1))) count++
        val t = sold(s, day)
        return s.copy(store = s.store - price * count + Stock(embers = count), trade = t.copy(embers = t.embers + count))
    }

    /** Why today's offer cannot be bought now, or null. */
    fun blockedOffer(s: GameState, day: LocalDate, at: LocalTime): String? {
        val o = offer(day)
        return when {
            !here(s, at) -> "The trader has moved on. He comes with your timed habits."
            sold(s, day).offer -> "Sold. Another offer tomorrow."
            o == Offer.Brute && Village.used(s) + Troop.Warden.space > Village.space(s) -> "No room in camp"
            o == Offer.BuildersHour && s.sites.isEmpty() -> "Nothing is being built"
            !s.store.covers(o.cost) -> "Not enough for ${o.label.lowercase()}"
            else -> null
        }
    }

    /** Buys today's offer. [now] is epoch milliseconds, so a builder's hour counts from the builders' real progress. */
    fun buyOffer(s: GameState, day: LocalDate, at: LocalTime, now: Long): GameState? {
        if (blockedOffer(s, day, at) != null) return null
        val o = offer(day)
        val paid = s.copy(store = s.store - o.cost, trade = sold(s, day).copy(offer = true))
        return when (o) {
            Offer.Brute -> paid.copy(army = paid.army + (Troop.Warden to (paid.army[Troop.Warden] ?: 0) + 1))
            Offer.Iron -> paid.copy(store = paid.store + Stock(iron = 5))
            Offer.Books -> paid.copy(store = paid.store + Stock(lore = 20))
            Offer.BuildersHour -> Actions.hurry(Actions.advance(paid, now), HOUR)
        }
    }

    private const val HOUR = 3_600_000L

    /**
     * Where the cart stands while it is here: on the first free tile at a corner of the Hearth, front
     * corners first, off the paths so it does not block the way in.
     */
    fun prop(s: GameState, at: LocalTime): Prop? {
        if (!here(s, at)) return null
        val hall = s.buildings.firstOrNull { it.kind == Kind.Hall } ?: return null
        val paths = Paths.tiles(s)
        val n = hall.kind.size
        val spots = listOf(hall.x + n to hall.z + n, hall.x - 1 to hall.z + n, hall.x + n to hall.z - 1, hall.x - 1 to hall.z - 1) +
            (hall.x - 1..hall.x + n).flatMap { x -> listOf(x to hall.z + n + 1, x to hall.z - 2) }
        val (x, z) = spots.firstOrNull { (x, z) -> Village.fits(s, 1, x, z) && (x to z) !in paths } ?: return null
        return Prop(MODEL, x + 0.5f, z + 0.5f, turn = 30f)
    }
}

/**
 * Something the village shows that is not a building, such as the trader's cart. A renderer draws
 * [model] at ([x], [z]) turned [turn] degrees about the vertical. Props come from the state and the
 * time of day and are never saved.
 */
data class Prop(val model: String, val x: Float, val z: Float, val turn: Float = 0f)

object Props {
    fun of(s: GameState, day: LocalDate, at: LocalTime): List<Prop> =
        listOfNotNull(Trader.prop(s, at)) + Nudges.props(s, day) + NightWatch.props(s, day, at)

    /** Every model a prop can use, for the asset test. */
    fun models(): List<String> = listOf(Trader.MODEL, NightWatch.MODEL) + Nudges.models()
}
