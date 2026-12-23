package app.keepwell.ui

import androidx.compose.ui.semantics.selected
import app.keepwell.ui.kit.kwClickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import app.keepwell.core.HabitIcon
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.keepwell.core.aOrAn
import app.keepwell.core.Goal
import app.keepwell.core.Habit
import app.keepwell.core.HabitKind
import app.keepwell.ui.kit.SealState
import app.keepwell.ui.kit.WaxSeal
import app.keepwell.core.Routines
import app.keepwell.core.Schedule
import app.keepwell.core.NightWatch
import app.keepwell.ui.kit.BackButton
import app.keepwell.ui.kit.BoxShadow
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.ChoiceCard
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.FieldLabel
import app.keepwell.ui.kit.GhostButton
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.KwRadius
import app.keepwell.ui.kit.KwStepper
import app.keepwell.ui.kit.KwToggle
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.SegmentedChoice
import app.keepwell.ui.kit.SheetFoot
import app.keepwell.ui.kit.kwFrame
import java.time.LocalDate
import java.time.LocalTime
import app.keepwell.core.Window

/** What the editor sheet is working on. */
sealed interface Draft {
    val isNew: Boolean

    data class HabitDraft(val habit: Habit, override val isNew: Boolean) : Draft
}

/**
 * One sheet for adding and editing habits. Saving is the one crimson action; deleting
 * needs a second tap, because it cannot be undone (what the habit earned stays either way).
 */
@Composable
fun EditorSheet(
    visible: Boolean,
    start: Draft?,
    onSaveHabit: (Habit) -> Unit,
    onDelete: (Habit) -> Unit,
    onClose: () -> Unit,
    /** A word from the first-run tour over the fields, or null. */
    tip: (@Composable () -> Unit)? = null,
    /** Today, to show a saved habit's history under its fields; null shows none. */
    today: LocalDate? = null,
    /** Routine cues already in use, offered as one-tap choices. */
    cues: List<String> = emptyList(),
    /** Only the name and the goal, for the tour's first habit; the rest waits for a later edit. */
    short: Boolean = false,
    /** Opened over another sheet (Today), so a back arrow leads to it; otherwise an X closes. */
    pushed: Boolean = false,
    /** The owner's habits, which a quit habit can name as what they do instead. */
    habits: List<Habit> = emptyList(),
    /** Saves a quit habit, with the name of a replacement made on the spot or null. */
    onSaveQuit: (Habit, String?) -> Unit = { h, _ -> onSaveHabit(h) },
) {
    var draft by remember(start) { mutableStateOf(start) }
    // The name of a replacement made on the spot, for a quit habit.
    var fresh by remember(start) { mutableStateOf("") }
    val d = draft
    if (d !is Draft.HabitDraft) { Sheet(visible, onClose, "") {}; return }
    val quit = d.habit.quit
    val options = habits.filter { !it.quit && it.id != d.habit.id }
    val replaced = d.habit.replacement?.takeIf { id -> options.any { it.id == id } } != null || fresh.isNotBlank()
    val valid = d.habit.name.isNotBlank() && (!quit || replaced)
    var armed by remember(d.isNew, start) { mutableStateOf(false) }
    Sheet(
        visible, onClose,
        if (d.isNew) "New habit" else "Edit habit",
        leading = if (pushed) { { BackButton(onClose, Modifier.semantics { role = Role.Button; contentDescription = "Back" }) } } else null,
        closable = !pushed,
        bottomBar = {
            SheetFoot {
                if (!d.isNew) GhostButton(if (armed) "Sure?" else "Delete", { if (armed) onDelete(d.habit) else armed = true }, Modifier.semantics { role = Role.Button })
                KwButton(
                    if (d.isNew) "Add habit" else "Save habit",
                    { if (quit) onSaveQuit(d.habit, fresh.trim().ifEmpty { null }) else onSaveHabit(d.habit) },
                    Modifier.weight(1f), enabled = valid,
                    reason = if (d.habit.name.isBlank()) "Name it first" else "Pick what you do instead",
                )
            }
        },
    ) {
        CompositionLocalProvider(LocalTextSelectionColors provides TextSelectionColors(KwColors.Crimson, KwColors.Crimson.copy(alpha = 0.3f))) {
            if (tip != null) {
                Spacer(Modifier.height(10.dp))
                tip()
            }
            // The tour's first habit is always one to do, since a quit habit waits for the evening.
            if (d.isNew && !short) KindField(quit) { q -> draft = d.copy(habit = d.habit.copy(kind = if (q) HabitKind.Quit else HabitKind.Do)) }
            if (quit) QuitFields(d.habit, options, fresh, !d.isNew, { fresh = it }) { draft = d.copy(habit = it) }
            else HabitFields(d.habit, cues, short) { draft = d.copy(habit = it) }
            if (!d.isNew && today != null) HabitHistory(d.habit, today)
            if (armed) Warning("Tap Sure? to delete. What it earned stays.", Modifier.padding(top = 10.dp, start = 4.dp))
        }
    }
}

