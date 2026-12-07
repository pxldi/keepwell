package app.keepwell.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.keepwell.core.Cairns
import app.keepwell.core.Habit
import app.keepwell.core.Quits
import app.keepwell.core.Rhythms
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.GhostButton
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwFill
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.LabeledProgressBar
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.SealState
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.SheetFoot
import app.keepwell.ui.kit.WaxSeal

/**
 * The urge timer of a quit habit: the time left, what the owner does instead, and that the urge
 * passes. Closing the sheet leaves the timer running; Stop ends it, costs nothing and closes the
 * sheet. Held to the end, a candle lights at the habit's cairn, with no notice.
 */
@Composable
fun UrgeSheet(vm: GameUi, habitId: String?, visible: Boolean, onClose: () -> Unit) {
    val s = vm.state
    val h = s.habits.firstOrNull { it.id == (s.urge?.habit ?: habitId) && it.quit }
    val left = vm.urgeSecondsLeft
    // The last habit shown stays drawn while the sheet slides away.
    var shown by remember { mutableStateOf<Habit?>(null) }
    if (h != null) shown = h
    val q = shown
    // True once this opening of the sheet has shown the timer running, so its end reads as held.
    var ran by remember { mutableStateOf(false) }
    if (left != null) ran = true
    LaunchedEffect(visible) { if (!visible) ran = false }
    Sheet(
        visible && q != null, onClose, "The urge",
        bottomBar = {
            SheetFoot {
                if (left != null) GhostButton("Stop", { vm.stopUrge(); onClose() }, Modifier.semantics { role = Role.Button })
                KwButton(if (left != null) "Back to the village" else "Done", onClose, Modifier.weight(1f))
            }
        },
    ) {
        if (q == null) return@Sheet
        val day = Rhythms.day(s, vm.today, vm.timeOfDay)
        Spacer(Modifier.height(12.dp))
        if (left != null) {
            BasicText(
                "%d:%02d".format(left / 60, left % 60), Modifier.fillMaxWidth(),
                style = Kw.type.displaySmall.copy(fontFamily = Kw.type.title.fontFamily, color = KwColors.Ink, textAlign = TextAlign.Center),
            )
            Spacer(Modifier.height(8.dp))
            LabeledProgressBar(1f - left / (Quits.URGE_MINUTES * 60f), "Wait until the timer ends", fill = KwFill.Embers)
        } else if (ran) {
            // A candle shows only at a cairn, and only for the urges that pay.
            val candle = Cairns.of(s, q.id) != null && Quits.held(q, day) <= Quits.URGE_CAP
            Note(if (candle) "It passed. A candle is lit at the cairn." else "It passed.", Modifier.padding(horizontal = 4.dp))
        }
        Note(Quits.URGE_LINE, Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp))
        SectionLabel("Do instead")
        val r = Quits.replacement(s, q)
        if (r == null) {
            Note("Pick what you do instead: long press ${q.name} in Today.", Modifier.padding(horizontal = 4.dp), small = true)
        } else {
            val kept = vm.today in r.doneOn
            TapRow(null, Modifier.padding(vertical = 3.dp)) {
                WaxSeal(if (kept) SealState.Kept else SealState.Open, size = 30.dp)
                RowText(r.name, if (kept) "Kept today" else "A habit of its own", Modifier.weight(1f))
                if (!kept) KwButton("Keep it", { vm.checkHabit(r.id) }, tone = ButtonTone.Gold, size = ButtonSize.Small)
            }
        }
        Note(
            "Held today: ${Quits.held(q, day)}",
            Modifier.padding(top = 10.dp, start = 4.dp), small = true,
        )
    }
}

/** What a quit habit's cairn looks like at each stage ([Quits.stage]). */
fun cairnLine(stage: Int): String = when (stage) {
    0 -> "A ring of pebbles. No stone yet."
    1 -> "The first stone."
    2 -> "A small cairn of stones."
    3 -> "Bigger stones in the ring."
    4 -> "A standing stone beside it."
    5 -> "Flowers round the ring."
    else -> "A tall stone stands beside it."
}

/** The sheet of a cairn tapped in the village: the quit habit's days without, its next mark, Urge and Move. */
@Composable
fun CairnSheet(vm: GameUi, habitId: String?, visible: Boolean, onClose: () -> Unit, onUrge: (String) -> Unit) {
    val h = vm.state.habits.firstOrNull { it.id == habitId && it.quit }
    var shown by remember { mutableStateOf<Habit?>(null) }
    if (h != null) shown = h
    val q = shown
    Sheet(
        visible && q != null, onClose, q?.name ?: "",
        bottomBar = {
            if (q != null) SheetFoot {
                KwButton("Move", { vm.liftCairn(q.id); onClose() }, Modifier.weight(1f), tone = ButtonTone.Gold)
                KwButton("Urge", { onClose(); onUrge(q.id) }, Modifier.weight(1f), tone = ButtonTone.Ember)
            }
        },
    ) {
        if (q == null) return@Sheet
        val n = Quits.days(q)
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Medal(KwIcon.Stone)
            RowText("$n ${if (n == 1) "day" else "days"} without", cairnLine(Quits.stage(q)), Modifier.weight(1f), large = true)
        }
        Quits.next(q)?.let { m ->
            Spacer(Modifier.height(10.dp))
            LabeledProgressBar(n / m.toFloat(), "Next mark at $m days", fill = KwFill.Embers)
        }
        Note(
            "One stone for each day you confirm. A slip removes none.",
            Modifier.padding(top = 10.dp, start = 4.dp), small = true,
        )
    }
}
