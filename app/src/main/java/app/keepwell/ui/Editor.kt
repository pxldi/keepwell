package app.keepwell.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.content.pm.PackageManager
import android.text.format.DateFormat
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.keepwell.core.Goal
import app.keepwell.core.Habit
import app.keepwell.core.Res
import app.keepwell.core.Schedule
import app.keepwell.core.Step
import app.keepwell.core.Task
import app.keepwell.core.Window

/** What the editor sheet is working on. A new draft can switch between habit and task. */
sealed interface Draft {
    val isNew: Boolean

    data class HabitDraft(val habit: Habit, override val isNew: Boolean) : Draft
    data class TaskDraft(val task: Task, override val isNew: Boolean) : Draft
}

/**
 * One sheet for adding and editing habits and tasks. Saving is the only Moss action; deleting
 * needs a second tap, because it cannot be undone (what the habit earned stays either way).
 */
@Composable
fun EditorContent(
    start: Draft,
    newId: () -> String,
    onSaveHabit: (Habit) -> Unit,
    onSaveTask: (Task) -> Unit,
    onDelete: (Draft) -> Unit,
) {
    var draft by remember(start) { mutableStateOf(start) }
    CompositionLocalProvider(LocalTextSelectionColors provides TextSelectionColors(Glass.Moss, Glass.Moss.copy(alpha = 0.35f))) {
        Column(Modifier.fillMaxWidth()) {
            val d = draft
            Text(
                when {
                    d is Draft.HabitDraft && d.isNew -> "New habit"
                    d is Draft.HabitDraft -> "Edit habit"
                    d.isNew -> "New task"
                    else -> "Edit task"
                },
                style = MaterialTheme.typography.headlineMedium, color = Glass.Ink,
            )
            if (d.isNew) {
                Spacer(Modifier.height(16.dp))
                Choices(
                    options = listOf("Habit", "Task"),
                    selected = if (d is Draft.HabitDraft) 0 else 1,
                ) { i ->
                    draft = if (i == 0) Draft.HabitDraft(Habit(newId(), nameOf(d)), true)
                    else Draft.TaskDraft(Task(newId(), nameOf(d), listOf(Step(""))), true)
                }
            }
            Spacer(Modifier.height(20.dp))
            when (d) {
                is Draft.HabitDraft -> HabitFields(d.habit) { draft = d.copy(habit = it) }
                is Draft.TaskDraft -> TaskFields(d.task) { draft = d.copy(task = it) }
            }
            Spacer(Modifier.height(28.dp))
            val valid = when (d) {
                is Draft.HabitDraft -> d.habit.name.isNotBlank()
                is Draft.TaskDraft -> d.task.name.isNotBlank() && d.task.steps.any { it.text.isNotBlank() }
            }
            Box(
                // Faded as a whole, fill included, so an unfinished draft does not look ready to save.
                Modifier.fillMaxWidth().height(64.dp).alpha(if (valid) 1f else 0.4f).clip(RoundedCornerShape(32.dp)).background(Glass.Moss)
                    .clickable(enabled = valid, role = Role.Button) {
                        when (d) {
                            is Draft.HabitDraft -> onSaveHabit(d.habit)
                            is Draft.TaskDraft -> onSaveTask(d.task)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                val kind = if (d is Draft.HabitDraft) "habit" else "task"
                Text(if (d.isNew) "Add $kind" else "Save $kind", style = MaterialTheme.typography.labelLarge, color = Glass.OnMoss)
            }
            if (!d.isNew) {
                var armed by remember(d is Draft.HabitDraft) { mutableStateOf(false) }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp))
                        .clickable(role = Role.Button) { if (armed) onDelete(d) else armed = true },
                    contentAlignment = Alignment.Center,
                ) {
                    val kind = if (d is Draft.HabitDraft) "habit" else "task"
                    Text(
                        if (armed) "Tap again to delete. What it earned stays." else "Delete $kind",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (armed) Glass.Cap else Glass.Muted,
                    )
                }
            }
        }
    }
}

