package app.keepwell.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.keepwell.core.Habit
import app.keepwell.core.HabitDay
import app.keepwell.core.HabitIcon
import app.keepwell.core.Homes
import app.keepwell.core.Piles
import app.keepwell.core.Rhythms
import app.keepwell.core.Rules
import app.keepwell.core.Schedule
import app.keepwell.core.Streaks
import app.keepwell.ui.kit.Amount
import app.keepwell.ui.kit.BurstStyle
import app.keepwell.ui.kit.CheerColors
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.FlameFlare
import app.keepwell.ui.kit.FramedPanel
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.KwMotion
import app.keepwell.ui.kit.LocalFlights
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.MarkState
import app.keepwell.ui.kit.KeptMark
import app.keepwell.ui.kit.coachTarget
import app.keepwell.ui.kit.kwBurst
import app.keepwell.ui.kit.kwClickable
import app.keepwell.ui.kit.kwFrame
import app.keepwell.ui.kit.kwGlow
import app.keepwell.ui.kit.kwHold
import app.keepwell.ui.kit.kwPop
import app.keepwell.ui.kit.rememberCheer
import app.keepwell.ui.kit.rememberHoldProgress

/** The drawing of a habit's picture. */
val HabitIcon.icon: KwIcon
    get() = when (this) {
        HabitIcon.Phone -> KwIcon.HabitPhone
        HabitIcon.Teeth -> KwIcon.HabitTeeth
        HabitIcon.Water -> KwIcon.HabitWater
        HabitIcon.Mind -> KwIcon.HabitMind
        HabitIcon.Stretch -> KwIcon.HabitStretch
        HabitIcon.Lift -> KwIcon.HabitLift
        HabitIcon.Run -> KwIcon.HabitRun
        HabitIcon.Walk -> KwIcon.HabitWalk
        HabitIcon.Write -> KwIcon.HabitWrite
        HabitIcon.Read -> KwIcon.HabitRead
        HabitIcon.Code -> KwIcon.HabitCode
        HabitIcon.Study -> KwIcon.HabitStudy
        HabitIcon.Music -> KwIcon.HabitMusic
        HabitIcon.Clean -> KwIcon.HabitClean
        HabitIcon.Sleep -> KwIcon.HabitSleep
        HabitIcon.Wake -> KwIcon.HabitWake
        HabitIcon.Eat -> KwIcon.HabitEat
        HabitIcon.Save -> KwIcon.HabitSave
        HabitIcon.Care -> KwIcon.HabitCare
        HabitIcon.Grow -> KwIcon.HabitGrow
        HabitIcon.Star -> KwIcon.HabitStar
    }

/** The picture a habit wears. */
val Habit.picture: KwIcon get() = HabitIcon.of(this).icon

private val TokenWidth = 76.dp
private val TokenGap = 4.dp

/**
 * The home board: today's habits as big medals at the foot of the village. Holding a medal keeps its
 * habit, and the village answers above it: the camera turns to the habit's home, its villager goes
 * to work and a find grows. A tap on a medal or on the head opens the whole list ([TodaySheet]). The
 * ring round the gift fills with the day's habits, and a full day brings the gift ([GiftToken]).
 */
