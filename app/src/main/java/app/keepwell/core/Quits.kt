@file:UseSerializers(DaySerializer::class)

package app.keepwell.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate
import java.time.LocalTime

/** Urges of a quit habit held to the end on [day]. A new day starts the count again. */
@Serializable
data class Urges(val day: LocalDate? = null, val held: Int = 0)

/**
 * A running urge timer for the quit habit [habit], started at [startedAt] (epoch milliseconds) on
 * the owner's [day]. It is saved, so it keeps counting while the app is closed.
 */
@Serializable
data class Urge(val habit: String, val startedAt: Long, val day: LocalDate) {
    val endsAt: Long get() = startedAt + Quits.URGE_MS

    fun secondsLeft(now: Long): Int = ((endsAt - now + 999) / 1000).coerceAtLeast(0).toInt()
}

/**
 * Quit habits: a habit kept by not doing something, such as smoking. The owner names what they do
 * instead when the urge comes (habit reversal with an implementation intention), confirms each day
 * in the evening, and can sit out an urge on a short timer.
 *
 * A slip takes nothing away. It marks the day as not kept, and the count shown is the total of days
 * kept, never a run that falls back to zero, because a reset makes people give up (the abstinence
 * violation effect). A kept day pays like a kept normal habit.
 */
object Quits {
    /** Kept days the cairn marks with a change of its own. */
    val MARKS = listOf(1, 3, 7, 14, 30, 90)

    /** How long an urge timer runs. Most urges peak and pass within this. */
    const val URGE_MINUTES = 10
    const val URGE_MS = URGE_MINUTES * 60_000L

    /** Urges held in a day that pay [URGE_REWARD]. More may be held; they pay nothing. */
    const val URGE_CAP = 3

    /** What an urge held to the end pays: a little, since the kept day is the real reward. */
    val URGE_REWARD = Stock(embers = 3)

    /** The line under the urge timer. */
    const val URGE_LINE = "An urge rises, peaks and passes. It is gone in about ten minutes."

    /** The normal habit [h] names for the urge, or null when there is none or it was deleted. */
    fun replacement(s: GameState, h: Habit): Habit? =
        h.replacement?.let { id -> s.habits.firstOrNull { it.id == id && !it.quit && it.id != h.id } }

    /** True when the quit habit [h] has no replacement, so its editor asks for one. */
    fun needsReplacement(s: GameState, h: Habit): Boolean = h.quit && replacement(s, h) == null

    /** The habits [h] may name as its replacement: every normal habit. */
    fun options(s: GameState, h: Habit): List<Habit> = s.habits.filter { !it.quit && it.id != h.id }

    /** Days kept in all. A slip never lowers it. */
    fun days(h: Habit): Int = h.doneOn.size

    /** How many of [MARKS] [h] has reached, 0 to 6. The cairn changes at each. */
    fun stage(h: Habit): Int = MARKS.count { it <= days(h) }

    /** The next mark ahead of [h], or null past the last. */
    fun next(h: Habit): Int? = MARKS.firstOrNull { it > days(h) }

    /** True when [h] is a quit habit not yet confirmed or slipped on [day]. */
    fun open(h: Habit, day: LocalDate): Boolean = h.quit && day !in h.doneOn && day !in h.slipped

    /** Why the day cannot be confirmed at [at], or null: confirming waits for the evening. */
    fun blockedConfirm(s: GameState, at: LocalTime): String? =
        if (Rhythms.evenTime(s, at)) null else "Confirm it from ${hhmm(Rhythms.CLOSE_OPENS)}"

    /**
     * The owner confirms the quit habit [id] was kept: "Not today". It counts for the owner's day, so
     * a confirm at 01:00 before their day starts keeps the evening before. It needs the evening
     * ([Rhythms.evenTime]) and pays as [Actions.checkHabit] does for a normal habit.
     */
    fun confirm(s: GameState, id: String, date: LocalDate, at: LocalTime, now: Long? = null): GameState {
        val h = s.habits.firstOrNull { it.id == id && it.quit } ?: return s
        val day = Rhythms.day(s, date, at)
        if (blockedConfirm(s, at) != null || !open(h, day)) return s
        return Actions.keep(s, id, day, at, now)
    }

    /**
     * The owner slipped on the quit habit [id]: the owner's day is marked not kept, and nothing else
     * changes. It can be said at any hour; a day already confirmed stays kept.
     */
    fun slip(s: GameState, id: String, date: LocalDate, at: LocalTime): GameState {
        val day = Rhythms.day(s, date, at)
        val h = s.habits.firstOrNull { it.id == id && it.quit } ?: return s
        if (!open(h, day)) return s
        return s.copy(habits = s.habits.map { if (it.id == id) it.copy(slipped = it.slipped + day) else it })
    }

    /** Urges of [h] held on [day]. */
    fun held(h: Habit, day: LocalDate): Int = if (h.urges.day == day) h.urges.held else 0

    /** Starts the urge timer for the quit habit [id]. A second start while one runs is ignored. */
    fun startUrge(s: GameState, id: String, now: Long, date: LocalDate, at: LocalTime): GameState {
        if (s.urge != null || s.habits.none { it.id == id && it.quit }) return s
        return s.copy(urge = Urge(id, now, Rhythms.day(s, date, at)))
    }