private fun nameOf(d: Draft) = when (d) {
    is Draft.HabitDraft -> d.habit.name
    is Draft.TaskDraft -> d.task.name
}

@Composable
private fun HabitFields(h: Habit, onChange: (Habit) -> Unit) {
    Field("Name", h.name, "Read, stretch, water the plants") { onChange(h.copy(name = it)) }
    Spacer(Modifier.height(20.dp))
    Text("Brings in", style = MaterialTheme.typography.titleSmall, color = Glass.Muted)
    Spacer(Modifier.height(8.dp))
    val yields = listOf(Res.Food, Res.Timber, Res.Stone, Res.Lore)
    Choices(
        options = yields.map { it.label.replaceFirstChar { c -> c.uppercase() } },
        selected = yields.indexOf(h.yields).coerceAtLeast(0),
        wideFirst = false,
    ) { i -> onChange(h.copy(yields = yields[i])) }
    Spacer(Modifier.height(6.dp))
    Text(
        when (h.yields) {
            Res.Food -> "Trains and feeds your troops."
            Res.Timber -> "Builds houses, farms and towers."
            Res.Stone -> "Builds the hall, towers and walls."
            else -> "Pays for the library and forge research."
        },
        style = MaterialTheme.typography.bodySmall, color = Glass.Muted,
    )
    Spacer(Modifier.height(20.dp))
    Text("How often", style = MaterialTheme.typography.titleSmall, color = Glass.Muted)
    Spacer(Modifier.height(8.dp))
    val times = (h.schedule as? Schedule.TimesPerWeek)?.times
    Choices(
        options = listOf("Daily", "1", "2", "3", "4", "5", "6"),
        selected = times ?: 0,
    ) { i -> onChange(h.copy(schedule = if (i == 0) Schedule.Daily else Schedule.TimesPerWeek(i))) }
    Spacer(Modifier.height(6.dp))
    Text(
        if (times == null) "Every day" else "$times ${if (times == 1) "time" else "times"} a week, any days",
        style = MaterialTheme.typography.bodySmall, color = Glass.Muted,
    )
    Spacer(Modifier.height(20.dp))
    Field(
        "Smallest version", h.smallestVersion.orEmpty(), "1 page",
        help = "Still counts on a bad day.",
    ) { onChange(h.copy(smallestVersion = it.ifBlank { null })) }
    Spacer(Modifier.height(20.dp))
    Text("Goal", style = MaterialTheme.typography.titleSmall, color = Glass.Muted)
    Spacer(Modifier.height(8.dp))
    val goals = listOf(null) + Goal.entries
    Choices(
        options = listOf("None", "Sleep", "Exercise", "Study", "Other"),
        selected = goals.indexOf(h.goal).coerceAtLeast(0),
        wideFirst = false,
    ) { i -> onChange(h.copy(goal = goals[i])) }
    Spacer(Modifier.height(6.dp))
    Text(
        h.goal?.let { "${it.label}: a ${it.kind.label.lowercase()} stands in the village and grows as you keep it." }
            ?: "A goal gives the village a building that grows with it.",
        style = MaterialTheme.typography.bodySmall, color = Glass.Muted,
    )
    Spacer(Modifier.height(20.dp))
    // A new window brings a reminder at its opening, unless the owner already chose a time.
    WindowField(h.window) { w -> onChange(h.copy(window = w, remindAt = h.remindAt ?: w?.opens)) }
    Spacer(Modifier.height(20.dp))
    ReminderField(h.remindAt) { onChange(h.copy(remindAt = it)) }
}

