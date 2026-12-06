package app.keepwell.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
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
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Weeks shown in a habit's history at most, the current one last. */
private const val WEEKS = 8

/** The width of the date column, so the weekday header lines up with the seals. */
private val DateWidth = 52.dp
private val SealSize = 18.dp
private val SealGap = 5.dp

/**
 * Up to eight weeks of one habit as rows of seals, Monday to Sunday, and its momentum in words.
 * It shows the record the reward is worked out from, so the number on the row can be checked. A
 * habit with a start day ([Habit.since]) shows only the weeks since, and no seal before it began.
 */
@Composable
fun HabitHistory(h: Habit, today: LocalDate) {
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val label = DateTimeFormatter.ofPattern("d MMM")
    val weeks = historyWeeks(h, today)
    FieldLabel(if (weeks < WEEKS) "Since ${h.since!!.format(label)}" else "The last eight weeks")
    val times = (h.schedule as? Schedule.TimesPerWeek)?.times
    Column(Modifier.fillMaxWidth().padding(start = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(SealGap), modifier = Modifier.clearAndSetSemantics { }) {
            Spacer(Modifier.width(DateWidth))
            for (d in listOf("M", "T", "W", "T", "F", "S", "S")) {
                BasicText(d, Modifier.width(SealSize), style = Kw.type.bodySmall.copy(color = KwColors.InkMuted, textAlign = TextAlign.Center))
            }
        }
        for (w in weeks - 1 downTo 0) {
            val start = monday.minusWeeks(w.toLong())
            val days = (0L..6L).map { start.plusDays(it) }
            val kept = days.count { it in h.doneOn }
            val goal = weekGoal(h, start)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SealGap),
                modifier = Modifier.clearAndSetSemantics { contentDescription = "Week of ${start.format(label)}: kept $kept of $goal" },
            ) {
                BasicText(start.format(label), Modifier.width(DateWidth), style = Kw.type.bodySmall.copy(color = KwColors.InkMuted))
                for (d in days) {
                    val before = h.since != null && d.isBefore(h.since) && d !in h.doneOn
                    if (before) { Spacer(Modifier.size(SealSize)); continue }
                    val state = when {
                        d in h.doneOn -> SealState.Kept
                        d == today -> SealState.Now
                        d.isBefore(today) && times == null -> SealState.Missed
                        else -> SealState.Open
                    }
                    WaxSeal(state, size = SealSize)
                }
                BasicText(
                    "$kept of $goal", Modifier.padding(start = 6.dp),
                    style = Kw.type.bodySmall.copy(color = if (kept >= goal) KwColors.Ink else KwColors.InkMuted),
                )
            }
        }
    }
    Note(momentumText(h, today), Modifier.padding(top = 6.dp, start = 4.dp), small = true)
}

/** How many weeks the history shows: those since the habit began, at most [WEEKS], at least the current one. */
internal fun historyWeeks(h: Habit, today: LocalDate): Int {
    val since = h.since ?: return WEEKS
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val first = since.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return (ChronoUnit.WEEKS.between(first, monday).toInt() + 1).coerceIn(1, WEEKS)
}

/** What the habit asks of the week starting [monday]: its weekly count, or for a daily habit the days of it that it existed. */
internal fun weekGoal(h: Habit, monday: LocalDate): Int {
    (h.schedule as? Schedule.TimesPerWeek)?.let { return it.times }
    val since = h.since ?: return 7
    return (0L..6L).count { !monday.plusDays(it).isBefore(since) }.coerceAtLeast(1)
}

/**
 * Momentum in words, counted from the habit's start when it is younger than [Rules.LOOKBACK] days.
 * Momentum counts the days before today, so a keep today is said to count from tomorrow.
 */
internal fun momentumText(h: Habit, today: LocalDate): String {
    val m = Rules.momentum(h, today)
    val most = Rules.MOMENTUM_CAP * Rules.MOMENTUM_PERCENT
    val age = h.since?.let { ChronoUnit.DAYS.between(it, today).toInt() }
    val keptToday = today in h.doneOn && m < Rules.MOMENTUM_CAP
    val main = when {
        age != null && age <= 0 ->
            "New today. Momentum counts the days kept before today, so it starts tomorrow. Each day kept makes its share of the harvest bigger, up to $most% more."
        age != null && age < Rules.LOOKBACK -> {
            val kept = Rules.keptBefore(h, today)
            val days = if (age == 1) "the 1 day" else "the $age days"
            val record = if (h.schedule == Schedule.Daily) "kept $kept of $days since it began" else "kept ${times(kept)} in $days since it began"
            "Momentum $m: $record, so its share of the harvest is ${m * Rules.MOMENTUM_PERCENT}% bigger."
        }
        else -> {
            val asked = Rules.asked(h)
            val kept = Rules.keptBefore(h, today).coerceAtMost(asked)
            "Momentum $m: kept $kept of the $asked days it asked for in the last ${Rules.LOOKBACK}, so its share of the harvest is ${m * Rules.MOMENTUM_PERCENT}% bigger."
        }
    }
    val extra = when {
        age != null && age <= 0 -> ""
        keptToday -> " Today's keep counts from tomorrow."
        today !in h.doneOn && Rules.comeback(h, today) -> " Keeping it today is a comeback and adds ${Rules.COMEBACK_PERCENT}% more."
        else -> ""
    }
    return main + extra
}

private fun times(n: Int) = if (n == 1) "once" else "$n times"