@Composable
fun HomeBoard(vm: GameUi, modifier: Modifier = Modifier, onOpen: () -> Unit, onAdd: () -> Unit, onGift: () -> Unit = {}) {
    val s = vm.state
    val today = vm.today
    val counted = Rules.forToday(s.habits, today)
    val kept = counted.count { today in it.doneOn }
    val full = counted.isNotEmpty() && kept == counted.size
    val dayCheer = rememberCheer(full)
    // Working out the line keeps each open habit on a copy of the village, so it runs once per change.
    val line = remember(s, today, vm.timeOfDay) { Rhythms.boardLine(s, today, vm.timeOfDay) }
    FramedPanel(modifier.fillMaxWidth().kwGlow(dayCheer), contentPadding = 0.dp) {
        Row(
            Modifier.fillMaxWidth()
                .kwClickable(onClickLabel = "Open today", depth = 0.98f, onClick = onOpen)
                .coachTarget("today")
                .padding(start = 14.dp, end = 12.dp, top = 11.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText("Today", style = Kw.type.titleSmall.copy(color = KwColors.Ink))
                    if (counted.isNotEmpty()) BasicText(
                        "$kept/${counted.size}",
                        Modifier.kwPop(rememberCheer(kept), delay = KwMotion.Stamp).semantics { contentDescription = "$kept of ${counted.size} habits kept" },
                        style = Kw.type.number.copy(color = if (full) KwColors.LeafDeep else KwColors.InkMuted),
                    )
                }
                BasicText(line, Modifier.padding(top = 1.dp), style = Kw.type.bodySmall.copy(color = KwColors.InkMuted), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Amount(
                KwIcon.Seal, "${s.deeds}",
                Modifier.coachTarget("deeds").kwPop(rememberCheer(s.deeds), delay = KwMotion.Stamp).padding(horizontal = 10.dp)
                    .clearAndSetSemantics { contentDescription = "${s.deeds} deeds. Each kept habit gives one." },
            )
            val daily = s.habits.filter { it.schedule == Schedule.Daily }
            GiftToken(
                if (daily.isEmpty()) 0f else daily.count { today in it.doneOn }.toFloat() / daily.size, s.gifts.waiting, onGift,
                Modifier.coachTarget("gift").kwPop(rememberCheer(s.gifts.won)),
            )
        }
        val scroll = rememberScrollState()
        // The board opens on the first habit still to keep, so nobody scrolls past what is done.
        val first = remember { s.habits.indexOfFirst { Homes.day(it, today, vm.timeOfDay) == HabitDay.Open } }
        val step = with(LocalDensity.current) { (TokenWidth + TokenGap).roundToPx() }
        LaunchedEffect(Unit) {
            if (first < 3) return@LaunchedEffect
            withFrameNanos { }
            scroll.scrollTo((first - 1) * step)
        }
        Row(
            Modifier.fillMaxWidth().fadeEdges(scroll).horizontalScroll(scroll).padding(start = 8.dp, end = 8.dp, top = 5.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(TokenGap),
        ) {
            for (h in s.habits) key(h.id) { HabitToken(vm, h, onOpen) }
            AddToken(first = s.habits.isEmpty(), onAdd)
        }
    }
}

/** Darkens the edge the row can still scroll to, so a medal cut off there reads as more to come. */
private fun Modifier.fadeEdges(scroll: ScrollState): Modifier = drawBehind {
    val w = 10.dp.toPx()
    if (scroll.canScrollForward) drawRect(
        androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.Transparent, KwColors.Shade.copy(alpha = 0.10f)), size.width - w, size.width),
        Offset(size.width - w, 0f), Size(w, size.height),
    )
    if (scroll.canScrollBackward) drawRect(
        androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(KwColors.Shade.copy(alpha = 0.10f), Color.Transparent), 0f, w),
        Offset.Zero, Size(w, size.height),
    )
}

/**
 * One habit as a medal. Held for [app.keepwell.ui.kit.HoldMs] it is kept: the ring round it fills, the seal stamps down,
 * sparks fly and the gain flies to its pile in the village. A quit habit and a timed one outside its
 * window cannot be kept here, so a hold on them says why.
 */
