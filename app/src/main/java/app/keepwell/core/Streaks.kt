package app.keepwell.core

import java.time.LocalDate

/**
 * The runs of days kept in a row that the game marks with a flare and a chime: 3, 7, 14 and 30
 * days, then every 30 after. A run is counted as [Chronicle.run] counts it, back from the day.
 */
object Streaks {
    val MARKS = listOf(3, 7, 14, 30)

    /** The run [h] reaches on [day] when it is one to mark, or null. A quit habit has no run ([Quits]). */
    fun milestone(h: Habit, day: LocalDate): Int? {
        if (h.quit || day !in h.doneOn) return null
        val run = Chronicle.run(h, day)
        return run.takeIf { it in MARKS || (it > MARKS.last() && it % MARKS.last() == 0) }
    }
}
