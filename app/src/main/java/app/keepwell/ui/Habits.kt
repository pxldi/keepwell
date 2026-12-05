package app.keepwell.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.keepwell.core.Habit
import app.keepwell.core.Rules
import app.keepwell.core.Schedule
import app.keepwell.core.Step
import app.keepwell.core.Task
import java.time.DayOfWeek
import app.keepwell.core.Window
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/** What the corner of a stake shows: the state at a glance, without reading the meta line. */
private enum class Mark { Open, Done, Now, None }

/**
 * Habits and open tasks as stakes along the bottom of the village. A habit's stake shows what it
 * brings. A tap checks a habit or starts the now-task; a long press opens the editor.
 */
@Composable
fun Stakes(vm: GameViewModel, onEdit: (Draft) -> Unit) {
    val today = vm.today
    val haptics = LocalHapticFeedback.current
    val open = vm.state.tasks.filterNot { it.isDone }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        vm.state.habits.forEach { h ->
            val done = today in h.doneOn
            val closed = !done && h.window != null && !h.window.contains(vm.timeOfDay)
            Stake(
                title = h.name,
                meta = if (done) "done today" else "+${Rules.habitReward(h, today)} ${h.yields.label}",
                glyph = h.yields.glyph to h.yields.colour,
                mark = if (done) Mark.Done else Mark.Open,
                sunk = done,
                faded = closed,
                onClick = { if (!done) { if (!closed) haptics.performHapticFeedback(HapticFeedbackType.Confirm); vm.checkHabit(h.id) } },
                clickLabel = if (done) "${h.name} is done today" else "Mark ${h.name} done",
                onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onEdit(Draft.HabitDraft(h, isNew = false)) },
                longClickLabel = "Edit ${h.name}",
                sub = if (done) null else habitMeta(h, today, vm.timeOfDay),
            )
        }
        open.forEachIndexed { i, t ->
            val now = i == 0
            Stake(
                title = t.name,
                meta = if (now) "${t.steps.count { it.done }} of ${t.steps.size} steps" else "tap to do first",
                glyph = GlyphKind.Work to Glass.Moss,
                mark = if (now) Mark.Now else Mark.None,
                sunk = false,
                onClick = if (now) vm::startNow else ({ vm.pinTask(t.id) }),
                clickLabel = if (now) "Start ${t.name}" else "Do ${t.name} first",
                onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onEdit(Draft.TaskDraft(t, isNew = false)) },
                longClickLabel = "Edit ${t.name}",
                faded = !now,
            )
        }
        Column(
            Modifier.width(64.dp).height(StakeHeight).pane(StakeShape)
                .clickable(role = Role.Button, onClickLabel = "Add a habit or task") {
                    onEdit(Draft.HabitDraft(Habit(vm.newId(), ""), isNew = true))
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Glyph(GlyphKind.Plus, Glass.Ink, size = 22.dp)
            Spacer(Modifier.height(6.dp))
            Text("New", style = MaterialTheme.typography.bodySmall, color = Glass.Muted)
        }
    }
}

/** "07:15", the way the habit editor shows times. */
fun clockText(t: LocalTime): String = t.format(DateTimeFormatter.ofPattern("HH:mm"))

/** Where a timed habit's window stands at [at]: before it, open, or closed for the day. */
private fun windowLine(w: Window, at: LocalTime): String = when {
    at.isBefore(w.opens) -> "opens ${clockText(w.opens)}"
    w.contains(at) -> "open until ${clockText(w.closes)}"
    else -> "closed today"
}

private fun habitMeta(h: Habit, today: LocalDate, at: LocalTime): String? = h.window?.let { windowLine(it, at) } ?: when (val s = h.schedule) {
    Schedule.Daily -> h.smallestVersion?.let { "or just $it" }
    is Schedule.TimesPerWeek -> {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        "${h.doneOn.count { !it.isBefore(monday) }} of ${s.times} this week"
    }
}