/** A habit to do, or one to quit. Only a new habit asks; the kind stays once it is made. */
@Composable
private fun ColumnScope.KindField(quit: Boolean, onChange: (Boolean) -> Unit) {
    Spacer(Modifier.height(12.dp))
    SegmentedChoice(listOf("Do", "Quit"), if (quit) 1 else 0, { onChange(it == 1) }, Modifier.semantics { contentDescription = "Habit kind" })
    Note(
        if (quit) "Something to stop, such as smoking. You confirm each evening that you did not."
        else "Something to do, such as reading.",
        Modifier.padding(top = 4.dp, start = 4.dp), small = true,
    )
}

/**
 * The fields of a quit habit: its name, and what the owner does instead when the urge comes, picked
 * from their habits or made on the spot with a name. A quit habit has no schedule, window, goal or
 * routine: it is daily and confirmed in the evening.
 */
@Composable
private fun ColumnScope.QuitFields(
    h: Habit,
    options: List<Habit>,
    fresh: String,
    editing: Boolean,
    onFresh: (String) -> Unit,
    onChange: (Habit) -> Unit,
) {
    FieldLabel("What to quit")
    EditWell(h.name, "Smoking, doomscrolling") { onChange(h.copy(name = it)) }
    FieldLabel("When the urge comes, I")
    if (editing && h.replacement == null && fresh.isBlank()) {
        Warning("What you did instead was deleted. Pick a new habit.", Modifier.padding(bottom = 6.dp, start = 4.dp))
    }
    for (o in options) {
        val picked = fresh.isBlank() && h.replacement == o.id
        TapRow(
            { onFresh(""); onChange(h.copy(replacement = o.id)) },
            Modifier.padding(vertical = 3.dp).semantics { role = Role.RadioButton },
            clickLabel = "Do ${o.name} instead", vertical = 4.dp,
        ) {
            WaxSeal(if (picked) SealState.Kept else SealState.Open, size = 26.dp)
            RowText(o.name, null, Modifier.weight(1f), titleColor = if (picked) KwColors.Ink else KwColors.InkMuted)
        }
    }
    Spacer(Modifier.height(6.dp))
    EditWell(fresh, if (options.isEmpty()) "Walk round the block" else "Or something new") { onFresh(it) }
    Note(
        "Do this when the urge comes. It is a normal habit and counts as usual.",
        Modifier.padding(top = 4.dp, start = 4.dp), small = true,
    )
    Spacer(Modifier.height(12.dp))
    ReminderRow(h.remindAt) { onChange(h.copy(remindAt = it)) }
    Note("The reminder says only that it is time for the evening check.", Modifier.padding(top = 4.dp, start = 4.dp), small = true)
}

@Composable
private fun ColumnScope.HabitFields(h: Habit, cues: List<String>, short: Boolean, onChange: (Habit) -> Unit) {
    FieldLabel("Name")
    EditWell(h.name, "Read, stretch, water the plants") { onChange(h.copy(name = it)) }
    if (!short) PictureField(h, onChange)
    if (!short) Often(h, onChange)
    GoalField(h, onChange)
    if (short) {
        Note(
            "How often, a routine, a time and a reminder can wait. Long press the habit in Today to add them.",
            Modifier.padding(top = 12.dp, start = 4.dp), small = true,
        )
        return
    }
    RoutineField(h, cues, onChange)
    val ask = rememberNotifyAsk()
    Spacer(Modifier.height(12.dp))
    // A new window brings a reminder at its opening, unless the owner already chose a time.
    WindowRow(h.window) { w ->
        if (h.remindAt == null && w != null) ask()
        onChange(h.copy(window = w, remindAt = h.remindAt ?: w?.opens))
    }
    Spacer(Modifier.height(12.dp))
    ReminderRow(h.remindAt) { onChange(h.copy(remindAt = it)) }
}

