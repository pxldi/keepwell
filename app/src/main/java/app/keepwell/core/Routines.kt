package app.keepwell.core

import java.time.LocalDate
import java.time.LocalTime

/**
 * Routines (roadmap H6): habits stacked behind one cue, such as "After I wake up". A habit joins a
 * routine by carrying its cue in [Habit.routine]; the habits of one routine keep the order they
 * have in the list. Keeping every habit of a routine on one day pays a bonus of embers, once, at
 * the keep that completes it, so stacking habits is worth more than spreading them out.
 */
object Routines {
    /** Embers for a whole routine kept, per habit in it. */
    const val EMBERS_PER_HABIT = 5

    /** A routine needs at least this many habits; a cue on one habit alone is only a label. */
    const val MIN_HABITS = 2

    fun of(s: GameState, cue: String): List<Habit> = s.habits.filter { it.routine == cue }

    /** Every cue that has a routine, in the order its first habit stands in the list. */
    fun cues(s: GameState): List<String> = s.habits.mapNotNull { it.routine }.distinct().filter { of(s, it).size >= MIN_HABITS }

    fun bonus(s: GameState, cue: String): Int = of(s, cue).size * EMBERS_PER_HABIT

    /** True when every habit of the routine [cue] was kept on [day]. */
    fun complete(s: GameState, cue: String, day: LocalDate): Boolean {
        val habits = of(s, cue)
        return habits.size >= MIN_HABITS && habits.all { day in it.doneOn }
    }

    /**
     * After [habitId] was kept on [day] at [at]: if that keep completed its routine, the bonus is
     * paid and the village holds its event ([Festivals]). [before] is the state before the keep, so
     * a routine already complete pays nothing again. [now] is epoch milliseconds.
     */
    fun kept(before: GameState, after: GameState, habitId: String, day: LocalDate, at: LocalTime? = null, now: Long? = null): GameState {
        val cue = after.habits.firstOrNull { it.id == habitId }?.routine ?: return after
        if (complete(before, cue, day) || !complete(after, cue, day)) return after
        return Festivals.hold(after.copy(store = after.store + Stock(embers = bonus(after, cue))), day, at, now)
    }

    /** A cue as the editor saves it: trimmed, and null when empty. */
    fun clean(cue: String?): String? = cue?.trim()?.takeIf { it.isNotEmpty() }
}
