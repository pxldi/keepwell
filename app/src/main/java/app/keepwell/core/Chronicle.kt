@file:UseSerializers(DaySerializer::class)

package app.keepwell.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * What the village looked like when the last weekly chronicle closed: the Monday it was for, each
 * building's level by id, the places taken and the banners won. The next chronicle compares the
 * village with it, so nothing has to be logged as it happens.
 */
@Serializable
data class Ledger(
    val monday: LocalDate? = null,
    val levels: Map<Int, Int> = emptyMap(),
    val taken: Set<String> = emptySet(),
    val banners: Int = 0,
    /** How many keepsakes the village had bought; keepsakes are only ever added, so later ones are new. */
    val keepsakes: Int = 0,
)

/** One habit's week: kept on [kept] of the [asked] days it asked for. */
data class HabitWeek(val habit: Habit, val kept: Int, val asked: Int, val line: String)

/** The chronicle of the week before [monday]. */
data class Week(
    val monday: LocalDate,
    val habits: List<HabitWeek>,
    /** The longest run of days kept in a row by any habit, ending in the week, and whose it was. */
    val longest: Pair<Habit, Int>?,
    val built: List<String>,
    val taken: List<String>,
    val banners: Int,
    /** Keepsakes bought in the week, by name: "a fountain", "the statue of Walk". */
    val keepsakes: List<String> = emptyList(),
)

/**
 * The weekly chronicle (roadmap phase D): on the first open of a week, one card lists the habits
 * kept the week before, the longest run, what was built and taken, and a line per habit in the
 * words of its goal. One tap closes it. A village's first week only starts the ledger.
 */
object Chronicle {
    fun mondayOf(day: LocalDate): LocalDate = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** The week to show on [today], or null when this week's was shown, the ledger is new or the tour still runs. */
    fun due(s: GameState, today: LocalDate): Week? {
        val last = s.ledger.monday ?: return null
        val monday = mondayOf(today)
        if (!last.isBefore(monday) || s.tour != Tour.Done || s.habits.isEmpty()) return null
        return week(s, monday)
    }

    /** True when the ledger has never been started: the first open after this update or a new village. */
    fun unstarted(s: GameState): Boolean = s.ledger.monday == null

    /** The chronicle of the seven days before [monday], against the ledger. */
    fun week(s: GameState, monday: LocalDate): Week {
        val days = (1..7).map { monday.minusDays(it.toLong()) }.toSet()
        val habits = s.habits.map { h ->
            val kept = h.doneOn.count { it in days }
            val asked = when (val sc = h.schedule) {
                Schedule.Daily -> 7
                is Schedule.TimesPerWeek -> sc.times
            }
            HabitWeek(h, kept, asked, line(h, kept, asked))
        }
        // A quit habit counts its days in all, never a run ([Quits]).
        val longest = s.habits.filter { !it.quit }.map { h -> h to run(h, monday.minusDays(1)) }.filter { it.second >= 2 }.maxByOrNull { it.second }
        val l = s.ledger
        val built = s.buildings.mapNotNull { b ->
            val was = l.levels[b.id]
            when {
                was == null -> aOrAn(b.kind.label.lowercase())
                b.level > was -> "the ${b.kind.label.lowercase()} to level ${b.level}"
                else -> null
            }
        }
        val taken = (s.taken - l.taken).mapNotNull { id -> Campaign.target(id)?.name }
        val keepsakes = s.keepsakes.drop(l.keepsakes).map { k ->
            if (k.kind == KeepsakeKind.Statue && k.name != null) "the statue of ${k.name}" else aOrAn(k.kind.label.lowercase())
        }
        return Week(monday, habits, longest, built, taken, (s.banners - l.banners).coerceAtLeast(0), keepsakes)
    }

    /** Days kept in a row ending on [last]. */
    fun run(h: Habit, last: LocalDate): Int {
        var n = 0
        var d = last
        while (d in h.doneOn) { n++; d = d.minusDays(1) }
        return n
    }

    /** One line for a habit's week, in the words of its goal. */
    fun line(h: Habit, kept: Int, asked: Int): String {
        val share = if (kept >= asked) "every day it asked for" else "on $kept of $asked days"
        return when {
            h.quit -> if (kept == 0) "${h.name}: a hard week. Every evening is a new start." else "${h.name}: $kept ${if (kept == 1) "day" else "days"} without this week."
            kept == 0 -> "${h.name} rested this week. One day is enough to start again."
            h.goal == Goal.Sleep -> "You kept ${h.name.lowercase()} $share, and the bell rang for it."
            h.goal == Goal.Exercise -> "You kept ${h.name.lowercase()} $share. The training yard heard every one."
            h.goal == Goal.Study -> "You kept ${h.name.lowercase()} $share. The scriptorium's scholars copied along."
            h.goal == Goal.Other -> "You kept ${h.name.lowercase()} $share. The standing stone glows a little warmer."
            else -> "You kept ${h.name.lowercase()} $share."
        }
    }

    /** Closes this week's chronicle, or starts the ledger: the village as it is now is what the next one compares with. */
    fun close(s: GameState, today: LocalDate): GameState = s.copy(
        ledger = Ledger(mondayOf(today), s.buildings.associate { it.id to it.level }, s.taken, s.banners, s.keepsakes.size),
    )
}
