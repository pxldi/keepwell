package app.keepwell.core

import kotlinx.serialization.Serializable
import java.time.LocalDate

/**
 * A one-time explanation, the first time a system shows up. The names are part of the save format,
 * so new ones go at the end. A hint with a [title] is a first-time moment: a coach mark rings the
 * control that starts it (`ui/Tour.kt`, `MomentLayer`), and [text] is its line over the village.
 * The others show [text] in the hint card.
 */
@Serializable
enum class Hint(val text: String, val title: String? = null) {
    Piles("Dew and gold now wait in piles at the dew catchers and gold mines. Tap a pile to collect it."),
    Festival("Keeping a whole routine starts an event: the morning bell, market day or the festival fire."),
    Blight("Blight camps stand on the map this week, next to the places you have reached. They pay iron and embers, and new ones come every Monday."),
    Traps("A raider set off a trap. Tap the tray or the trap to set every sprung trap again."),
    Defence("Once a day you can defend the village: tap Battle, then Defend. The more of it stands, the more it pays."),
    Focus(
        "Builders work ${Village.FOCUS_BUILD_SPEED} times faster and troops train ${Training.FOCUS_SPEED} times faster while you focus. " +
            "Open Today and pick Focus to start a session.",
    ),
    Full("The store is full. The rest waits in piles until you build more storage."),
    Lock("In Settings, behind the Hearth badge, you can lock distracting apps until you keep a habit."),
    Camp("It holds the troops you train. Tap Build.", title = "An army camp"),
    Workshop("It trains troops for your attacks. Tap Build.", title = "A workshop"),
    Train("The workshop trains them, even while you are away. Tap Army.", title = "Train your first troops"),
    Raid("Your troops are ready. Tap Battle.", title = "Attack the wolf den"),
    Finds("Wild things grow into the village on kept days. Tap one to clear it and keep what it gives."),
    ;

    /** Shown as a ring on the control that starts it, not as a card. */
    val ringed: Boolean get() = title != null
}

/**
 * Roadmap F5: the first time a pile, a village event, a blight camp or a sprung trap appears, the
 * owner reads one line about it, once. The tour covers the start, the first defence included; these
 * cover what comes later: focus sessions, storage caps and the lock, the daily defence for a
 * village whose tour had no tower to defend with, and the army the tour no longer teaches: the
 * camp, the workshop, training and the first raid.
 *
 * One hint a day at most, so the first days after the tour do not fill up with lines. The day the
 * tour ends counts as that day's hint ([closeTour]).
 */
object Hints {
    fun shows(h: Hint, s: GameState, day: LocalDate): Boolean = when (h) {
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
        Hint.Camp -> startable(s, Kind.Camp)
        Hint.Workshop -> startable(s, Kind.Barracks)
        // A village that has raided before knows its army, even with none in camp now.
        Hint.Train -> Village.used(s) == 0 && Training.queuedSpace(s) == 0 && s.taken.isEmpty() && s.stars.isEmpty() &&
            Training.blocked(s, Troop.Warden) == null
        Hint.Finds -> s.finds.standing.isNotEmpty()
        Hint.Raid -> Campaign.open(s, DEN) && !Campaign.taken(s, DEN) && (s.stars[DEN.id] ?: 0) == 0 &&
            Village.used(s) > 0 && (Training.queuedSpace(s) == 0 || Training.armyReady(s)) && Deeds.has(s)
    }

    /** The lock is offered once the owner has shown up on this many days, so it never greets a new player. */
    const val LOCK_DAYS = 3

    /** The first place on the map, which the raid moment points to. */
    val DEN: Target = Campaign.TARGETS.first()

    /**
     * The order hints are picked in. Finds come first, since they stand in the village from the
     * first open after an update. The lock waits behind the rest: it stays on offer for good,
     * while the others last only as long as what they explain.
     */
    val ORDER: List<Hint> = listOf(Hint.Finds) + (Hint.entries - Hint.Finds - Hint.Lock) + Hint.Lock

    // None stands or is under way, and one could be started now.
    private fun startable(s: GameState, k: Kind): Boolean =
        Village.count(s, k) == 0 && Village.blockedBuild(s, k) == null && s.store.covers(k.levels[0].cost)

    /** The first hint that applies now and was never shown, or null. None while the tour runs, and none on a day one was shown. */
    fun due(s: GameState, day: LocalDate): Hint? =
        if (s.tour != Tour.Done || s.hintedOn == day) null else ORDER.firstOrNull { it !in s.hints && shows(it, s, day) }

    /** [h] counts as known without being shown, as the tour's defence does for [Hint.Defence]. */
    fun seen(s: GameState, h: Hint): GameState = s.copy(hints = s.hints + h)

    /** [h] was shown on [day]; no other hint comes that day. */
    fun shown(s: GameState, h: Hint, day: LocalDate): GameState = seen(s, h).copy(hintedOn = day)

    /** The tour's last step was the day's word, so its farewell is not followed by a hint the same day. */
    fun closeTour(before: GameState, after: GameState, day: LocalDate): GameState =
        if (before.tour != Tour.Done && after.tour == Tour.Done) after.copy(hintedOn = day) else after
}