/** The habit's picture: its name suggests one, which leads the row, and a tap picks another. */
@Composable
private fun ColumnScope.PictureField(h: Habit, onChange: (Habit) -> Unit) {
    FieldLabel("Picture")
    val now = HabitIcon.of(h)
    val first = remember { now }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 3.dp, horizontal = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in listOf(first) + (HabitIcon.entries - first)) {
            val on = i == now
            Box(
                Modifier.size(46.dp)
                    .kwClickable(role = Role.RadioButton, onClickLabel = "Pick ${i.label}") { onChange(h.copy(icon = i)) }
                    .kwFrame(
                        Corners(KwRadius.Field), KwBrush.vertical(if (on) KwColors.SelectedHi else KwColors.RowFill, if (on) KwColors.SelectedLo else KwColors.RowFill),
                        rings = listOf(Ring(if (on) 2.dp else 1.dp, if (on) KwColors.Bronze else KwColors.RowLine)),
                    )
                    .semantics { contentDescription = i.label; selected = on },
                contentAlignment = Alignment.Center,
            ) { KwIconImage(i.icon, 32.dp) }
        }
    }
}

@Composable
private fun ColumnScope.Often(h: Habit, onChange: (Habit) -> Unit) {
    FieldLabel("How often")
    val times = (h.schedule as? Schedule.TimesPerWeek)?.times
    SegmentedChoice(listOf("Every day", "Times a week"), if (times == null) 0 else 1, { i ->
        onChange(h.copy(schedule = if (i == 0) Schedule.Daily else Schedule.TimesPerWeek(times ?: 3)))
    })
    if (times != null) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            RowText("$times ${if (times == 1) "time" else "times"} a week", "Any days", Modifier.weight(1f))
            KwStepper(
                "$times",
                { onChange(h.copy(schedule = Schedule.TimesPerWeek(times - 1))) },
                { onChange(h.copy(schedule = Schedule.TimesPerWeek(times + 1))) },
                canDecrement = times > 1, canIncrement = times < 6,
            )
        }
    }
}

@Composable
private fun ColumnScope.GoalField(h: Habit, onChange: (Habit) -> Unit) {
    FieldLabel("Goal")
    // A goal also sets the habit's medal. Four cards fit a row only with short names; a second tap on
    // the chosen one clears it.
    val short = mapOf(Goal.Sleep to "Sleep", Goal.Exercise to "Exercise", Goal.Study to "Study", Goal.Other to "Other")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (g in Goal.entries) {
            ChoiceCard(
                g.kind.icon, short.getValue(g), h.goal == g, { onChange(if (h.goal == g) h.copy(goal = null) else h.copy(goal = g, yields = g.pays)) },
                Modifier.weight(1f).semantics { role = Role.RadioButton },
            )
        }
    }
    Note(
        h.goal?.let { "${it.label}: ${aOrAn(it.kind.label.lowercase())} stands in the village and grows as you keep it. Tap it again for no goal." }
            ?: "A goal gives the village a building that grows with it.",
        Modifier.padding(top = 4.dp, start = 4.dp), small = true,
    )
}

@Composable
private fun ColumnScope.RoutineField(h: Habit, cues: List<String>, onChange: (Habit) -> Unit) {
    FieldLabel("Routine")
    EditWell(h.routine.orEmpty(), "After I wake up (or leave empty)") { onChange(h.copy(routine = it.ifEmpty { null })) }
    // Cues in use, so a habit joins a routine with one tap and the spelling always matches.
    val others = cues.filter { it != h.routine?.trim() }.take(3)
    if (others.isNotEmpty()) {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (c in others) ChoiceCard(KwIcon.Day, c, false, { onChange(h.copy(routine = c)) }, Modifier.weight(1f).semantics { role = Role.Button })
        }
    }
    Note(
        "Habits with the same cue form a routine. Keep all of them on one day for ${Routines.EMBERS_PER_HABIT} embers per habit.",
        Modifier.padding(top = 4.dp, start = 4.dp), small = true,
    )
}

