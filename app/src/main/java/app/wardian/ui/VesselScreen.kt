package app.wardian.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wardian.core.Habit
import app.wardian.core.Rules
import app.wardian.core.Schedule
import app.wardian.core.ShopItem
import app.wardian.core.Step
import app.wardian.core.Task
import com.google.android.filament.Engine
import dev.chrisbanes.haze.hazeSource
import io.github.sceneview.loaders.ModelLoader
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** The stage the fog outline was drawn for: the jar fills it at this width to height. */
private const val STAGE_ASPECT = 411f / 488f

/** The stage is wider than the screen, so the jar fills the width. */
private const val STAGE_SCALE = 1.3f

/** Where the jar's base sits on the stage, as a fraction of its height (matches Fog's outline). */
private const val STAGE_BASE = 0.68f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VesselScreen(vm: GameViewModel, engine: Engine, modelLoader: ModelLoader, insets: PaddingValues, modifier: Modifier = Modifier) {
    val s = vm.state
    var shopOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Draft?>(null) }
    val haze = LocalHaze.current

    Box(modifier.fillMaxSize()) {
        // The world, full bleed. Every pane above it blurs this layer.
        BoxWithConstraints(
            Modifier.fillMaxSize().then(if (haze != null) Modifier.hazeSource(haze) else Modifier).background(GroundGradient),
        ) {
            val stageW = maxWidth * STAGE_SCALE
            val stageH = stageW / STAGE_ASPECT
            // The jar's base stands behind the stakes, so they read as pushed into its soil.
            val base = maxHeight - insets.calculateBottomPadding() - 250.dp
            Box(
                Modifier.align(Alignment.TopCenter).offset(y = base - stageH * STAGE_BASE).requiredSize(stageW, stageH),
            ) {
                VesselScene(engine, modelLoader, s.world, s.mood, Modifier.fillMaxSize())
                Fog(
                    density = if (vm.fogged) 1f else 0f,
                    interactive = vm.fogged,
                    onWiped = vm::startNow,
                    modifier = Modifier.fillMaxSize(),
                )
                if (vm.fogged) {
                    Text(
                        "Wipe the glass to start",
                        style = MaterialTheme.typography.titleMedium,
                        color = Glass.Ground.copy(alpha = 0.8f),
                        modifier = Modifier.align(Alignment.Center).offset(y = -stageH * 0.12f),
                    )
                }
            }
        }

        Column(Modifier.fillMaxSize().padding(top = insets.calculateTopPadding(), bottom = insets.calculateBottomPadding())) {
            Header(
                date = vm.today,
                title = when {
                    vm.fogged -> "Fog's still on"
                    vm.startSecondsLeft != null -> "Glass is clear"
                    else -> "Growing"
                },
                balance = s.balance,
                onShop = { shopOpen = true },
            )
            Spacer(Modifier.weight(1f))
            Stakes(vm, onEdit = { editing = it })
            Spacer(Modifier.height(14.dp))
            StartPill(vm, onAddTask = { editing = Draft.TaskDraft(Task(vm.newId(), "", listOf(Step(""))), isNew = true) })
            Spacer(Modifier.height(14.dp))
        }
    }

    if (shopOpen) {
        ModalBottomSheet(
            onDismissRequest = { shopOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Glass.Ground,
        ) {
            Shop(balance = s.balance, level = Rules.level(s.xp)) { item -> if (vm.buy(item)) shopOpen = false }
        }
    }

    editing?.let { start ->
        EditorSheet(
            start = start,
            newId = vm::newId,
            onSaveHabit = { vm.saveHabit(it); editing = null },
            onSaveTask = { vm.saveTask(it); editing = null },
            onDelete = { d ->
                when (d) {
                    is Draft.HabitDraft -> vm.deleteHabit(d.habit.id)
                    is Draft.TaskDraft -> vm.deleteTask(d.task.id)
                }
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun Header(date: LocalDate, title: String, balance: Int, onShop: () -> Unit) {
    val shown by animateIntAsState(balance, tween(900), label = "dew")
    val bump by animateFloatAsState(if (shown != balance) 1.18f else 1f, spring(dampingRatio = 0.4f), label = "bump")
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            AnimatedContent(title, transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(300)) }, label = "title") {
                Text(it, style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
            }
            Text(
                "${date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${date.dayOfMonth} ${date.month.getDisplayName(TextStyle.FULL, Locale.getDefault())}",
                style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
            )
        }
        Row(
            Modifier.pane(CircleShape).clickable(role = Role.Button, onClickLabel = "Open the shop", onClick = onShop)
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Glyph(GlyphKind.Drop, Glass.Dew, Modifier.scale(bump), size = 20.dp)
            Spacer(Modifier.width(6.dp))
            Text("$shown", style = MaterialTheme.typography.labelLarge, color = Glass.Dew)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(36.dp).clip(CircleShape).background(Glass.Moss), contentAlignment = Alignment.Center) {
                Glyph(GlyphKind.Plus, Glass.OnMoss, size = 18.dp)
            }
        }
    }
}

/** What the corner of a tag shows: the state at a glance, without reading the meta line. */
private enum class Mark { Open, Done, Now, None }

/**
 * Habits and open tasks as glass tags standing in the jar's soil. Done habits sink in. A tap
 * checks a habit or starts the now-task; a long press opens the editor. The last tag adds one.
 */
