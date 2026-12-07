package app.keepwell.core

import java.time.LocalDate

/** How a habit stands on a day, as the village shows it. */
enum class HabitDay {
    /** Kept that day. */
    Kept,

    /** Due that day and not kept yet. */
    Open,

    /** Not due that day: a weekly habit whose count is met, or one that rests. */
    Rest,
}

/**
 * Which building each habit belongs to, so the village can show the habit where it lives: its
 * villager, its lamp. A habit with a goal lives at that goal's building once the village has it.
 * Any other habit lives at a yard of the resource it is named for (its farm or lumber camp), each
 * habit at a different one while there are enough, and at the Hearth when there is none.
 */
object Homes {
    /** The id of each habit's home building, by habit id, in the order of [GameState.habits]. */
    fun of(s: GameState): Map<String, Int> {
        val hall = s.buildings.firstOrNull { it.kind == Kind.Hall }?.id ?: return emptyMap()
        val used = mutableMapOf<Kind, Int>()
        return s.habits.associate { h ->
            val goal = h.goal?.let { g -> s.buildings.firstOrNull { it.kind == g.kind } }
            val home = goal ?: Piles.yard(h.yields)?.let { k ->
                val yards = s.buildings.filter { it.kind == k }.sortedBy { it.id }
                if (yards.isEmpty()) null else yards[(used.merge(k, 1, Int::plus)!! - 1) % yards.size]
            }
            h.id to (home?.id ?: hall)
        }
    }

    /** How [habit] stands on [day]. */
    fun day(habit: Habit, day: LocalDate): HabitDay = when {
        day in habit.doneOn -> HabitDay.Kept
        Rules.isDue(habit, day) -> HabitDay.Open
        else -> HabitDay.Rest
    }
}
