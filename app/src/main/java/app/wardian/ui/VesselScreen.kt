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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wardian.core.Habit
import app.wardian.core.Rules
import app.wardian.core.Schedule
import app.wardian.core.ShopItem
import com.google.android.filament.Engine
import io.github.sceneview.loaders.ModelLoader
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VesselScreen(vm: GameViewModel, engine: Engine, modelLoader: ModelLoader, modifier: Modifier = Modifier) {
    val s = vm.state
    var shopOpen by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize()) {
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
        Box(Modifier.fillMaxWidth().weight(1f)) {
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
                    style = MaterialTheme.typography.titleSmall,
                    color = Glass.Ground.copy(alpha = 0.75f),
                    modifier = Modifier.align(Alignment.Center).offset(y = (-40).dp),
                )
            }
        }
        Stakes(vm)
        Spacer(Modifier.height(16.dp))
        StartPill(vm)
        Spacer(Modifier.height(12.dp))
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
}

@Composable
private fun Header(date: LocalDate, title: String, balance: Int, onShop: () -> Unit) {
    val shown by animateIntAsState(balance, tween(900), label = "dew")
    var last by remember { mutableStateOf(balance) }
    val bump by animateFloatAsState(if (shown != balance) 1.18f else 1f, spring(dampingRatio = 0.4f), label = "bump")
    if (shown == balance) last = balance
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "${date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${date.dayOfMonth} ${date.month.getDisplayName(TextStyle.FULL, Locale.getDefault())}",
                style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
            )
            AnimatedContent(title, transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(300)) }, label = "title") {
                Text(it, style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
            }
        }
        Row(
            Modifier.clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClickLabel = "Open the shop", onClick = onShop)
                .background(Color(0x22CFEEF9)).padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Glyph(GlyphKind.Drop, Glass.Dew, Modifier.scale(bump), size = 20.dp)
            Spacer(Modifier.width(6.dp))
            Text("$shown", style = MaterialTheme.typography.labelLarge, color = Glass.Dew)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(32.dp).clip(CircleShape).background(Glass.Moss), contentAlignment = Alignment.Center) {
                Glyph(GlyphKind.Plus, Glass.OnMoss, size = 18.dp)
            }
        }
    }
}

/** Habits and the now-task as plant-stake labels pushed into the moss. Done ones sink in. */
@Composable
private fun Stakes(vm: GameViewModel) {
    val today = vm.today
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        vm.state.habits.forEach { h ->
            val done = today in h.doneOn
            Stake(
                title = h.name,
                meta = if (done) "done today" else habitMeta(h, today),
                color = if (done) Glass.Slate else if (h.schedule is Schedule.TimesPerWeek) Glass.Moss else Glass.Label,
                onColor = if (done) Glass.Ink else if (h.schedule is Schedule.TimesPerWeek) Glass.OnMoss else Glass.OnLabel,
                sunk = done,
                onClick = { if (!done) haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.Confirm); vm.checkHabit(h.id) },
                clickLabel = "Mark ${h.name} done",
            )
        }
        vm.nowTask?.let { t ->
            Stake(
                title = t.name,
                meta = "task · ${t.steps.count { it.done }} of ${t.steps.size} steps",
                color = Glass.Peat,
                onColor = Glass.Label,
                sunk = false,
                onClick = vm::startNow,
                clickLabel = "Start ${t.name}",
            )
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

@Composable
private fun Stake(title: String, meta: String, color: Color, onColor: Color, sunk: Boolean, onClick: () -> Unit, clickLabel: String) {
    val drop by animateDpAsState(if (sunk) 16.dp else 0.dp, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), label = "sink")
    Column(
        Modifier.width(104.dp).offset(y = drop)
            .clickable(role = Role.Button, onClickLabel = clickLabel, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.fillMaxWidth().height(88.dp)
                .shadow(6.dp, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                .background(color).padding(10.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = onColor, maxLines = 2)
            Spacer(Modifier.weight(1f))
            Text(meta, style = MaterialTheme.typography.bodySmall, color = onColor.copy(alpha = 0.78f), maxLines = 2)
        }
        Canvas(Modifier.size(16.dp, 22.dp)) {
            drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height); close() }, color)
        }
    }
}

/** The one primary action: the smallest next step of the now-task, two minutes at a time. */
@Composable
private fun StartPill(vm: GameViewModel) {
    val task = vm.nowTask
    val left = vm.startSecondsLeft
    val step = task?.nextStep?.text
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(68.dp).clip(RoundedCornerShape(34.dp))
            .background(if (left != null) Glass.Ground else Glass.Moss)
            .clickable(enabled = task != null, role = Role.Button, onClickLabel = if (left == null) "Start for two minutes" else "Mark step done") {
                if (left == null) vm.startNow() else vm.finishStep()
            }
            .padding(start = 24.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fg = if (left != null) Glass.Ink else Glass.OnMoss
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
                    task == null -> "Add a task to start small"
                    left == null -> "just 2 minutes · ${task.name}"
                    left > 0 -> "%d:%02d left · tap when the step is done".format(left / 60, left % 60)
                    else -> "Two minutes are up. Keep going, or tap when done."
                },
                style = MaterialTheme.typography.bodyMedium, color = fg.copy(alpha = 0.8f), maxLines = 1,
            )
        }
        Box(Modifier.size(48.dp).clip(CircleShape).background(if (left != null) Glass.Moss else Glass.OnMoss), contentAlignment = Alignment.Center) {
            Glyph(if (left != null) GlyphKind.Plus else GlyphKind.Play, if (left != null) Glass.OnMoss else Glass.Moss, size = 22.dp)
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
