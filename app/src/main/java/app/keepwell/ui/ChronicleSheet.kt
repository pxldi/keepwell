package app.keepwell.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.keepwell.core.Week
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.SheetFoot
import java.time.format.DateTimeFormatter

/**
 * The weekly chronicle: last week's habits, the longest run, what was built and taken. It opens by
 * itself on the first open of a week and one tap closes it.
 */
@Composable
fun ChronicleSheet(week: Week?, onClose: () -> Unit) {
    // The last week shown stays drawn while the sheet slides away.
    var shown by remember { mutableStateOf(week) }
    if (week != null) shown = week
    val w = shown
    val from = w?.monday?.minusDays(7)?.format(DateTimeFormatter.ofPattern("d MMM"))
    Sheet(
        week != null, onClose, "The week's chronicle",
        bottomBar = { SheetFoot { KwButton("On to this week", onClose, Modifier.weight(1f)) } },
    ) {
        if (w == null) return@Sheet
        Note("The week from $from, as the village's scribe wrote it down.", Modifier.padding(top = 12.dp, start = 4.dp, end = 4.dp))
        SectionLabel("Habits")
        Column {
            for (h in w.habits) TapRow(null, Modifier.padding(vertical = 3.dp)) {
                Medal(h.habit.yields.icon)
                RowText(h.habit.name, h.line, Modifier.weight(1f), titleColor = if (h.kept == 0) KwColors.InkFaint else KwColors.Ink)
                Seals(h.kept, h.asked)
            }
        }
        w.longest?.let { (h, n) -> Note("Longest run: ${h.name}, $n days in a row.", Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp)) }
        if (w.built.isNotEmpty() || w.taken.isNotEmpty() || w.banners > 0 || w.keepsakes.isNotEmpty()) {
            SectionLabel("In the village")
            if (w.built.isNotEmpty()) TapRow(null, Modifier.padding(vertical = 3.dp)) {
                Medal(KwIcon.Build)
                RowText("Built", w.built.joinToString(", ").replaceFirstChar { it.uppercase() }, Modifier.weight(1f))
            }
            if (w.taken.isNotEmpty()) TapRow(null, Modifier.padding(vertical = 3.dp)) {
                Medal(KwIcon.Victory)
                RowText("Taken", w.taken.joinToString(", "), Modifier.weight(1f))
            }
            if (w.banners > 0) TapRow(null, Modifier.padding(vertical = 3.dp)) {
                Medal(KwIcon.Defend)
                RowText("Defences held", if (w.banners == 1) "One banner won" else "${w.banners} banners won", Modifier.weight(1f))
            }
            if (w.keepsakes.isNotEmpty()) TapRow(null, Modifier.padding(vertical = 3.dp)) {
                Medal(KwIcon.Statue)
                RowText("Keepsakes", w.keepsakes.joinToString(", ").replaceFirstChar { it.uppercase() }, Modifier.weight(1f))
            }
        }
    }
}

/** "5/7" in the ink of the habit list. */
@Composable
private fun Seals(kept: Int, asked: Int) {
    RowText("$kept/$asked", null, titleColor = if (kept >= asked) KwColors.Ink else KwColors.InkMuted)
}
