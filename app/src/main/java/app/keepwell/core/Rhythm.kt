@file:UseSerializers(DaySerializer::class, TimeSerializer::class)

package app.keepwell.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate
import java.time.LocalTime

/**
 * The village as an owner's day began: each building's level, counting an upgrade or a new
 * building already under way, and the places taken and built up. The evening close compares the
 * village with it, so nothing has to be logged as it happens ([Chronicle] does the same by week).
 */
@Serializable
data class DayStart(
    val day: LocalDate? = null,
    val levels: Map<Int, Int> = emptyMap(),
    val taken: Set<String> = emptySet(),
    val outposts: Set<String> = emptySet(),
)

/**
 * The owner's daily rhythm. [starts] is the hour their day starts ("My day starts at"); [greeted]
 * is the last day whose morning line was put away, [closed] the last whose evening close was
 * opened and closed, [start] the village as the last day began and [call] the time of the daily reminder.
 */
@Serializable
data class Rhythm(
    val starts: LocalTime = Homes.DAY_TURNS,
    val greeted: LocalDate? = null,
    val closed: LocalDate? = null,
    val start: DayStart = DayStart(),
    /** The time of the one daily reminder ([DayCall]), or null for none. */
    val call: LocalTime? = null,
)

/** The morning line: the habits still open today and what keeping one of them brings. */
data class Morning(val open: List<Habit>, val line: String)

/**
 * The evening close of [day]: the habits kept and still [left], what the day's deeds [built], what
 * else is [open] in the village, and one [line] over it all. [left] is empty after midnight, since a
 * keep then counts for the new day. [quits] are the quit habits still to confirm; they stay until
 * the day turns, since a confirm counts for the owner's day ([Quits.confirm]).
 */
data class Evening(
    val day: LocalDate,
    val kept: List<Habit>,
    val left: List<Habit>,
    val due: Int,
    val built: List<String>,
    val open: List<Open>,
    val line: String,
    val quits: List<Habit> = emptyList(),
)

/** Something in the village the evening close points to, besides habits. */
enum class Open { Defence, Piles }

/**
 * The village's day: a line in the morning on what the habits will bring today, and a short close in
 * the evening on what the day's deeds built and what is still open. Both come from the habits, never
 * from a timer, and neither scolds: a day with nothing kept gets a kind line.
 *
 * The owner's day starts at [Rhythm.starts]. Before it the village still shows the day before, as
 * [Homes.lamps] does, and the morning line has not come yet. The setting changes only what the
 * village shows: a kept habit always counts for the calendar day it was kept on. The one exception
 * is a quit habit's evening confirm ([Quits.confirm]), which counts for the owner's day, so "Not
 * today" said at 01:00 keeps the evening it belongs to.
 */
object Rhythms {
    /** The hours an owner's day may start at: midnight to 06:00. */
    val STARTS: List<LocalTime> = (0..6).map { LocalTime.of(it, 0) }

    /**
     * The evening close opens at 18:00, two hours before the lamps of unkept habits go dark at
     * [Homes.EVENING], so the close still finds time for what is open. It stays until the day turns.
     */
    val CLOSE_OPENS: LocalTime = LocalTime.of(18, 0)

    /** The most habits the morning line names; the rest are counted. */
    const val NAMES = 3

    /** When the owner's day starts, kept to a whole hour from [STARTS] whatever the save holds. */
    fun starts(s: GameState): LocalTime = LocalTime.of(s.rhythm.starts.hour.coerceIn(0, STARTS.size - 1), 0)

    /** Sets the hour the owner's day starts. */
    fun setStarts(s: GameState, t: LocalTime): GameState =
        s.copy(rhythm = s.rhythm.copy(starts = LocalTime.of(t.hour.coerceIn(0, STARTS.size - 1), 0)))

    /** The owner's day at [at] on the calendar day [date]: the day before until their day starts. */
    fun day(s: GameState, date: LocalDate, at: LocalTime): LocalDate = if (at.isBefore(starts(s))) date.minusDays(1) else date

    private fun quiet(s: GameState) = s.habits.isEmpty() || Onboarding.active(s)

    /**
     * The morning line on [date] at [at], or null: before the owner's day starts, from [CLOSE_OPENS],
     * once it was put away for the day, and while there is no habit or the tour runs.
     */
    fun morning(s: GameState, date: LocalDate, at: LocalTime): Morning? {
        if (quiet(s) || at.isBefore(starts(s)) || !at.isBefore(CLOSE_OPENS) || s.rhythm.greeted == date) return null
        // A quit habit is not something to do, so the line never names it as due.
        val open = s.habits.filter { !it.quit && Homes.day(it, date, at) == HabitDay.Open }
        if (open.isEmpty()) {
            val today = Rules.forToday(s.habits, date)
            return when {
                today.isEmpty() -> Morning(open, "No habit is due today.")
                today.all { date in it.doneOn } -> Morning(open, "Every habit is kept today.")
                // Only closed windows are left, and the line never dwells on a miss.
                else -> null
            }
        }
        return Morning(open, "${due(open)} ${promise(s, open, date, at)}")
    }