    /**
     * The urge timer at [now]: null while it still runs. Held to the end, it counts for its day and
     * pays [URGE_REWARD] up to [URGE_CAP] times that day. [stopped] before the end, it ends and costs
     * nothing.
     */
    fun settleUrge(s: GameState, now: Long, stopped: Boolean): GameState? {
        val u = s.urge ?: return null
        if (now < u.endsAt) return if (stopped) s.copy(urge = null) else null
        val h = s.habits.firstOrNull { it.id == u.habit } ?: return s.copy(urge = null)
        val n = held(h, u.day)
        val counted = s.copy(urge = null, habits = s.habits.map { if (it.id == h.id) it.copy(urges = Urges(u.day, n + 1)) else it })
        return if (n < URGE_CAP) Piles.receive(counted, URGE_REWARD) else counted
    }

    /**
     * [h] as the rules keep it: a quit habit is daily, untimed, without a goal or routine, and names
     * a normal habit of [s] as its replacement or none. A normal habit carries none of a quit
     * habit's fields.
     */
    fun shape(s: GameState, h: Habit): Habit {
        if (!h.quit) return h.copy(replacement = null, slipped = emptySet(), urges = Urges())
        val r = h.replacement?.takeIf { id -> id != h.id && s.habits.any { it.id == id && !it.quit } }
        return h.copy(schedule = Schedule.Daily, window = null, goal = null, routine = null, grown = 0, replacement = r)
    }

    private fun hhmm(t: LocalTime) = "%02d:%02d".format(t.hour, t.minute)
}

/** The cairn of the quit habit [habit], with its corner on tile ([x], [z]). */
@Serializable
data class Cairn(val habit: String, val x: Int, val z: Int) {
    val cx: Float get() = x + Cairns.SIZE / 2f
    val cz: Float get() = z + Cairns.SIZE / 2f
}

/**
 * Each quit habit's place in the village: a cairn that gains a stone for every kept day and changes
 * at each of [Quits.MARKS]. It stands on its own tiles like a keepsake, so nothing is built over it,
 * and the owner can move it. A village with no free spot leaves the habit without one until a
 * later save finds room; the habit works the same.
 */
object Cairns {
    /** Tiles across. */
    const val SIZE = 2

    /** Tiles in front of the Hearth's middle that a new cairn looks for, where the camera sees it. */
    private const val AHEAD = 5

    fun of(s: GameState, habitId: String): Cairn? = s.cairns.firstOrNull { it.habit == habitId }

    /** The cairn standing on tile ([x], [z]), or null. */
    fun at(s: GameState, x: Int, z: Int): Cairn? = s.cairns.firstOrNull { x in it.x until it.x + SIZE && z in it.z until it.z + SIZE }

    /** After habits change: every quit habit gets a cairn where one fits, and a cairn whose habit is gone goes with it. */
    fun settle(s: GameState): GameState {
        val quits = s.habits.filter { it.quit }.map { it.id }.toSet()
        var next = if (s.cairns.all { it.habit in quits }) s else s.copy(cairns = s.cairns.filter { it.habit in quits })
        for (id in quits) {
            if (of(next, id) != null) continue
            val (x, z) = spot(next) ?: continue
            next = next.copy(cairns = next.cairns + Cairn(id, x, z))
        }
        return next
    }

    /** The free spot for a new cairn nearest a point in front of the Hearth, one with grass round it first. */
    fun spot(s: GameState): Pair<Int, Int>? {
        val level = Village.hearth(s)
        val lo = Village.openStart(level)
        val hi = Village.openEnd(level) - SIZE
        val hall = s.buildings.firstOrNull { it.kind == Kind.Hall }
        val tx = hall?.cx ?: (Village.SIZE / 2f)
        val tz = (hall?.cz ?: (Village.SIZE / 2f)) + AHEAD
        val free = (lo..hi).flatMap { x -> (lo..hi).map { z -> x to z } }.filter { (x, z) -> Village.fits(s, SIZE, x, z) }
        fun near(p: Pair<Int, Int>): Float {
            val dx = p.first + SIZE / 2f - tx
            val dz = p.second + SIZE / 2f - tz
            return dx * dx + dz * dz + p.first * 0.001f
        }
        return free.filter { (x, z) -> Village.roomy(s, SIZE, x, z) }.minByOrNull(::near) ?: free.minByOrNull(::near)
    }

    /** True when [c] could stand with its corner on ([x], [z]). */
    fun fits(s: GameState, c: Cairn, x: Int, z: Int): Boolean = Village.fits(s.copy(cairns = s.cairns - c), SIZE, x, z)

    /** Moves the cairn of [habitId] so its corner is on ([x], [z]). Null when it does not fit. */
    fun move(s: GameState, habitId: String, x: Int, z: Int): GameState? {
        val c = of(s, habitId) ?: return null
        if (!fits(s, c, x, z)) return null
        return s.copy(cairns = s.cairns.map { if (it == c) it.copy(x = x, z = z) else it })
    }

    /**
     * A building the size of [c] at its place, for the code that seats a habit's villager at its
     * home ([Villagers]). It is never part of the village; its kind only gives it the cairn's size.
     */
    fun standIn(c: Cairn): Building = Building(STAND_IN_ID, Kind.Farm, 1, c.x, c.z)

    /** No real building has this id; ids start at 1. */
    const val STAND_IN_ID = -1
}