private val StakeShape = RoundedCornerShape(20.dp)
private val StakeHeight = 92.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Stake(
    title: String,
    meta: String,
    glyph: Pair<GlyphKind, androidx.compose.ui.graphics.Color>,
    mark: Mark,
    sunk: Boolean,
    onClick: () -> Unit,
    clickLabel: String,
    onLongClick: () -> Unit,
    longClickLabel: String,
    faded: Boolean = false,
    sub: String? = null,
) {
    val press = remember { MutableInteractionSource() }
    val drop by animateDpAsState(if (sunk) 8.dp else 0.dp, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), label = "sink")
    Column(
        Modifier.width(124.dp).height(StakeHeight).offset(y = drop).alpha(if (faded) 0.7f else 1f)
            .pane(StakeShape, interaction = press)
            .combinedClickable(
                interactionSource = press, indication = ripple(),
                role = Role.Button, onClickLabel = clickLabel, onClick = onClick,
                onLongClickLabel = longClickLabel, onLongClick = onLongClick,
            )
            .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 11.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, color = Glass.Ink, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(6.dp))
            MarkDot(mark)
        }
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Glyph(glyph.first, if (sunk) Glass.Muted else glyph.second, size = 13.dp)
            Spacer(Modifier.width(4.dp))
            Text(meta, style = MaterialTheme.typography.bodySmall, color = Glass.Muted, maxLines = 1)
        }
        if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = Glass.Muted.copy(alpha = 0.75f), maxLines = 1)
    }
}

@Composable
private fun MarkDot(mark: Mark) {
    val m = Modifier.size(22.dp).clip(CircleShape)
    when (mark) {
        Mark.Open -> Box(m.border(1.5.dp, Glass.Muted.copy(alpha = 0.55f), CircleShape))
        Mark.Done -> Box(m.background(Glass.Moss), contentAlignment = Alignment.Center) { Glyph(GlyphKind.Check, Glass.OnMoss, size = 15.dp) }
        Mark.Now -> Box(m.border(1.5.dp, Glass.Moss, CircleShape), contentAlignment = Alignment.Center) { Glyph(GlyphKind.Play, Glass.Moss, size = 11.dp) }
        Mark.None -> Unit
    }
}

/**
 * The smallest next step of the now-task, two minutes at a time. With no task waiting it adds one
 * instead. Starting pays work before anything is done.
 */
@Composable
fun StartPill(vm: GameViewModel, onAddTask: () -> Unit) {
    val task = vm.nowTask
    val left = vm.startSecondsLeft
    val step = task?.nextStep?.text
    val shape = RoundedCornerShape(30.dp)
    val solid = task != null && left == null
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(60.dp)
            .then(if (solid) Modifier.clip(shape).background(Glass.Moss) else Modifier.pane(shape))
            .clickable(
                role = Role.Button,
                onClickLabel = when {
                    task == null -> "Add a task"
                    left == null -> "Start for two minutes"
                    else -> "Mark step done"
                },
            ) {
                when {
                    task == null -> onAddTask()
                    left == null -> vm.startNow()
                    else -> vm.finishStep()
                }
            }
            .padding(start = 22.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fg = if (solid) Glass.OnMoss else Glass.Ink
        Column(Modifier.weight(1f)) {
            Text(
                when {
                    task == null -> "Nothing waiting"
                    left != null -> step ?: task.name
                    else -> "Start: ${step ?: task.name}"
                },
                style = MaterialTheme.typography.titleMedium, color = fg, maxLines = 1,
            )
            Text(
                when {
                    task == null -> "Add a task and start small"
                    left == null -> "just 2 minutes · +${Rules.START_BONUS} work for starting"
                    left > 0 -> "%d:%02d left · tap when the step is done".format(left / 60, left % 60)
                    else -> "Two minutes are up. Keep going, or tap when done."
                },
                style = MaterialTheme.typography.bodySmall, color = if (solid) fg.copy(alpha = 0.8f) else Glass.Muted, maxLines = 1,
            )
        }
        Box(Modifier.size(44.dp).clip(CircleShape).background(if (solid) Glass.OnMoss else Glass.Moss), contentAlignment = Alignment.Center) {
            Glyph(
                when {
                    task == null -> GlyphKind.Plus
                    left != null -> GlyphKind.Check
                    else -> GlyphKind.Play
                },
                if (solid) Glass.Moss else Glass.OnMoss, size = 20.dp,
            )
        }
    }
}

/** A new task to add from the start pill. */
fun newTaskDraft(vm: GameViewModel) = Draft.TaskDraft(Task(vm.newId(), "", listOf(Step(""))), isNew = true)
