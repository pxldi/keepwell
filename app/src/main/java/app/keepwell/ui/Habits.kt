package app.keepwell.ui

import androidx.compose.foundation.clickable
import app.keepwell.ui.kit.coachTarget
import app.keepwell.ui.kit.rowCard
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.KwButton
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.keepwell.core.Habit
import app.keepwell.core.Routines
import app.keepwell.core.Rules
import app.keepwell.core.Schedule
import app.keepwell.core.Trader
import app.keepwell.core.Window
import app.keepwell.ui.kit.Amount
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.CssRadial
import app.keepwell.ui.kit.HeaderNote
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.SealState
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.SheetTab
import app.keepwell.ui.kit.SheetTabs
import app.keepwell.ui.kit.WaxSeal
import app.keepwell.ui.kit.kwFrame
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/** The Today pill: a seal per habit, kept or still open. A tap opens the Today sheet, where habits are ticked. */
@Composable
fun TodayChip(vm: GameUi, onOpen: () -> Unit) {
    val habits = Rules.forToday(vm.state.habits, vm.today)
    val kept = habits.count { vm.today in it.doneOn }
    Row(
        Modifier
            .height(30.dp)
            .kwFrame(
                Corners(15.dp), CssRadial(0.5f, 0.3f, true, listOf(0f to Color(0xFFF8EDD2), 1f to Color(0xFFE6CF9E))),
                rings = listOf(Ring(1.5.dp, KwColors.Bronze)),
            )
            .clickable(role = Role.Button, onClickLabel = "Open today", onClick = onOpen)
            .semantics { contentDescription = "Today, $kept of ${habits.size} habits kept" }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        BasicText("Today", Modifier.padding(end = 3.dp), style = Kw.type.section.copy(color = KwColors.Crimson))
        for (h in habits.take(6)) WaxSeal(if (vm.today in h.doneOn) SealState.Kept else SealState.Open, size = 16.dp)
    }
}

/** The day's list: habits to tick, and the focus session. A tap ticks a habit; a long press opens the editor. */
@Composable
fun TodaySheet(
    vm: GameUi,
    visible: Boolean,
    tab: Int,
    onTab: (Int) -> Unit,
    onClose: () -> Unit,
    onEdit: (Draft) -> Unit,
    onFocus: () -> Unit,
    onTrader: () -> Unit = {},
) {
    val s = vm.state
    val today = vm.today
    Sheet(
        visible, onClose, "Today",
        leading = { HeaderNote(dateLine(today)) },
        bottomBar = {
            SheetTabs(
                listOf(
                    SheetTab(Rules.forToday(s.habits, today).let { h -> "${h.count { today in it.doneOn }}/${h.size}" }, "Habits"),
                    SheetTab(vm.focusSecondsLeft?.let { "%d:%02d".format(it / 60, it % 60) } ?: "${vm.focusPlanned} min", "Focus"),
                ),
                tab, onTab,
            )
        },
    ) {
        when (tab) {
            0 -> HabitList(vm, onEdit, onTrader)
            else -> FocusPicker(vm, onOpen = onFocus)
        }
    }
}

@Composable
private fun ColumnScope.HabitList(vm: GameUi, onEdit: (Draft) -> Unit, onTrader: () -> Unit) {
    val today = vm.today
    val at = vm.timeOfDay
    val haptics = LocalHapticFeedback.current
    val habits = vm.state.habits
    // A timed habit whose window is open now leads the list on its own card: it is the one thing
    // that cannot wait.
    val live = habits.filter { it.window?.contains(at) == true && today !in it.doneOn }
    for (h in live) {
        Box(Modifier.coachTarget("habit:${h.id}")) { LiveHabit(vm, h, onEdit, onTrader) }
        Spacer(Modifier.height(10.dp))
    }
    val counted = Rules.forToday(habits, today)
    SectionLabel("Habits · ${counted.count { today in it.doneOn }} of ${counted.size} kept")
    // A routine's habits stand together under its cue, where its first habit stands in the list.
    val cues = Routines.cues(vm.state)
    val shown = mutableSetOf<String>()
    for (h in habits) {
        if (h in live) continue
        val cue = h.routine?.takeIf { it in cues }
        if (cue == null) { HabitLine(vm, h, onEdit); continue }
        if (!shown.add(cue)) continue
        val members = Routines.of(vm.state, cue)
        val kept = members.count { today in it.doneOn }
        RoutineHeader(cue, kept, members.size, Routines.bonus(vm.state, cue))
        for (m in members) if (m !in live) HabitLine(vm, m, onEdit, indent = true)
    }
    AddRow(vm, onEdit)
    Note("Long press a habit to change it.", Modifier.padding(top = 10.dp, start = 4.dp), small = true)
}

