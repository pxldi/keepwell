package app.keepwell.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import app.keepwell.core.Habit
import app.keepwell.core.Rules
import app.keepwell.core.Schedule
import app.keepwell.ui.kit.FieldLabel
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.SealState
import app.keepwell.ui.kit.WaxSeal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/** Weeks shown in a habit's history, the current one last. */
private const val WEEKS = 8

/**
 * The last eight weeks of one habit as rows of seals, Monday to Sunday, and its momentum in words.
 * It shows the record the reward is worked out from, so the number on the row can be checked.
 */
@Composable
fun HabitHistory(h: Habit, today: LocalDate) {
    FieldLabel("The last eight weeks")
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val times = (h.schedule as? Schedule.TimesPerWeek)?.times
    val label = DateTimeFormatter.ofPattern("d MMM")
    Column(Modifier.fillMaxWidth().padding(start = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (w in WEEKS - 1 downTo 0) {
            val start = monday.minusWeeks(w.toLong())
            val days = (0L..6L).map { start.plusDays(it) }
            val kept = days.count { it in h.doneOn }
            val goal = times ?: 7
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.clearAndSetSemantics { contentDescription = "Week of ${start.format(label)}: kept $kept of $goal" },
            ) {
                BasicText(start.format(label), Modifier.width(52.dp), style = Kw.type.bodySmall.copy(color = KwColors.InkMuted))
                for (d in days) {
                    val state = when {
                        d in h.doneOn -> SealState.Kept
                        d == today -> SealState.Now
                        d.isBefore(today) && times == null -> SealState.Missed
                        else -> SealState.Open
                    }
                    WaxSeal(state, size = 18.dp)
                }
                BasicText(
                    "$kept of $goal", Modifier.padding(start = 6.dp),
                    style = Kw.type.bodySmall.copy(color = if (kept >= goal) KwColors.Ink else KwColors.InkMuted),
                )
            }
        }
    }
    val asked = Rules.asked(h)
    val kept = Rules.keptBefore(h, today).coerceAtMost(asked)
    Note(
        "Momentum ${Rules.momentum(h, today)}: kept $kept of the $asked days it asked for in the last ${Rules.LOOKBACK}, " +
            "so its share of the harvest is ${Rules.momentum(h, today) * Rules.MOMENTUM_PERCENT}% bigger." +
            if (today !in h.doneOn && Rules.comeback(h, today)) " Keeping it today is a comeback and adds ${Rules.COMEBACK_PERCENT}% more." else "",
        Modifier.padding(top = 6.dp, start = 4.dp), small = true,
    )
}