/** Asks for the notification permission when it is not granted. A no leaves the reminder saved and silent. */
@Composable
private fun rememberNotifyAsk(): () -> Unit {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    return {
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

/** Off, or a time of day. The reminder only comes on days the habit is still open. */
@Composable
private fun ReminderRow(at: LocalTime?, onChange: (LocalTime?) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    val ask = rememberNotifyAsk()
    TapRow({ picking = true }, clickLabel = "Pick a reminder time") {
        KwIconImage(KwIcon.Notify, 30.dp)
        RowText("Remind me", at?.let { "At ${clockText(it)}, on days it is still open" } ?: "No reminder", Modifier.weight(1f))
        KwToggle(at != null, { on -> if (on) picking = true else onChange(null) }, Modifier.semantics { role = Role.Switch; contentDescription = "Reminder" })
    }
    if (picking) {
        TimeDialog(at ?: LocalTime.of(8, 0), onDismiss = { picking = false }) {
            picking = false
            onChange(it)
            ask()
        }
    }
}

/**
 * Off, or a target time with a window round it. A timed habit can only be kept inside its window,
 * and while the window is open the trader's cart stands by the Hearth.
 */
@Composable
private fun ColumnScope.WindowRow(w: Window?, onChange: (Window?) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    TapRow({ picking = true }, clickLabel = "Pick a target time") {
        KwIconImage(KwIcon.Timer, 30.dp)
        RowText(
            "Time window",
            w?.let { "At ${clockText(it.at)}, open ${clockText(it.opens)} to ${clockText(it.closes)}" } ?: "Any time of day",
            Modifier.weight(1f),
        )
        KwToggle(w != null, { on -> if (on) picking = true else onChange(null) }, Modifier.semantics { role = Role.Switch; contentDescription = "Time window" })
    }
    if (w != null) {
        val widths = listOf(10, 15, 30)
        SegmentedChoice(
            widths.map { "± $it min" }, widths.indexOf(w.early).coerceAtLeast(0),
            { i -> onChange(w.copy(early = widths[i], late = widths[i]).fitted()) },
            Modifier.padding(top = 8.dp),
        )
    }
    Note(
        if (w != null && !w.at.isBefore(NightWatch.BEDTIME)) "Only counts inside the window. Kept at bedtime, it starts the night watch: a wisp joins the next defence."
        else if (w != null) "Only counts inside the window. The trader comes while it is open."
        else "Set a time to keep it at. The trader comes while its window is open.",
        Modifier.padding(top = 4.dp, start = 4.dp), small = true,
    )
    if (picking) {
        TimeDialog(w?.at ?: LocalTime.of(7, 0), onDismiss = { picking = false }) {
            picking = false
            onChange((w ?: Window(it)).copy(at = it).fitted())
        }
    }
}

/**
 * Material's clock picker, in parchment and crimson. It is always 24-hour, like every time in the
 * game: a 12-hour dial starts on AM, so an 11 picked for the night set an 11:00 reminder.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(start: LocalTime, onDismiss: () -> Unit, onSet: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(start.hour, start.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KwColors.Parchment,
        confirmButton = { TextButton(onClick = { onSet(LocalTime.of(state.hour, state.minute)) }) { Text("Set", color = KwColors.Crimson, style = Kw.type.button) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = KwColors.InkMuted, style = Kw.type.button) } },
        text = {
            TimePicker(
                state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = KwColors.ParchmentLo,
                    clockDialSelectedContentColor = Color.White,
                    clockDialUnselectedContentColor = KwColors.Ink,
                    selectorColor = KwColors.Crimson,
                    periodSelectorSelectedContainerColor = KwColors.SelectedLo,
                    periodSelectorUnselectedContainerColor = KwColors.ParchmentHi,
                    periodSelectorSelectedContentColor = KwColors.Ink,
                    periodSelectorUnselectedContentColor = KwColors.InkMuted,
                    periodSelectorBorderColor = KwColors.Bronze,
                    timeSelectorSelectedContainerColor = KwColors.SelectedLo,
                    timeSelectorUnselectedContainerColor = KwColors.ParchmentHi,
                    timeSelectorSelectedContentColor = KwColors.Ink,
                    timeSelectorUnselectedContentColor = KwColors.InkMuted,
                ),
            )
        },
    )
}

/** An editable parchment well, framed like the kit's FieldWell. */
@Composable
private fun EditWell(value: String, placeholder: String, modifier: Modifier = Modifier.fillMaxWidth(), onChange: (String) -> Unit) {
    val style = Kw.type.titleSmall.copy(fontWeight = FontWeight.Bold, color = KwColors.Ink)
    BasicTextField(
        value, onChange,
        modifier,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(KwColors.Crimson),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().height(42.dp)
                    .kwFrame(
                        Corners(KwRadius.Field), KwBrush.vertical(Color(0xD9FFFCF2), Color(0xD9FFFCF2)),
                        rings = listOf(Ring(1.dp, Color(0x4D7A5320))),
                        shadows = listOf(BoxShadow(y = 2.dp, blur = 3.dp, color = Color(0x407A5320), inset = true)),
                    )
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) BasicText(placeholder, style = style.copy(color = KwColors.InkFaint.copy(alpha = 0.6f), fontWeight = FontWeight.Medium))
                inner()
            }
        },
    )
}