    /**
     * The one line over the home board's habits on [date] at [at]: how to keep one, until the owner
     * has kept their first; then what the best open one brings today ([promise]); then how the day stands.
     */
    fun boardLine(s: GameState, date: LocalDate, at: LocalTime): String {
        if (s.habits.isEmpty()) return "Each habit you keep grows the village."
        if (s.habits.all { it.doneOn.isEmpty() }) return "Hold a habit to keep it."
        val open = s.habits.filter { !it.quit && Homes.day(it, date, at) == HabitDay.Open }
        val today = Rules.forToday(s.habits, date)
        return when {
            open.isNotEmpty() -> (if (GiftRules.returning(s, date)) null else special(s, open, date, at)) ?: giftLine(s, date) ?: promise(s, open, date, at)
            today.isEmpty() -> "No habit is due today."
            today.all { date in it.doneOn } -> "Every habit kept. A full day."
            today.any { it.quit && Quits.open(it, date) } -> "Confirm the day in the evening."
            else -> "Nothing more is due today."
        }
    }

    /** How many daily habits stand between [date] and its gift, or null once it came. */
    private fun giftLine(s: GameState, date: LocalDate): String? {
        if (s.gifts.last == date) return null
        if (GiftRules.returning(s, date)) return "Welcome back. One habit brings a gift."
        val left = s.habits.count { it.schedule == Schedule.Daily && date !in it.doneOn }
        return if (left == 0) null else if (left == 1) "One more for today's gift." else "$left more for today's gift."
    }

    /** "Read is due.", "Cook and Read are due.", "Cook, Read and 2 more are due." */
    fun due(open: List<Habit>): String {
        val names = open.map { it.name.trim() }
        val listed = when {
            names.size == 1 -> return "${names[0]} is due."
            names.size <= NAMES -> names.dropLast(1).joinToString(", ") + " and " + names.last()
            else -> names.take(NAMES - 1).joinToString(", ") + " and ${names.size - NAMES + 1} more"
        }
        return "$listed are due."
    }

    /**
     * What keeping one of [open] brings today beyond its deed, found by keeping it on a copy of the
     * village so the line never promises what the rules would not give: a goal building's next level,
     * a whole routine's event, a keepsake, or a run worth marking. Otherwise the deed itself.
     */
    fun promise(s: GameState, open: List<Habit>, date: LocalDate, at: LocalTime): String =
        special(s, open, date, at) ?: if (open.size == 1) "It brings a deed." else "Each one brings a deed."

    /** The best of what [promise] looks for, or null when every one of [open] brings only its deed. */
    private fun special(s: GameState, open: List<Habit>, date: LocalDate, at: LocalTime): String? {
        // Compared by kind and habit id: the kept copy of a habit is a different value.
        val had = Keepsakes.forSale(s, date).map { it.kind to it.habit?.id }.toSet()
        val found = open.mapNotNull { h -> gain(s, h, date, at, had)?.let { h to it } }
        val best = found.minByOrNull { it.second.rank } ?: return null
        return "${best.first.name.trim()} ${best.second.text}."
    }

    /** What keeping [h] on [date] would bring that the village marks, and how much it counts. */
    private class Gain(val rank: Int, val text: String)

    private fun gain(s: GameState, h: Habit, date: LocalDate, at: LocalTime, had: Set<Pair<KeepsakeKind, String?>>): Gain? {
        // A timed habit whose window is still ahead is kept, for the copy, at its target time.
        val time = h.window?.let { w -> if (w.contains(at)) at else w.at } ?: at
        val after = Actions.checkHabit(s, h.id, date, time)
        if (after === s) return null
        h.goal?.let { g ->
            val was = Goals.level(s, g)
            val now = Goals.level(after, g)
            if (now > was) return Gain(0, "takes the ${g.kind.label.lowercase()} to level $now")
        }
        Festivals.today(after, date)?.takeIf { Festivals.today(s, date) == null }?.let { return Gain(1, "brings the ${it.label.lowercase()}") }
        val earned = Keepsakes.forSale(after, date).filter { (it.kind to it.habit?.id) !in had }
        earned.firstOrNull()?.let { e ->
            val name = if (e.habit != null) "the ${e.kind.label.lowercase()} of ${e.habit.name.trim()}" else aOrAn(e.kind.label.lowercase())
            return Gain(2, "earns a keepsake, $name")
        }
        val kept = after.habits.first { it.id == h.id }
        Streaks.milestone(kept, date)?.let { return Gain(3, "makes $it days in a row") }
        return null
    }

