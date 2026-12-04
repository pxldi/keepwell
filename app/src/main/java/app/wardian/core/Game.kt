@file:UseSerializers(DaySerializer::class, TimeSerializer::class)

package app.wardian.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

/** How often a habit is due. The serial names are part of the save format: never rename them. */
@Serializable
sealed interface Schedule {
    @Serializable
    @SerialName("daily")
    data object Daily : Schedule

    @Serializable
    @SerialName("per-week")
    data class TimesPerWeek(val times: Int) : Schedule
}

@Serializable
data class Habit(
    val id: String,
    val name: String,
    val schedule: Schedule = Schedule.Daily,
    /** The version that still counts on a bad day, e.g. "1 page". */
    val smallestVersion: String? = null,
    val doneOn: Set<LocalDate> = emptySet(),
    /** The time of day to be reminded, or null for no reminder. */
    val remindAt: LocalTime? = null,
)

@Serializable
data class Step(val text: String, val done: Boolean = false)

/** A dreaded one-off task, split into steps so the first one is small enough to start. */
@Serializable
data class Task(val id: String, val name: String, val steps: List<Step>) {
    val nextStep: Step? get() = steps.firstOrNull { !it.done }
    val isDone: Boolean get() = steps.all { it.done }
}

data class ShopItem(val id: String, val name: String, val price: Int, val unlockLevel: Int = 1)

/** Growth is the item's process state; it advances with days the owner showed up, never by paying. */
@Serializable
enum class Growth { Seed, Sprout, Grown, Flowering }

@Serializable
data class Placed(val itemId: String, val x: Float, val y: Float, val growth: Growth = Growth.Seed, val activeDays: Int = 0)

@Serializable
enum class Mood { Content, Curious, Curled }

data class FocusResult(val minutesDone: Int, val minutesPlanned: Int) {
    val finished: Boolean get() = minutesDone >= minutesPlanned
}

/**
 * A running focus session. Times are epoch milliseconds and the session is saved, so it keeps
 * counting while the phone sleeps or the app is killed, and pays out when the app next runs.
 */
@Serializable
data class FocusSession(val minutes: Int, val startedAt: Long) {
    val endsAt: Long get() = startedAt + minutes * 60_000L

    fun secondsLeft(now: Long): Int = ((endsAt - now + 999) / 1000).coerceAtLeast(0).toInt()
}

@Serializable
data class GameState(
    val balance: Int = 0,
    val xp: Int = 0,
    val habits: List<Habit> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val world: List<Placed> = emptyList(),
    val mood: Mood = Mood.Content,
    val activeDays: Set<LocalDate> = emptySet(),
    val focus: FocusSession? = null,
)

/**
 * The rules. Every function is pure so the numbers can be tuned and tested without a device.
 * Principle from PRODUCT.md: nothing earned is ever taken away, so no rule lowers the balance
 * except buying.
 */
object Rules {
    const val HABIT_BASE = 10
    const val MOMENTUM_CAP = 10
    const val COMEBACK_BONUS = 5
    const val START_BONUS = 3
    const val STEP_REWARD = 5
    const val FOCUS_FINISH_BONUS_PERCENT = 20

    /** Days kept in the 14 days before [day]. A miss dents it by one; it never drops to zero at once. */
    fun momentum(habit: Habit, day: LocalDate): Int =
        (1..14).count { habit.doneOn.contains(day.minusDays(it.toLong())) }.coerceAtMost(MOMENTUM_CAP)

    fun isDue(habit: Habit, day: LocalDate): Boolean = when (val s = habit.schedule) {
        Schedule.Daily -> true
        is Schedule.TimesPerWeek -> {
            val monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            habit.doneOn.count { !it.isBefore(monday) && !it.isAfter(day) } < s.times
        }
    }

    /** A reminder only speaks for a habit still due that day, so a kept habit stays quiet. */
    fun shouldRemind(habit: Habit, day: LocalDate): Boolean =
        habit.remindAt != null && day !in habit.doneOn && isDue(habit, day)

    /** The first moment after [now] that shows [at] on the clock; on a day that skips it, the system's shifted time. */
    fun nextReminder(at: LocalTime, now: ZonedDateTime): ZonedDateTime {
        val today = ZonedDateTime.of(now.toLocalDate(), at, now.zone)
        return if (today.isAfter(now)) today else ZonedDateTime.of(now.toLocalDate().plusDays(1), at, now.zone)
    }

    /** The day after a miss pays extra: showing up again is the behaviour worth rewarding most. */
    fun habitReward(habit: Habit, day: LocalDate): Int {
        val missedYesterday = habit.schedule == Schedule.Daily &&
            habit.doneOn.isNotEmpty() && !habit.doneOn.contains(day.minusDays(1))
        return HABIT_BASE + momentum(habit, day) + if (missedYesterday) COMEBACK_BONUS else 0
    }

    fun level(xp: Int): Int {
        var level = 1
        var need = 60
        var left = xp
        while (left >= need) { left -= need; level++; need += 40 }
        return level
    }

    /** Leaving early keeps the minutes at half rate and curls the companion up; nothing is confiscated. */
    fun focusReward(r: FocusResult): Int {
        val minutes = r.minutesDone.coerceAtMost(r.minutesPlanned)
        return if (r.finished) minutes + minutes * FOCUS_FINISH_BONUS_PERCENT / 100 else minutes / 2
    }

