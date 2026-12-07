@file:UseSerializers(DaySerializer::class)

package app.keepwell.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate
import java.time.LocalTime

/** What the village holds when a whole routine is kept. The names are part of the save format. */
@Serializable
enum class Feast(val label: String, val blurb: String) {
    Bell("Morning bell", "The bell rings for the routine: builders work faster for an hour."),
    Market("Market day", "Traders set up by the hearth and leave dew and gold in the piles."),
    Fire("Festival fire", "The village feasts round the hearth and brews a rally horn for the next battle."),
}

/** The village event of [on], set off by the first routine kept that day. */
@Serializable
data class Festival(val kind: Feast, val on: LocalDate)

/**
 * Roadmap B4: keeping a whole routine fires a village event. The time of day picks it, so a
 * morning routine rings the bell, a daytime one brings a market, and an evening one lights the
 * festival fire. One a day: a second routine kept the same day still pays its embers but holds
 * no second event.
 */
object Festivals {
    fun kindAt(at: LocalTime?): Feast = when {
        at == null -> Feast.Market
        at.hour < 11 -> Feast.Bell
        at.hour < 17 -> Feast.Market
        else -> Feast.Fire
    }

    /** How long the builders work faster after the morning bell rings. */
    const val BELL_HOUR = 3_600_000L

    /** How much faster builders work in the hour after the morning bell. */
    const val BELL_SPEED = 1.5f

    /** Food and timber a market leaves, growing with the Hearth. */
    fun market(s: GameState): Stock = Village.hearth(s).let { Stock(food = 15 * it, timber = 15 * it) }

    /** Embers a festival fire gives instead of a rally horn when the shrine is full or not built. */
    const val FIRE_EMBERS = 20

    fun today(s: GameState, day: LocalDate): Feast? = s.festival?.takeIf { it.on == day }?.kind

    /** Holds the event of a routine completed at [at] on [day]; [now] is epoch milliseconds for the bell. */
    fun hold(s: GameState, day: LocalDate, at: LocalTime?, now: Long?): GameState {
        if (today(s, day) != null) return s
        val kind = kindAt(at)
        val held = s.copy(festival = Festival(kind, day))
        return when (kind) {
            Feast.Bell -> if (now != null) held.copy(bellAt = now) else held
            Feast.Market -> Piles.receive(held, market(held))
            Feast.Fire ->
                if (Village.level(held, Kind.Shrine) > 0 && Spells.held(held) + Training.queuedSpells(held) < Spells.capacity(held))
                    held.copy(spells = held.spells + (Spell.Rally to (held.spells[Spell.Rally] ?: 0) + 1))
                else Piles.receive(held, Stock(embers = FIRE_EMBERS))
        }
    }

    const val LANTERN = "lantern"

    /**
     * Lanterns round the Hearth for the rest of the day of an event, and on a market day the
     * trader's cart at its back corner.
     */
    fun props(s: GameState, day: LocalDate): List<Prop> {
        val kind = today(s, day) ?: return emptyList()
        val hall = s.buildings.firstOrNull { it.kind == Kind.Hall } ?: return emptyList()
        val n = hall.kind.size.toFloat()
        val out = 0.35f
        val ring = listOf(
            hall.x - out to hall.z - out, hall.x + n / 2 to hall.z - out, hall.x + n + out to hall.z - out,
            hall.x + n + out to hall.z + n / 2, hall.x + n + out to hall.z + n + out,
            hall.x + n / 2 to hall.z + n + out, hall.x - out to hall.z + n + out, hall.x - out to hall.z + n / 2,
        )
        val lanterns = ring.mapIndexed { i, (x, z) -> Prop(LANTERN, x, z, turn = 45f * i) }
        val cart = if (kind == Feast.Market && Village.fits(s, 1, hall.x - 1, hall.z - 1)) listOf(Prop(Trader.MODEL, hall.x - 0.5f, hall.z - 0.5f, turn = 210f)) else emptyList()
        return lanterns + cart
    }
}
