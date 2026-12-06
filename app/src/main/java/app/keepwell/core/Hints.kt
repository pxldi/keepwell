package app.keepwell.core

import kotlinx.serialization.Serializable
import java.time.LocalDate

/** A one-time explanation, the first time a system shows up. The names are part of the save format. */
@Serializable
enum class Hint(val text: String) {
    Piles("Food and timber now wait in piles at the farms and lumber camps. Tap a pile to collect it. Nothing in a pile is ever lost."),
    Festival("A whole routine kept brings a village event: the bell in the morning, a market by day, the festival fire in the evening."),
    Blight("Blight camps stand at the fog edge of the map this week. They pay iron and embers, and new ones come every Monday."),
    Traps("Raiders set off a trap. Tap the tray or the trap to set every sprung trap again."),
}

/**
 * Roadmap F5: the first time a pile, a village event, a blight camp or a sprung trap appears, the
 * owner reads one line about it, once. The tour covers the start; these cover what comes later.
 */
object Hints {
    private fun shows(h: Hint, s: GameState, day: LocalDate): Boolean = when (h) {
        Hint.Piles -> !s.pile.isEmpty
        Hint.Festival -> Festivals.today(s, day) != null
        Hint.Blight -> Incursions.of(s, day).isNotEmpty()
        Hint.Traps -> Traps.sprung(s).isNotEmpty()
    }

    /** The first hint that applies now and was never shown, or null. None while the tour runs. */
    fun due(s: GameState, day: LocalDate): Hint? =
        if (s.tour != Tour.Done) null else Hint.entries.firstOrNull { it !in s.hints && shows(it, s, day) }

    fun seen(s: GameState, h: Hint): GameState = s.copy(hints = s.hints + h)
}
