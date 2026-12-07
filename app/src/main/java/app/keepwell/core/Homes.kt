package app.keepwell.core

import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.absoluteValue

/** How a habit stands at a moment of a day, as the village shows it. */
enum class HabitDay {
    /** Kept that day. A quit habit is kept once the owner confirms the day. */
    Kept,

    /** Due that day, not kept yet, and still keepable. */
    Open,

    /** Due that day and no longer keepable: its time window has closed, or the owner slipped on a quit habit. */
    Missed,

    /** Not due that day: a weekly habit whose count is met. */
    Rest,
}

/** A home building's lamp. */
enum class Lamp {
    /** A habit that lives there was kept today. */
    Lit,

    /** Its habits are still open and the evening has not come. */
    Waiting,

    /** Evening, or every habit there is missed, and none of them was kept. */
    Dark,
}

/**
 * Which building each habit belongs to, so the village can show the habit where it lives: its
 * villager, its lamp. A habit with a goal lives at that goal's building once the village has it.
 * Any other habit lives at a yard of the resource it is named for (its farm or lumber camp), or at
 * the Hearth when the village has none.
 *
 * A habit's yard is picked from its id, so reordering, adding or deleting other habits never moves
 * it; a new yard may.
 */
object Homes {
    /** From this time a lamp whose habits are all unkept goes dark. */
    val EVENING: LocalTime = NightWatch.BEDTIME

    /**
     * Until this time the lamps still show the day before. 04:00 (owner's call, 2026-12-07) keeps a
     * late night on the day it belongs to and leaves early risers a fresh day.
     */
    val DAY_TURNS: LocalTime = LocalTime.of(4, 0)

    /** The id of each habit's home building, by habit id. A quit habit lives at its cairn instead ([Cairns]). */
    fun of(s: GameState): Map<String, Int> {
        val hall = s.buildings.firstOrNull { it.kind == Kind.Hall }?.id ?: return emptyMap()
        return s.habits.filter { !it.quit }.associate { h ->
            val goal = h.goal?.let { g -> s.buildings.firstOrNull { it.kind == g.kind } }
            val home = goal ?: Piles.yard(h.yields)?.let { k ->
                val yards = s.buildings.filter { it.kind == k }.sortedBy { it.id }
                yards.getOrNull(h.id.hashCode().absoluteValue % yards.size.coerceAtLeast(1))
            }
            h.id to (home?.id ?: hall)
        }
    }

    /**
     * How [habit] stands on [day] at [at]. A quit habit is open all day and into the night until the
     * owner confirms or slips; it is never missed by the clock.
     */
    fun day(habit: Habit, day: LocalDate, at: LocalTime): HabitDay = when {
        day in habit.doneOn -> HabitDay.Kept
        habit.quit -> if (day in habit.slipped) HabitDay.Missed else HabitDay.Open
        !Rules.isDue(habit, day) -> HabitDay.Rest
        habit.window?.let { at.isAfter(it.closes) } == true -> HabitDay.Missed
        else -> HabitDay.Open
    }

    /**
     * The lamp of every building some habit lives at, by building id, on [day] at [at]. A
     * building where only resting habits live has no lamp to show and is left out, like a
     * building no habit lives at.
     *
     * Before [turns] the lamps still show the day before as it ended, so a kept day stays lit
     * through the night instead of every lamp waiting on a day that has not started. The owner sets
     * [turns] ("My day starts at", [Rhythms.starts]); [DAY_TURNS] is its default.
     */
    fun lamps(s: GameState, day: LocalDate, at: LocalTime, turns: LocalTime = DAY_TURNS): Map<Int, Lamp> {
        if (at.isBefore(turns)) return lamps(s, day.minusDays(1), LocalTime.MAX, turns)
        val homes = of(s)
        return s.habits.filter { !it.quit }.groupBy { homes.getValue(it.id) }.mapNotNull { (building, habits) ->
            val days = habits.map { day(it, day, at) }.filter { it != HabitDay.Rest }
            val lamp = when {
                days.isEmpty() -> return@mapNotNull null
                HabitDay.Kept in days -> Lamp.Lit
                !at.isBefore(EVENING) || days.all { it == HabitDay.Missed } -> Lamp.Dark
                else -> Lamp.Waiting
            }
            building to lamp
        }.toMap()
    }

    /**
     * The lamp of each quit habit's cairn, by habit id: waiting until the owner confirms the day,
     * lit once they do and dark after a slip. It does not go dark by the clock, since the day can be
     * confirmed until it turns at [turns]; before then it shows the day before.
     */
    fun quitLamps(s: GameState, day: LocalDate, at: LocalTime, turns: LocalTime = DAY_TURNS): Map<String, Lamp> {
        val shown = if (at.isBefore(turns)) day.minusDays(1) else day
        return s.habits.filter { it.quit }.associate { h ->
            h.id to when {
                shown in h.doneOn -> Lamp.Lit
                shown in h.slipped -> Lamp.Dark
                else -> Lamp.Waiting
            }
        }
    }
}