    /**
     * What [f] has earned at [now]: null while it still runs. A session past its end counts as
     * held even if the owner left after the end; [left] before the end pays the minutes done.
     */
    fun settleFocus(f: FocusSession, now: Long, left: Boolean): FocusResult? {
        if (now >= f.endsAt) return FocusResult(f.minutes, f.minutes)
        if (!left) return null
        val done = ((now - f.startedAt) / 60_000L).toInt().coerceIn(0, f.minutes)
        return FocusResult(done, f.minutes)
    }

    fun growthFor(activeDays: Int): Growth = when {
        activeDays >= 14 -> Growth.Flowering
        activeDays >= 6 -> Growth.Grown
        activeDays >= 2 -> Growth.Sprout
        else -> Growth.Seed
    }
}

/** State transitions, one per player action. */
object Actions {
    private fun markActive(s: GameState, day: LocalDate): GameState {
        if (day in s.activeDays) return s
        val world = s.world.map { p -> (p.activeDays + 1).let { d -> p.copy(activeDays = d, growth = Rules.growthFor(d)) } }
        return s.copy(activeDays = s.activeDays + day, world = world)
    }

    fun checkHabit(s: GameState, habitId: String, day: LocalDate): GameState {
        val habit = s.habits.firstOrNull { it.id == habitId } ?: return s
        if (day in habit.doneOn) return s
        val reward = Rules.habitReward(habit, day)
        val habits = s.habits.map { if (it.id == habitId) it.copy(doneOn = it.doneOn + day) else it }
        return markActive(s.copy(balance = s.balance + reward, xp = s.xp + 5, habits = habits, mood = Mood.Content), day)
    }

    /** Pressing "just 2 minutes" pays before any work is done: starting is the hard part. */
    fun startTask(s: GameState, day: LocalDate): GameState =
        markActive(s.copy(balance = s.balance + Rules.START_BONUS, mood = Mood.Curious), day)

    fun completeStep(s: GameState, taskId: String, day: LocalDate): GameState {
        val task = s.tasks.firstOrNull { it.id == taskId } ?: return s
        val idx = task.steps.indexOfFirst { !it.done }
        if (idx < 0) return s
        val steps = task.steps.mapIndexed { i, st -> if (i == idx) st.copy(done = true) else st }
        val tasks = s.tasks.map { if (it.id == taskId) it.copy(steps = steps) else it }
        return markActive(s.copy(balance = s.balance + Rules.STEP_REWARD, xp = s.xp + 3, tasks = tasks, mood = Mood.Content), day)
    }

    /** A second start while one runs is ignored, so a double tap cannot reset the clock. */
    fun startFocus(s: GameState, minutes: Int, now: Long): GameState =
        if (s.focus != null || minutes <= 0) s else s.copy(focus = FocusSession(minutes, now))

    fun finishFocus(s: GameState, result: FocusResult, day: LocalDate): GameState {
        val next = s.copy(
            focus = null,
            balance = s.balance + Rules.focusReward(result),
            xp = s.xp + result.minutesDone,
            mood = if (result.finished) Mood.Content else Mood.Curled,
        )
        return if (result.minutesDone > 0) markActive(next, day) else next
    }

    /** Returns null when the owner cannot afford the item or has not reached its level. */
    fun buy(s: GameState, item: ShopItem, x: Float, y: Float): GameState? {
        if (s.balance < item.price || Rules.level(s.xp) < item.unlockLevel) return null
        return s.copy(balance = s.balance - item.price, world = s.world + Placed(item.id, x, y))
    }

    fun move(s: GameState, index: Int, x: Float, y: Float): GameState =
        s.copy(world = s.world.mapIndexed { i, p -> if (i == index) p.copy(x = x, y = y) else p })

    // Editing. None of these touch the balance, xp or the world: a deleted habit keeps
    // everything it already earned.

    fun saveHabit(s: GameState, habit: Habit): GameState {
        val old = s.habits.firstOrNull { it.id == habit.id }
            ?: return s.copy(habits = s.habits + habit.copy(name = habit.name.trim()))
        // The editor never carries history: the days already done stay with the habit.
        val kept = habit.copy(name = habit.name.trim(), doneOn = old.doneOn)
        return s.copy(habits = s.habits.map { if (it.id == habit.id) kept else it })
    }

    fun deleteHabit(s: GameState, id: String): GameState = s.copy(habits = s.habits.filterNot { it.id == id })

    /** Blank steps are dropped; a task needs a name and at least one step. */
    fun saveTask(s: GameState, task: Task): GameState {
        val clean = task.copy(name = task.name.trim(), steps = task.steps.map { it.copy(text = it.text.trim()) }.filter { it.text.isNotEmpty() })
        if (clean.name.isEmpty() || clean.steps.isEmpty()) return s
        return if (s.tasks.any { it.id == task.id }) s.copy(tasks = s.tasks.map { if (it.id == task.id) clean else it })
        else s.copy(tasks = s.tasks + clean)
    }

    fun deleteTask(s: GameState, id: String): GameState = s.copy(tasks = s.tasks.filterNot { it.id == id })

    /** The now-task is the first unfinished one; pinning moves a task to the front. */
    fun pinTask(s: GameState, id: String): GameState {
        val task = s.tasks.firstOrNull { it.id == id } ?: return s
        return s.copy(tasks = listOf(task) + s.tasks.filterNot { it.id == id })
    }
}