@Composable
private fun Stakes(vm: GameViewModel, onEdit: (Draft) -> Unit) {
    val today = vm.today
    val haptics = LocalHapticFeedback.current
    val open = vm.state.tasks.filterNot { it.isDone }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        vm.state.habits.forEach { h ->
            val done = today in h.doneOn
            Stake(
                title = h.name,
                meta = if (done) "done today" else habitMeta(h, today),
                mark = if (done) Mark.Done else Mark.Open,
                sunk = done,
                onClick = { if (!done) haptics.performHapticFeedback(HapticFeedbackType.Confirm); vm.checkHabit(h.id) },
                clickLabel = "Mark ${h.name} done",
                onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onEdit(Draft.HabitDraft(h, isNew = false)) },
                longClickLabel = "Edit ${h.name}",
            )
        }
        open.forEachIndexed { i, t ->
            val now = i == 0
            Stake(
                title = t.name,
                meta = if (now) "${t.steps.count { it.done }} of ${t.steps.size} steps" else "tap to do first",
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

private fun habitMeta(h: Habit, today: LocalDate): String = when (val s = h.schedule) {
    Schedule.Daily -> h.smallestVersion?.let { "or just $it" } ?: "daily"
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
    mark: Mark,
    sunk: Boolean,
    onClick: () -> Unit,
    clickLabel: String,
    onLongClick: () -> Unit,
    longClickLabel: String,
    faded: Boolean = false,
) {
    val press = remember { MutableInteractionSource() }
    val drop by animateDpAsState(if (sunk) 12.dp else 0.dp, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), label = "sink")
    Column(
        Modifier.width(116.dp).height(StakeHeight).offset(y = drop).alpha(if (faded) 0.7f else 1f)
            .pane(StakeShape, tint = if (mark == Mark.Done) Glass.MossDark.copy(alpha = 0.3f) else null, interaction = press)
            .combinedClickable(
                interactionSource = press, indication = ripple(),
                role = Role.Button, onClickLabel = clickLabel, onClick = onClick,
                onLongClickLabel = longClickLabel, onLongClick = onLongClick,
            )
            .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                title, style = MaterialTheme.typography.titleMedium, maxLines = 2,
                color = if (mark == Mark.Done) Glass.Muted else Glass.Ink, modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            MarkDot(mark)
        }
        Spacer(Modifier.weight(1f))
        Text(meta, style = MaterialTheme.typography.bodySmall, color = Glass.Muted, maxLines = 1)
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
 * The one primary action: the smallest next step of the now-task, two minutes at a time. With no
 * task waiting it adds one instead.
 */
@Composable
private fun StartPill(vm: GameViewModel, onAddTask: () -> Unit) {
    val task = vm.nowTask
    val left = vm.startSecondsLeft
    val step = task?.nextStep?.text
    val shape = RoundedCornerShape(34.dp)
    val solid = task != null && left == null
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(68.dp)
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
            .padding(start = 24.dp, end = 10.dp),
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
                style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1,
            )
            Text(
                when {
                    task == null -> "Add a task and start small"
                    left == null -> "just 2 minutes · ${task.name}"
                    left > 0 -> "%d:%02d left · tap when the step is done".format(left / 60, left % 60)
                    else -> "Two minutes are up. Keep going, or tap when done."
                },
                style = MaterialTheme.typography.bodyMedium, color = if (solid) fg.copy(alpha = 0.8f) else Glass.Muted, maxLines = 1,
            )
        }
        Box(Modifier.size(48.dp).clip(CircleShape).background(if (solid) Glass.OnMoss else Glass.Moss), contentAlignment = Alignment.Center) {
            Glyph(
                when {
                    task == null -> GlyphKind.Plus
                    left != null -> GlyphKind.Check
                    else -> GlyphKind.Play
                },
                if (solid) Glass.Moss else Glass.OnMoss, size = 22.dp,
            )
        }
    }
}

@Composable
private fun Shop(balance: Int, level: Int, onBuy: (ShopItem) -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
        Text("Plant something", style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
        Text("Things grow on the days you show up, not by paying.", style = MaterialTheme.typography.bodyMedium, color = Glass.Muted)
        Spacer(Modifier.height(16.dp))
        Catalog.forEach { item ->
            val locked = level < item.unlockLevel
            val affordable = balance >= item.price && !locked
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClickLabel = "Buy ${item.name}") { onBuy(item) }
                    .padding(vertical = 12.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(itemColor(item.id)))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, color = if (locked) Glass.Muted else Glass.Ink)
                    if (locked) Text("Level ${item.unlockLevel}", style = MaterialTheme.typography.bodySmall, color = Glass.Muted)
                }
                Glyph(GlyphKind.Drop, if (affordable) Glass.Dew else Glass.Muted, size = 16.dp)
                Spacer(Modifier.width(4.dp))
                Text("${item.price}", style = MaterialTheme.typography.titleMedium, color = if (affordable) Glass.Dew else Glass.Muted, textAlign = TextAlign.End)
            }
        }
    }
}

private fun itemColor(id: String) = when (id) {
    "fern" -> Color(0xFF4F8F2F)
    "mushroom" -> Glass.Cap
    "stone" -> Color(0xFF7F8F8A)
    "log" -> Color(0xFF8A5A33)
    else -> Glass.Dew
}