/** Off, or a time of day. The reminder only comes on days the habit is still open. */
@Composable
private fun ReminderField(at: LocalTime?, onChange: (LocalTime?) -> Unit) {
    val context = LocalContext.current
    val h24 = DateFormat.is24HourFormat(context)
    var picking by remember { mutableStateOf(false) }
    // Reminders are notifications; a no leaves the time saved and the alarm silent.
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    Text("Reminder", style = MaterialTheme.typography.titleSmall, color = Glass.Muted)
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(24.dp))
                .background(if (at != null) Glass.Slate.copy(alpha = 0.8f) else Glass.Pane.copy(alpha = 0.07f))
                .clickable(role = Role.Button, onClickLabel = "Pick a reminder time") { picking = true },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                at?.let { "At " + format(it, h24) } ?: "No reminder",
                style = MaterialTheme.typography.titleSmall, color = if (at != null) Glass.Ink else Glass.Muted,
            )
        }
        if (at != null) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Remove the reminder") { onChange(null) },
                contentAlignment = Alignment.Center,
            ) { Glyph(GlyphKind.Close, Glass.Muted, size = 18.dp) }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text("Only on days it is still open.", style = MaterialTheme.typography.bodySmall, color = Glass.Muted)
    if (picking) {
        TimeDialog(at ?: LocalTime.of(8, 0), h24, onDismiss = { picking = false }) {
            picking = false
            onChange(it)
            if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ask.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

/**
 * Off, or a target time with a window round it. A timed habit can only be kept inside its window,
 * and while the window is open the trader's cart stands by the Hearth.
 */
@Composable
private fun WindowField(w: Window?, onChange: (Window?) -> Unit) {
    val context = LocalContext.current
    val h24 = DateFormat.is24HourFormat(context)
    var picking by remember { mutableStateOf(false) }
    Text("Time window", style = MaterialTheme.typography.titleSmall, color = Glass.Muted)
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(24.dp))
                .background(if (w != null) Glass.Slate.copy(alpha = 0.8f) else Glass.Pane.copy(alpha = 0.07f))
                .clickable(role = Role.Button, onClickLabel = "Pick a target time") { picking = true },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                w?.let { "At ${format(it.at, h24)}, ${format(it.opens, h24)} to ${format(it.closes, h24)}" } ?: "Any time of day",
                style = MaterialTheme.typography.titleSmall, color = if (w != null) Glass.Ink else Glass.Muted,
            )
        }
        if (w != null) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Remove the time window") { onChange(null) },
                contentAlignment = Alignment.Center,
            ) { Glyph(GlyphKind.Close, Glass.Muted, size = 18.dp) }
        }
    }
    if (w != null) {
        Spacer(Modifier.height(8.dp))
        val widths = listOf(10, 15, 30)
        Choices(options = widths.map { "± $it min" }, selected = widths.indexOf(w.early).coerceAtLeast(0), wideFirst = false) { i ->
            onChange(w.copy(early = widths[i], late = widths[i]).fitted())
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        if (w != null) "Only counts inside the window, the smallest version too. The trader comes while it is open."
        else "Set a time to keep it at. The trader comes while its window is open.",
        style = MaterialTheme.typography.bodySmall, color = Glass.Muted,
    )
    if (picking) {
        TimeDialog(w?.at ?: LocalTime.of(7, 0), h24, onDismiss = { picking = false }) {
            picking = false
            onChange((w ?: Window(it)).copy(at = it).fitted())
        }
    }
}

private fun format(t: LocalTime, h24: Boolean) = t.format(DateTimeFormatter.ofPattern(if (h24) "HH:mm" else "h:mm a"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(start: LocalTime, h24: Boolean, onDismiss: () -> Unit, onSet: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(start.hour, start.minute, is24Hour = h24)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Glass.Ground,
        confirmButton = { TextButton(onClick = { onSet(LocalTime.of(state.hour, state.minute)) }) { Text("Set", color = Glass.Moss) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Glass.Muted) } },
        text = {
            TimePicker(
                state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = Glass.Deep,
                    clockDialSelectedContentColor = Glass.OnMoss,
                    clockDialUnselectedContentColor = Glass.Ink,
                    selectorColor = Glass.Moss,
                    periodSelectorSelectedContainerColor = Glass.Slate,
                    periodSelectorUnselectedContainerColor = Glass.Deep,
                    periodSelectorSelectedContentColor = Glass.Ink,
                    periodSelectorUnselectedContentColor = Glass.Muted,
                    timeSelectorSelectedContainerColor = Glass.Slate,
                    timeSelectorUnselectedContainerColor = Glass.Deep,
                    timeSelectorSelectedContentColor = Glass.Ink,
                    timeSelectorUnselectedContentColor = Glass.Muted,
                ),
            )
        },
    )
}

