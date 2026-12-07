@file:UseSerializers(DaySerializer::class)

package app.keepwell.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate

/**
 * The screen lock's settings: whether it is on, the apps it locks (package names) and the minutes
 * of those apps each kept habit banks for the day.
 */
@Serializable
data class LockSettings(
    val on: Boolean = false,
    val apps: Set<String> = emptySet(),
    val perHabit: Int = ScreenLock.PER_HABIT,
) {
    /** True when the lock is on and locks at least one app. */
    val holds: Boolean get() = on && apps.isNotEmpty()
}

/**
 * The settings in force and a change that waits for the next day. A change that loosens the lock
 * (turning it off, removing an app, more minutes per habit) waits in [next] until [from]. [since]
 * is when the lock began to hold an app (epoch milliseconds), which opens [ScreenLock.GRACE_MS].
 */
@Serializable
data class LockPlan(
    val active: LockSettings = LockSettings(),
    val next: LockSettings? = null,
    val from: LocalDate? = null,
    val since: Long? = null,
) {
    /** The settings in force on [day]. */
    fun on(day: LocalDate): LockSettings = if (next != null && from != null && !day.isBefore(from)) next else active

    /** The plan with a waiting change taken in once its day has come. */
    fun settled(day: LocalDate): LockPlan =
        if (next != null && from != null && !day.isBefore(from)) LockPlan(next, since = since.takeIf { next.holds }) else this

    /** What the settings screen shows: the settings the owner last asked for. */
    val wanted: LockSettings get() = next ?: active
}

/**
 * The day's habits as the app last wrote them down for the lock, which runs while the app may not.
 * [open] marks a habit due and not kept on [day].
 */
data class Snapshot(val day: LocalDate?, val kept: Set<String>, val habits: List<Entry>) {
    data class Entry(val id: String, val name: String, val open: Boolean)

    /**
     * Habits kept on [today] and the names of those still open, counting [inbox]: habits kept from a
     * reminder that the app has not taken in yet. A snapshot from an earlier day counts nothing kept.
     */
    fun on(today: LocalDate, inbox: Set<String>): Pair<Int, List<String>> {
        val known = habits.map { it.id }.toSet()
        val fresh = day == today
        val kept = (if (fresh) kept else emptySet()) + inbox.filter { it in known }
        val open = habits.filter { it.id !in kept && (!fresh || it.open) }.map { it.name }
        return kept.size to open
    }

    companion object {
        fun of(habits: List<Habit>, day: LocalDate) = Snapshot(
            day, habits.filter { day in it.doneOn }.map { it.id }.toSet(),
            // The lock shows over other apps, so a quit habit is never named or listed there.
            habits.filter { !it.quit }.map { Entry(it.id, it.name, day !in it.doneOn && Rules.isDue(it, day)) },
        )
    }
}

/** An installed app the owner can lock. */
data class LockableApp(val pkg: String, val label: String)

/** A launch or a leave of one activity, as Android's usage events report them. */
data class UsageEvent(val time: Long, val pkg: String, val cls: String, val kind: Kind) {
    enum class Kind {
        Resumed,
        Paused,
        /** The screen went off, the keyguard came up or the phone shut down: nothing is in front any more. */
        AllClosed,
    }
}

/**
 * Foreground time per app since [dayStart], folded from usage events. [open] holds the activities
 * resumed and not yet paused and when their app came to the front. Events come in batches as the
 * lock polls, so a fold carries on from the last one.
 */