@Composable
private fun HabitToken(vm: GameUi, h: Habit, onOpen: () -> Unit) {
    val s = vm.state
    val at = vm.timeOfDay
    val today = if (h.quit) Rhythms.day(s, vm.today, at) else vm.today
    val day = Homes.day(h, today, at)
    val done = day == HabitDay.Kept
    val waiting = h.window?.let { !done && at.isBefore(it.opens) } == true
    val live = h.window?.let { !done && it.contains(at) } == true
    val quiet = done || waiting || day == HabitDay.Missed || day == HabitDay.Rest
    val hold = rememberHoldProgress()
    val cheer = rememberCheer(done)
    val streak = if (cheer > 0) Streaks.milestone(h, today) else null
    val pay = Rules.harvestShare(s, h, today)
    val main = pay.parts.maxByOrNull { it.second }?.first ?: h.yields
    val flights = LocalFlights.current
    LaunchedEffect(cheer) {
        if (cheer == 0 || pay.isEmpty || flights == null) return@LaunchedEffect
        // A pile shown for the first time has its place only after a layout.
        withFrameNanos { }
        val piled = Piles.yard(main)?.let { y -> s.buildings.any { it.kind == y } } == true
        (if (piled) flights.target("pile:${main.name}") else null)?.let { flights.launch(main.icon, it, 3) }
    }
    fun keep() = if (h.quit) vm.confirmQuit(h.id) else vm.checkHabit(h.id)
    val state = when {
        done -> "Kept today"
        waiting -> "Opens at ${clockText(h.window!!.opens)}"
        day == HabitDay.Missed -> "Closed today"
        day == HabitDay.Rest -> "Met this week"
        else -> "Open"
    }
    Column(
        Modifier.width(TokenWidth)
            .coachTarget("habit:${h.id}")
            .kwHold(hold, onTap = onOpen) { if (!done) keep() }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                stateDescription = state
                contentDescription = h.name
                if (!done) onClick("Keep ${h.name}") { keep(); true }
                onLongClick("Open today") { onOpen(); true }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(66.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(56.dp)
                    .graphicsLayer { val k = 1f - 0.09f * hold.value; scaleX = k; scaleY = k }
                    .kwPop(cheer, delay = KwMotion.Stamp, by = 0.14f)
                    .drawBehind { holdRing(hold.value, live) }
                    .kwFrame(
                        Corners.Circle,
                        KwBrush.solid(if (done) KwColors.LeafTint else if (live) KwColors.CoralTint else if (quiet) KwColors.Well else h.yields.fill.tint),
                        rings = if (done) listOf(Ring(2.5.dp, KwColors.Leaf)) else emptyList(),
                    )
                    .kwBurst(cheer, CheerColors.of(h.yields.fill), BurstStyle.Sparks, count = 14, reach = 52.dp, delay = KwMotion.Stamp),
                contentAlignment = Alignment.Center,
            ) { KwIconImage(h.picture, 36.dp, Modifier.alpha(if (quiet && !done) 0.45f else 1f)) }
            if (done) KeptMark(MarkState.Kept, Modifier.align(Alignment.BottomEnd), size = 24.dp)
            if (waiting) TimeTag(clockText(h.window!!.opens), Modifier.align(Alignment.BottomCenter))
            weekly(h, today)?.takeIf { !done && !waiting }?.let { TimeTag(it, Modifier.align(Alignment.BottomCenter)) }
            if (streak != null) FlameFlare(cheer, Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp), size = 30.dp)
        }
        BasicText(
            h.name.trim(), Modifier.fillMaxWidth().padding(top = 1.dp),
            style = Kw.type.bodySmall.copy(lineHeight = 15.sp, color = if (quiet) KwColors.InkFaint else KwColors.Ink, textAlign = TextAlign.Center),
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** "1/3" for a habit kept a few times a week, null for a daily one. */
private fun weekly(h: Habit, today: java.time.LocalDate): String? {
    val times = (h.schedule as? Schedule.TimesPerWeek)?.times ?: return null
    val monday = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
    return "${h.doneOn.count { !it.isBefore(monday) && !it.isAfter(today) }}/$times"
}

/** The green ring that fills round a medal while it is held; a live one glows faintly at rest. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.holdRing(p: Float, live: Boolean) {
    val r = size.minDimension / 2 + 5.dp.toPx()
    if (live) drawCircle(KwColors.Coral.copy(alpha = 0.28f), r + 1.dp.toPx())
    if (p <= 0f) return
    val at = Offset(center.x - r, center.y - r)
    val box = Size(r * 2, r * 2)
    drawCircle(KwColors.Leaf.copy(alpha = 0.16f * p), r + 5.dp.toPx())
    drawArc(KwColors.Line, 0f, 360f, false, at, box, style = Stroke(5.dp.toPx()))
    drawArc(KwColors.Leaf, -90f, 360f * p, false, at, box, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
}

@Composable
private fun TimeTag(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier.kwFrame(Corners.Circle, KwBrush.solid(KwColors.Ink), rings = listOf(Ring(1.5.dp, KwColors.Card)))
            .padding(horizontal = 7.dp, vertical = 1.dp),
    ) { BasicText(text, style = Kw.type.caption.copy(color = KwColors.OnDark)) }
}

/** The last medal: a new habit. On an empty board it is a whole row that asks for the first one. */
@Composable
private fun AddToken(first: Boolean, onAdd: () -> Unit) {
    if (first) {
        Row(
            Modifier.kwClickable(onClickLabel = "Add a habit", onClick = onAdd).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Disc(48.dp)
            BasicText("Add your first habit", style = Kw.type.title.copy(color = KwColors.Ink))
        }
        return
    }
    Column(
        Modifier.width(TokenWidth).kwClickable(onClickLabel = "Add a habit", onClick = onAdd).semantics { contentDescription = "New habit" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(66.dp), contentAlignment = Alignment.Center) { Disc(44.dp) }
        BasicText("New", Modifier.padding(top = 1.dp).clearAndSetSemantics { }, style = Kw.type.bodySmall.copy(color = KwColors.InkFaint))
    }
}

@Composable
private fun Disc(size: Dp) {
    Box(
        Modifier.size(size).drawBehind {
            drawCircle(KwColors.Page)
            drawCircle(
                KwColors.Edge, this.size.minDimension / 2 - 1.dp.toPx(),
                style = Stroke(2.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
            )
        },
        contentAlignment = Alignment.Center,
    ) { KwIconImage(KwIcon.Plus, size * 0.5f) }
}
