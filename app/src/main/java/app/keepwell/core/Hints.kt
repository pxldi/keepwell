package app.keepwell.core

import kotlinx.serialization.Serializable
import java.time.LocalDate

/** A one-time explanation, the first time a system shows up. The names are part of the save format. */
@Serializable
enum class Hint(val text: String) {
    Piles("Dew and gold now wait in piles at the dew catchers and gold mines. Tap a pile to collect it. Nothing in a pile is ever lost."),
    Festival("A whole routine kept brings a village event: the bell in the morning, a market by day, the festival fire in the evening."),
    Blight("Blight camps stand at the fog edge of the map this week. They pay iron and embers, and new ones come every Monday."),
    Traps("Raiders set off a trap. Tap the tray or the trap to set every sprung trap again."),
    Defence("Once a day you can defend the village: open the map and tap Defend. The more still stands, the more it pays."),
    Focus(
        "Builders work ${Village.FOCUS_BUILD_SPEED} times faster and troops train ${Training.FOCUS_SPEED} times faster while you focus. " +
            "Open Today and pick Focus to start a session.",
    ),
    Full("The store is full. The rest waits in piles until you build more storage."),
    Lock("Settings, behind the Hearth badge, can lock the apps that pull you away until your habits are kept."),
}

/**
 * Roadmap F5: the first time a pile, a village event, a blight camp or a sprung trap appears, the
 * owner reads one line about it, once. The tour covers the start, the first defence included; these
 * cover what comes later: focus sessions, storage caps and the lock, and the daily defence for a
 * village whose tour had no tower to defend with.
 */
object Hints {
    private fun shows(h: Hint, s: GameState, day: LocalDate): Boolean = when (h) {
        Hint.Piles -> !s.pile.isEmpty
        Hint.Festival -> Festivals.today(s, day) != null
        Hint.Blight -> Incursions.of(s, day).isNotEmpty()
        Hint.Traps -> Traps.sprung(s).isNotEmpty()
        // The day after the tour, and only once a tower makes the defence possible. A tour that
        // fought its defence marks this hint seen ([Onboarding.defended]).
        Hint.Defence -> s.activeDays.size >= 2 && s.defendedOn == null && Defence.blocked(s) == null
        Hint.Focus -> s.sites.isNotEmpty()
        Hint.Full -> Res.entries.any { Storage.cap(s)[it] > 0 && Storage.full(s, it) }
        Hint.Lock -> s.activeDays.size >= LOCK_DAYS
    }

    /** The lock is offered once the owner has shown up on this many days, so it never greets a new player. */
    const val LOCK_DAYS = 3

    /** The first hint that applies now and was never shown, or null. None while the tour runs. */
    fun due(s: GameState, day: LocalDate): Hint? =
        if (s.tour != Tour.Done) null else Hint.entries.firstOrNull { it !in s.hints && shows(it, s, day) }

    fun seen(s: GameState, h: Hint): GameState = s.copy(hints = s.hints + h)
}