/** One habit in the Today list: tap to keep it, long press to change it. */
@Composable
private fun HabitLine(vm: GameUi, h: Habit, onEdit: (Draft) -> Unit, indent: Boolean = false) {
    val today = vm.today
    val at = vm.timeOfDay
    val haptics = LocalHapticFeedback.current
    val done = today in h.doneOn
    // A weekly habit whose count is met can still be ticked, but it asks nothing more this week.
    val met = !done && !Rules.isDue(h, today)
    val closed = !done && h.window != null && !h.window.contains(at)
    TapRow(
        onClick = { if (!done) { if (!closed) haptics.performHapticFeedback(HapticFeedbackType.Confirm); vm.checkHabit(h.id) } },
        clickLabel = if (done) "${h.name} is done today" else "Mark ${h.name} done",
        onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onEdit(Draft.HabitDraft(h, isNew = false)) },
        longClickLabel = "Edit ${h.name}",
        faded = done || met || closed, vertical = 6.dp,
        modifier = Modifier.coachTarget("habit:${h.id}").padding(start = if (indent) 14.dp else 0.dp),
    ) {
        WaxSeal(if (done) SealState.Kept else SealState.Open)
        RowText(h.name, habitMeta(h, today, done, at), Modifier.weight(1f), titleColor = if (done || met || closed) KwColors.InkFaint else KwColors.Ink)
        // A weekly habit whose count is met pays nothing more this week, so it shows no amount.
        val n = Rules.pays(h, today)
        if (n > 0) Amount(h.yields.icon, "+$n", Modifier.clearAndSetSemantics { contentDescription = "brings $n ${h.yields.label}" })
    }
    Spacer(Modifier.height(6.dp))
}

/** A routine's cue over its habits, with how many are kept and the embers the whole routine brings. */
@Composable
private fun RoutineHeader(cue: String, kept: Int, of: Int, bonus: Int) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 6.dp)
            .clearAndSetSemantics { contentDescription = "Routine $cue: $kept of $of kept. All of them bring $bonus embers." },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(cue, style = Kw.type.titleSmall.copy(color = KwColors.Ink))
            BasicText(if (kept == of) "Routine kept today" else "Routine · $kept of $of", style = Kw.type.bodySmall.copy(color = KwColors.InkMuted))
        }
        Amount(KwIcon.Embers, if (kept == of) "Kept" else "+$bonus")
    }
}

/**
 * A timed habit with its window open: what it brings, the time left and a button to keep it. While
 * the trader's cart stands by the Hearth, a line under it opens his sheet.
 */
@Composable
private fun LiveHabit(vm: GameUi, h: Habit, onEdit: (Draft) -> Unit, onTrader: () -> Unit) {
    val w = h.window ?: return
    val at = vm.timeOfDay
    val haptics = LocalHapticFeedback.current
    val left = Duration.between(at, w.closes).toMinutes().coerceAtLeast(0)
    Column(
        Modifier.fillMaxWidth().rowCard(live = true)
            .combinedClickable(
                onClick = {}, onLongClickLabel = "Edit ${h.name}",
                onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onEdit(Draft.HabitDraft(h, isNew = false)) },
            )
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Medal(KwIcon.Timer)
            RowText(h.name, "Open ${clockText(w.opens)} to ${clockText(w.closes)} · $left min left", Modifier.weight(1f), large = true)
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val n = Rules.pays(h, vm.today)
                if (n > 0) {
                    Amount(h.yields.icon, "+$n", Modifier.clearAndSetSemantics { contentDescription = "brings $n ${h.yields.label}" })
                    Amount(KwIcon.Embers, "+${Rules.TIMED_EMBERS}", Modifier.clearAndSetSemantics { contentDescription = "and ${Rules.TIMED_EMBERS} embers for keeping it in its window" })
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WaxSeal(SealState.Now, size = 40.dp)
            KwButton(
                "Keep it now", { haptics.performHapticFeedback(HapticFeedbackType.Confirm); vm.checkHabit(h.id) },
                Modifier.weight(1f).semantics { role = Role.Button }, tone = ButtonTone.Ember,
            )
        }
        if (Trader.here(vm.state, at)) {
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(KwColors.RowLine))
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Open the trader", onClick = onTrader).padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KwIconImage(KwIcon.Trader, 28.dp)
                Note("The trader stands by the Hearth until ${clockText(w.closes.plusMinutes(Trader.STAYS.toLong()))}", Modifier.weight(1f), small = true)
                KwIconImage(KwIcon.Forward, 22.dp)
            }
        }
    }
}

@Composable
private fun AddRow(vm: GameUi, onEdit: (Draft) -> Unit) {
    TapRow({ onEdit(Draft.HabitDraft(Habit(vm.newId(), ""), isNew = true)) }, clickLabel = "Add a habit", vertical = 6.dp) {
        Medal(KwIcon.Plus, 36.dp)
        RowText("New habit", null, Modifier.weight(1f))
    }
}

/** "07:15", the way the habit editor shows times. */
fun clockText(t: LocalTime): String = t.format(DateTimeFormatter.ofPattern("HH:mm"))

/** Where a timed habit's window stands at [at]: before it, open, or closed for the day. */
private fun windowLine(w: Window, at: LocalTime): String = when {
    at.isBefore(w.opens) -> "Opens at ${clockText(w.opens)}"
    w.contains(at) -> "Open until ${clockText(w.closes)}"
    else -> "Closed today. Its window was ${clockText(w.opens)} to ${clockText(w.closes)}"
}

private fun habitMeta(h: Habit, today: LocalDate, done: Boolean, at: LocalTime): String = when (val s = h.schedule) {
    Schedule.Daily -> if (done) "Kept today" else h.window?.let { windowLine(it, at) } ?: "Every day"
    is Schedule.TimesPerWeek -> {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val count = h.doneOn.count { !it.isBefore(monday) }
        val week = if (count >= s.times && !done) "Met this week · $count of ${s.times}" else "$count of ${s.times} this week"
        h.window?.takeIf { !done }?.let { "$week · ${windowLine(it, at)}" } ?: week
    }
}
