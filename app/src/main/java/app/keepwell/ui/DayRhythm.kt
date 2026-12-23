package app.keepwell.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.keepwell.core.Evening
import app.keepwell.core.Habit
import app.keepwell.core.Open
import app.keepwell.core.Quits
import app.keepwell.core.Rhythms
import androidx.compose.foundation.layout.Arrangement
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.GhostButton
import app.keepwell.ui.kit.EventTray
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwIcon
import app.keepwell.core.DayCall
import app.keepwell.ui.kit.KwStepper
import app.keepwell.ui.kit.KwToggle
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.MarkState
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.SheetFoot
import app.keepwell.ui.kit.KeptMark
import app.keepwell.ui.kit.rowCard
import java.time.LocalTime

/** The tray under the profile from 18:00 that opens the evening close. */
@Composable
fun EveningTray(e: Evening, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    EventTray(
        KwIcon.Day, "Evening", if (e.due == 0) "A day of rest" else "${e.kept.size}/${e.due} kept",
        expanded = true, onToggle = onOpen,
        modifier = modifier.semantics { role = Role.Button; contentDescription = "Open the evening summary" },
    )
}

/**
 * The evening close: what the day's deeds built, the habits kept and still open, and what else waits
 * in the village. The owner opens it from its tray; once closed it does not come back that evening.
 */
@Composable
fun EveningSheet(
    evening: Evening?,
    visible: Boolean,
    onClose: () -> Unit,
    onToday: () -> Unit = {},
    onBattle: () -> Unit = {},
    onCollect: () -> Unit = {},
    /** "Not today" on a quit habit ([app.keepwell.core.Quits.confirm]). */
    onNotToday: (String) -> Unit = {},
    /** "I slipped" on a quit habit ([app.keepwell.core.Quits.slip]). */
    onSlip: (String) -> Unit = {},
) {
    // The last close shown stays drawn while the sheet slides away.
    var shown by remember { mutableStateOf(evening) }
    if (evening != null) shown = evening
    val e = shown
    Sheet(
        visible && e != null, onClose, "This evening",
        bottomBar = { SheetFoot { KwButton("Back to the village", onClose, Modifier.weight(1f)) } },
    ) {
        if (e == null) return@Sheet
        Note(e.line, Modifier.padding(top = 12.dp, start = 4.dp, end = 4.dp))
        if (e.built.isNotEmpty()) {
            SectionLabel("Built today")
            for (b in e.built) TapRow(null, Modifier.padding(vertical = 3.dp)) {
                Medal(KwIcon.Build)
                RowText(b.replaceFirstChar { it.uppercase() }, null, Modifier.weight(1f))
            }
        }
        if (e.kept.isNotEmpty()) {
            SectionLabel("Kept")
            for (h in e.kept) TapRow(null, Modifier.padding(vertical = 3.dp)) {
                KeptMark(MarkState.Kept, size = 30.dp)
                RowText(h.name, null, Modifier.weight(1f))
            }
        }
        if (e.quits.isNotEmpty()) {
            SectionLabel("How did today go?")
            for (h in e.quits) {
                TapRow(null, Modifier.padding(top = 3.dp)) {
                    KeptMark(MarkState.Open, size = 30.dp)
                    val n = Quits.days(h)
                    RowText(h.name, "$n ${if (n == 1) "day" else "days"} without", Modifier.weight(1f))
                }
                Row(
                    Modifier.fillMaxWidth().padding(start = 44.dp, bottom = 3.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KwButton(
                        "Not today", { onNotToday(h.id) }, Modifier.weight(1f).semantics { role = Role.Button },
                        tone = ButtonTone.Sun, size = ButtonSize.Small,
                    )
                    GhostButton("I slipped", { onSlip(h.id) }, Modifier.semantics { role = Role.Button }, color = KwColors.InkMuted)
                }
            }
        }
        if (e.left.isNotEmpty()) {
            SectionLabel("Still open")
            for (h in e.left) TapRow(onToday, Modifier.padding(vertical = 3.dp), clickLabel = "Open today") {
                KeptMark(MarkState.Open, size = 30.dp)
                RowText(h.name, window(h), Modifier.weight(1f))
            }
        }
        if (e.open.isNotEmpty()) {
            SectionLabel("In the village")
            for (o in e.open) when (o) {
                Open.Defence -> TapRow(onBattle, Modifier.padding(vertical = 3.dp), clickLabel = "Open the map") {
                    Medal(KwIcon.Defend)
                    RowText("Today's defence", "Still pays", Modifier.weight(1f))
                }
                Open.Piles -> TapRow(onCollect, Modifier.padding(vertical = 3.dp), clickLabel = "Collect the piles") {
                    Medal(KwIcon.Food)
                    RowText("Piles to collect", "Tap to collect them", Modifier.weight(1f))
                }
            }
        }
    }
}

/** "Opens 21:45" or "Until 22:15" for a timed habit, null for any other. */
private fun window(h: Habit): String? {
    val w = h.window ?: return null
    return if (LocalTime.now().isBefore(w.opens)) "Opens ${clockText(w.opens)}" else "Until ${clockText(w.closes)}"
}

/** The "My day starts at" row of the settings: 00:00 to 06:00 by the hour. */
@Composable
fun DayStartsRow(starts: LocalTime, onChange: (LocalTime) -> Unit) {
    val i = Rhythms.STARTS.indexOf(starts).coerceAtLeast(0)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).rowCard().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText("My day starts at", style = Kw.type.title.copy(color = KwColors.Ink))
            BasicText("Until then the village shows the day before.", style = Kw.type.body.copy(color = KwColors.InkSoft))
        }
        KwStepper(
            clockText(Rhythms.STARTS[i]),
            onDecrement = { onChange(Rhythms.STARTS[(i - 1).coerceAtLeast(0)]) },
            onIncrement = { onChange(Rhythms.STARTS[(i + 1).coerceAtMost(Rhythms.STARTS.lastIndex)]) },
            canDecrement = i > 0,
            canIncrement = i < Rhythms.STARTS.lastIndex,
        )
    }
}

/** The one daily reminder in the settings ([app.keepwell.core.DayCall]): off, or an hour of the day. */
@Composable
fun CallRow(at: LocalTime?, onChange: (LocalTime?) -> Unit) {
    val ask = rememberNotifyAsk()
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).rowCard().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                BasicText("One reminder a day", style = Kw.type.title.copy(color = KwColors.Ink))
                BasicText("Only when a habit is open or a gift waits.", style = Kw.type.body.copy(color = KwColors.InkSoft))
            }
            KwToggle(at != null, { on -> if (on) { ask(); onChange(DayCall.EVENING) } else onChange(null) })
        }
        if (at != null) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText("At", Modifier.weight(1f), style = Kw.type.body.copy(color = KwColors.InkSoft))
            KwStepper(clockText(at), onDecrement = { onChange(at.minusHours(1)) }, onIncrement = { onChange(at.plusHours(1)) }, canDecrement = true, canIncrement = true)
        }
    }
}
