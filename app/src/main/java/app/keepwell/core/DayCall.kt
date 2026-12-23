package app.keepwell.core

import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** What the daily reminder says, and the habits it can keep from its buttons. */
data class Call(val title: String, val text: String, val keep: List<Habit> = emptyList())

/**
 * The one reminder a day for the whole village, at a time the owner picked at the welcome or in the
 * settings ([Rhythm.call]). It speaks only when there is something to do: a habit still open or a
 * gift to open. It never counts what was missed, and it goes quiet by itself when nobody answers.
 */
object DayCall {
    /** The times the welcome offers. The settings move by the hour. */
    val MORNING: LocalTime = LocalTime.of(8, 0)
    val EVENING: LocalTime = LocalTime.of(20, 0)

    /** After this many days without a keep the reminder comes once a week and no longer each day. */
    const val QUIET_AFTER = 5

    /** The most habits the reminder has buttons for; Android shows no more than three. */
    const val BUTTONS = 3

    fun set(s: GameState, at: LocalTime?): GameState = s.copy(rhythm = s.rhythm.copy(call = at?.withSecond(0)?.withNano(0)))

    /** What to say on [date] at [at], or null to stay quiet. A quit habit's name is never in it. */
    fun of(s: GameState, date: LocalDate, at: LocalTime): Call? {
        if (s.habits.isEmpty() || Onboarding.active(s)) return null
        val away = s.activeDays.maxOrNull()?.let { ChronoUnit.DAYS.between(it, date).toInt() } ?: 0
        if (away > QUIET_AFTER && away % 7 != 0) return null
        val open = s.habits.filter { !it.quit && Homes.day(it, date, at) == HabitDay.Open }
        val keep = open.filter { it.window == null }.take(BUTTONS)
        if (away > QUIET_AFTER) return Call("The village is still here", if (GiftRules.returning(s, date)) "Nothing was lost. One habit brings a gift." else "Nothing was lost. One habit is enough to start again.", keep)
        return when {
            open.isNotEmpty() -> Call(
                if (open.size == 1) "${open[0].name.trim()} is still open" else "${open.size} habits still open",
                listOfNotNull(
                    if (open.size > 1) names(open) else null,
                    if (s.gifts.last != date) "A full day brings a gift." else null,
                ).joinToString(" ").ifEmpty { "There is time left today." },
                keep,
            )
            s.gifts.waiting > 0 -> Call("A gift is waiting", "It came for a full day. Nothing is left to do.")
            s.habits.any { it.quit && Quits.open(it, date) } && !at.isBefore(Rhythms.CLOSE_OPENS) -> Call("Keepwell", "Time for the evening check.")
            else -> null
        }
    }

    private fun names(open: List<Habit>): String {
        val n = open.map { it.name.trim() }
        return if (n.size <= 3) n.dropLast(1).joinToString(", ") + " and " + n.last() + "." else n.take(2).joinToString(", ") + " and ${n.size - 2} more."
    }
}