@Composable
private fun TaskFields(t: Task, onChange: (Task) -> Unit) {
    Field("Name", t.name, "Tax letter, call the bank") { onChange(t.copy(name = it)) }
    Spacer(Modifier.height(20.dp))
    Text("Steps", style = MaterialTheme.typography.titleSmall, color = Glass.Muted)
    Text(
        "Make the first one tiny: “Open the envelope”, not “Do taxes”.",
        style = MaterialTheme.typography.bodySmall, color = Glass.Muted,
    )
    Spacer(Modifier.height(8.dp))
    t.steps.forEachIndexed { i, step ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (step.done) {
                Row(Modifier.weight(1f).height(56.dp).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Glyph(GlyphKind.Check, Glass.Muted, size = 20.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(step.text, style = MaterialTheme.typography.bodyMedium, color = Glass.Muted, textDecoration = TextDecoration.LineThrough)
                }
            } else {
                Field(null, step.text, if (i == 0) "Open the envelope" else "Next step", Modifier.weight(1f)) { text ->
                    onChange(t.copy(steps = t.steps.mapIndexed { j, s -> if (j == i) s.copy(text = text) else s }))
                }
            }
            if (t.steps.size > 1) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape)
                        .clickable(role = Role.Button, onClickLabel = "Remove step ${i + 1}") {
                            onChange(t.copy(steps = t.steps.filterIndexed { j, _ -> j != i }))
                        },
                    contentAlignment = Alignment.Center,
                ) { Glyph(GlyphKind.Close, Glass.Muted, size = 18.dp) }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    Row(
        Modifier.clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button) { onChange(t.copy(steps = t.steps + Step(""))) }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(GlyphKind.Plus, Glass.Ink, size = 18.dp)
        Spacer(Modifier.width(8.dp))
        Text("Add a step", style = MaterialTheme.typography.titleSmall, color = Glass.Ink)
    }
}

@Composable
private fun Field(
    label: String?,
    value: String,
    placeholder: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    help: String? = null,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        label = label?.let { { Text(it) } },
        placeholder = { Text(placeholder) },
        supportingText = help?.let { { Text(it) } },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Glass.Ink, unfocusedTextColor = Glass.Ink,
            focusedBorderColor = Glass.Moss, unfocusedBorderColor = Glass.Slate,
            focusedLabelColor = Glass.Moss, unfocusedLabelColor = Glass.Muted,
            focusedPlaceholderColor = Glass.Muted.copy(alpha = 0.6f), unfocusedPlaceholderColor = Glass.Muted.copy(alpha = 0.6f),
            focusedSupportingTextColor = Glass.Muted, unfocusedSupportingTextColor = Glass.Muted,
            cursorColor = Glass.Moss,
        ),
    )
}

/** Equal, fully round chips acting as radio buttons; the selected one is Slate, as on the Focus screen. */
@Composable
private fun Choices(options: List<String>, selected: Int, wideFirst: Boolean = true, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                // Plain fills, not panes: glass inside the glass sheet would sample the scene behind
                // the sheet and read as a hole in it.
                Modifier.weight(if (wideFirst && options.size > 2 && i == 0) 1.8f else 1f).height(48.dp).clip(RoundedCornerShape(24.dp))
                    .background(if (on) Glass.Slate.copy(alpha = 0.8f) else Glass.Pane.copy(alpha = 0.07f))
                    .clickable(role = Role.RadioButton, onClickLabel = label) { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { Text(label, style = MaterialTheme.typography.titleSmall, color = if (on) Glass.Ink else Glass.Muted) }
        }
    }
}
