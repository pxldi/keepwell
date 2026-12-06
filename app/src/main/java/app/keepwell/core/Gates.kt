package app.keepwell.core

import java.time.LocalDate

/**
 * A step that waits for a steady routine: [kept] of the last [days] days kept, today included, as the
 * Hearth's levels already wait for active days. A kept day is an active one: any habit, step or
 * focus minute makes it.
 */
data class Gate(val kept: Int, val days: Int) {
    fun count(s: GameState, day: LocalDate): Int = (0 until days).count { day.minusDays(it.toLong()) in s.activeDays }

    fun met(s: GameState, day: LocalDate): Boolean = count(s, day) >= kept

    /** Why the step is shut on [day], or null when the gate is open. */
    fun blocked(s: GameState, day: LocalDate): String? =
        if (met(s, day)) null else "Opens after $kept of the last $days days are kept (${count(s, day)} so far)"
}

/** Which steps of the climb wait behind a [Gate]. Kept apart from the campaign so other steps can use the same rule. */
object Gates {
    /** The last place of each campaign opens only after a steady fortnight. */
    val LAST_PLACE = Gate(kept = 10, days = 14)

    /**
     * True for the place that ends a campaign: no other place on its map follows it, and it can be
     * taken for good. The next campaign's first place follows Varn, so the map has to match.
     */
    fun last(t: Target): Boolean = !t.repeatable && !Incursions.isOne(t.id) && Campaign.TARGETS.none { it.after == t.id && it.campaign == t.campaign }

    fun forTarget(t: Target): Gate? = if (last(t)) LAST_PLACE else null

    /** Why [t] cannot be attacked on [day] for want of kept days, or null. */
    fun blocked(s: GameState, t: Target, day: LocalDate): String? = forTarget(t)?.blocked(s, day)
}