    /** True when the owner did something with the day: kept a habit or spent a deed. It puts the morning line away. */
    fun acted(before: GameState, after: GameState): Boolean =
        after.deeds < before.deeds || after.habits.sumOf { it.doneOn.size } > before.habits.sumOf { it.doneOn.size }

    /** The morning line of the owner's day at [at] was put away. */
    fun greet(s: GameState, date: LocalDate, at: LocalTime): GameState = s.copy(rhythm = s.rhythm.copy(greeted = day(s, date, at)))

    /** True from [CLOSE_OPENS] until the owner's next day starts. */
    fun evenTime(s: GameState, at: LocalTime): Boolean = !at.isBefore(CLOSE_OPENS) || at.isBefore(starts(s))

    /**
     * The evening close at [at] on the calendar day [date], or null: outside the evening, once it was
     * closed that evening, and while there is no habit or the tour runs.
     */
    fun evening(s: GameState, date: LocalDate, at: LocalTime): Evening? {
        if (quiet(s) || !evenTime(s, at)) return null
        val day = day(s, date, at)
        if (s.rhythm.closed == day) return null
        val kept = s.habits.filter { day in it.doneOn }
        val due = Rules.forToday(s.habits, day).size
        // After midnight the day can no longer be kept: a keep now counts for the new one.
        val today = day == date
        val left = if (today) s.habits.filter { !it.quit && Homes.day(it, day, at) == HabitDay.Open } else emptyList()
        val quits = s.habits.filter { Quits.open(it, day) }
        val open = buildList {
            if (today && Defence.waits(s, day)) add(Open.Defence)
            if (!s.pile.isEmpty) add(Open.Piles)
        }
        return Evening(day, kept, left, due, built(s, day), open, line(kept.size, due, left.size + quits.size), quits)
    }

    /** The close's one line, warm whatever the day held. */
    fun line(kept: Int, due: Int, left: Int): String = when {
        due == 0 -> "A day of rest."
        kept >= due -> "Every habit kept. A full day."
        kept == 0 && left > 0 -> "Nothing kept yet. Each habit still brings a deed."
        kept == 0 -> "A quiet day. Tomorrow starts fresh."
        else -> "Kept $kept of $due."
    }

    /** What the deeds of [day] started: new buildings, upgrades, places taken and outposts built. */
    fun built(s: GameState, day: LocalDate): List<String> {
        val start = s.rhythm.start
        if (start.day != day) return emptyList()
        val now = reach(s)
        val kinds = (s.buildings.map { it.id to it.kind } + s.sites.map { it.id to it.kind }).toMap()
        val raised = now.mapNotNull { (id, level) ->
            val kind = kinds[id]?.label?.lowercase() ?: return@mapNotNull null
            val was = start.levels[id]
            when {
                was == null -> if (level > 1) "${aOrAn(kind)} to level $level" else aOrAn(kind)
                level > was -> "the $kind to level $level"
                else -> null
            }
        }
        val taken = (s.taken - start.taken).mapNotNull { Campaign.target(it)?.name?.let { n -> "took $n" } }
        val outposts = (s.outposts - start.outposts).mapNotNull { Campaign.target(it)?.name?.let { n -> "an outpost at $n" } }
        return raised + taken + outposts
    }

    /** Each building's level, or the level its builders are working towards. */
    private fun reach(s: GameState): Map<Int, Int> {
        val levels = s.buildings.associate { it.id to it.level }.toMutableMap()
        for (c in s.sites) levels[c.id] = maxOf(levels[c.id] ?: 0, c.level)
        return levels
    }

    /**
     * Notes the village as the owner's day began, the first time anything changes in it: [before] is
     * the village before that change and [after] the one to save.
     */
    fun begin(before: GameState, after: GameState, date: LocalDate, at: LocalTime): GameState {
        val day = day(after, date, at)
        if (after.rhythm.start.day == day) return after
        return after.copy(rhythm = after.rhythm.copy(start = DayStart(day, reach(before), before.taken, before.outposts)))
    }

    /**
     * The evening close was read and closed at [at], so it does not show again that evening. Closed
     * just after the day turned, it marks the evening it showed, not the new day.
     */
    fun close(s: GameState, date: LocalDate, at: LocalTime): GameState {
        val day = day(s, date, at)
        return s.copy(rhythm = s.rhythm.copy(closed = if (evenTime(s, at)) day else day.minusDays(1)))
    }
}