data class Tally(
    val dayStart: Long,
    /** Where the events start. An app whose first event is a pause was in front since then. */
    val from: Long = dayStart,
    val total: Map<String, Long> = emptyMap(),
    val open: Map<String, Open> = emptyMap(),
    val seen: Set<String> = emptySet(),
) {
    data class Open(val since: Long, val classes: Set<String>)

    /** The apps in front now. */
    val inFront: Set<String> get() = open.keys

    fun fold(events: List<UsageEvent>): Tally {
        val total = total.toMutableMap()
        val open = open.toMutableMap()
        val seen = seen.toMutableSet()
        fun close(pkg: String, at: Long, since: Long) {
            val ms = at - maxOf(since, dayStart)
            if (ms > 0) total[pkg] = (total[pkg] ?: 0L) + ms
            open.remove(pkg)
        }
        for (e in events.sortedBy { it.time }) {
            when (e.kind) {
                UsageEvent.Kind.Resumed -> {
                    val o = open[e.pkg]
                    open[e.pkg] = if (o == null) Open(e.time, setOf(e.cls)) else o.copy(classes = o.classes + e.cls)
                }
                UsageEvent.Kind.Paused -> {
                    val o = open[e.pkg]
                    when {
                        o != null && e.cls in o.classes -> {
                            val left = o.classes - e.cls
                            if (left.isEmpty()) close(e.pkg, e.time, o.since) else open[e.pkg] = o.copy(classes = left)
                        }
                        // Resumed before the events start, so it was in front from then.
                        o == null && e.pkg !in seen -> close(e.pkg, e.time, from)
                    }
                }
                UsageEvent.Kind.AllClosed -> for ((pkg, o) in open.toMap()) close(pkg, e.time, o.since)
            }
            seen += e.pkg
        }
        return copy(total = total, open = open, seen = seen)
    }

    /** Milliseconds [apps] were in front since [dayStart], counting an app still in front up to [now]. */
    fun used(apps: Set<String>, now: Long): Long = apps.sumOf { pkg ->
        (total[pkg] ?: 0L) + (open[pkg]?.let { (now - maxOf(it.since, dayStart)).coerceAtLeast(0L) } ?: 0L)
    }

    /**
     * The same tally for the day that starts at [start]: totals start again and the apps in front
     * carry over from the new day's start.
     */
    fun nextDay(start: Long): Tally = Tally(
        dayStart = start, from = start,
        open = open.mapValues { (_, o) -> o.copy(since = maxOf(o.since, start)) },
        seen = open.keys,
    )
}

/**
 * The screen lock's rules. Distracting apps stay locked until habits are kept: each habit kept
 * today banks [LockSettings.perHabit] minutes, a held focus session banks half its minutes, and
 * every day starts at zero. All pure, so the numbers can be tested without a device.
 */
object ScreenLock {
    const val PER_HABIT = 20
    const val MIN_PER_HABIT = 10
    const val MAX_PER_HABIT = 30
    const val STEP = 5

    /**
     * For this long after the lock begins to hold an app, every change applies at once, so a
     * curious tap or a wrong app can be taken back. After it, loosening waits for the next day.
     */
    const val GRACE_MS = 10 * 60_000L

    /** The warning comes when this little is left. */
    const val WARN_MS = 60_000L

    /** Minutes banked today. */
    fun bank(kept: Int, perHabit: Int, focusMinutes: Int): Int = kept * perHabit + focusMinutes / 2

    /** Milliseconds left of the bank, never below zero. */
    fun remaining(bankMinutes: Int, usedMs: Long): Long = (bankMinutes * 60_000L - usedMs).coerceAtLeast(0L)

    /** Habits kept on [day]. */
    fun kept(habits: List<Habit>, day: LocalDate): Int = habits.count { day in it.doneOn }

    /** Habits still open on [day]: due and not kept yet. */
    fun open(habits: List<Habit>, day: LocalDate): List<Habit> = habits.filter { !it.quit && day !in it.doneOn && Rules.isDue(it, day) }

    /**
     * The plan after the owner asks for [wanted] on [day] at [at] (epoch milliseconds). Whatever
     * makes the lock stricter applies at once; whatever loosens it waits for the next day, so a weak
     * moment cannot undo it. While the lock holds no app, or within [GRACE_MS] of it beginning to
     * hold one, nothing is held yet, so every change applies at once.
     */
    fun change(plan: LockPlan, wanted: LockSettings, day: LocalDate, at: Long = 0L): LockPlan {
        val now = plan.on(day)
        val perHabit = wanted.perHabit.coerceIn(MIN_PER_HABIT, MAX_PER_HABIT)
        val w = wanted.copy(perHabit = perHabit)
        if (!now.holds || graceLeft(plan, day, at) > 0) {
            val since = when {
                !w.holds -> null
                now.holds -> plan.since
                else -> at
            }
            return LockPlan(w, since = since)
        }
        val strict = LockSettings(on = true, apps = now.apps + w.apps, perHabit = minOf(now.perHabit, perHabit))
        return if (strict == w) LockPlan(w, since = plan.since) else LockPlan(strict, w, day.plusDays(1), plan.since)
    }

    /** Milliseconds left at [at] in which every change still applies at once; 0 once the lock is binding. */
    fun graceLeft(plan: LockPlan, day: LocalDate, at: Long): Long {
        val since = plan.since ?: return 0L
        if (!plan.on(day).holds || at < since) return 0L
        return (since + GRACE_MS - at).coerceAtLeast(0L)
    }

    /** True when part of what the owner asked for waits for the next day. */
    fun waiting(plan: LockPlan, day: LocalDate): Boolean = plan.settled(day).next != null
}
