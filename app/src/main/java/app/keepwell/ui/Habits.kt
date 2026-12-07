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
import app.keepwell.core.describe
import app.keepwell.core.Habit
import app.keepwell.core.Quits
import app.keepwell.core.Rhythms
import app.keepwell.core.Routines
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.GhostButton
import app.keepwell.core.ScreenLock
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
import app.keepwell.audio.Sfx
import app.keepwell.ui.kit.kwClickable
import app.keepwell.ui.kit.kwFrame
import app.keepwell.ui.kit.BurstStyle
import app.keepwell.ui.kit.CheerColors
import app.keepwell.ui.kit.FlameFlare
import app.keepwell.ui.kit.KwMotion
import app.keepwell.ui.kit.KwToast
import app.keepwell.ui.kit.LocalFlights
import app.keepwell.ui.kit.countUp
import app.keepwell.ui.kit.kwBurst
import app.keepwell.ui.kit.kwGlow
import app.keepwell.ui.kit.kwPop
import app.keepwell.ui.kit.kwStamp
import app.keepwell.ui.kit.rememberCheer
import app.keepwell.ui.kit.rememberKwHaptics
import app.keepwell.core.Piles
import app.keepwell.core.Res
import app.keepwell.core.Streaks
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.withFrameNanos
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.zIndex
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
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
            .kwClickable(onClickLabel = "Open today", onClick = onOpen)
            .height(30.dp)
            .kwFrame(
                Corners(15.dp), CssRadial(0.5f, 0.3f, true, listOf(0f to Color(0xFFF8EDD2), 1f to Color(0xFFE6CF9E))),
                rings = listOf(Ring(1.5.dp, KwColors.Bronze)),
            )
            .semantics { contentDescription = "Today, $kept of ${habits.size} habits kept" }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        BasicText("Today", Modifier.padding(end = 3.dp), style = Kw.type.section.copy(color = KwColors.Crimson))
        for (h in habits.take(6)) WaxSeal(if (vm.today in h.doneOn) SealState.Kept else SealState.Open, size = 16.dp)
        if (habits.size > 6) BasicText("+${habits.size - 6}", style = Kw.type.label.copy(color = KwColors.InkMuted))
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
    onBuild: (() -> Unit)? = null,
    onTrain: (() -> Unit)? = null,
    /** Opens the urge timer of a quit habit, starting it when none runs. */
    onUrge: (String) -> Unit = { vm.startUrge(it) },
) {
    val s = vm.state
    val today = vm.today
    Sheet(
        visible, onClose, "Today",
        bottomBar = {
            SheetTabs(
                listOf(
                    SheetTab("Habits", Rules.forToday(s.habits, today).let { h -> "${h.count { today in it.doneOn }}/${h.size} kept" }),
                    SheetTab("Focus", vm.focusSecondsLeft?.let { "%d:%02d left".format(it / 60, it % 60) } ?: "${vm.focusPlanned} min"),
                ),
                tab, onTab,
            )
        },
    ) {
        when (tab) {
            0 -> HabitList(vm, onEdit, onTrader, onUrge)
            else -> FocusPicker(vm, onOpen = onFocus, onBuild = onBuild, onTrain = onTrain)
        }
    }
}

@Composable
private fun ColumnScope.HabitList(vm: GameUi, onEdit: (Draft) -> Unit, onTrader: () -> Unit, onUrge: (String) -> Unit) {
    val today = vm.today
    val at = vm.timeOfDay
    val habits = vm.state.habits
    // A timed habit whose window is open now leads the list on its own card: it is the one thing
    // that cannot wait.
    val live = habits.filter { it.window?.contains(at) == true && today !in it.doneOn }
    // Where the list starts on screen, just under the sheet's header, for flights out of it.
    var top by remember { mutableFloatStateOf(Float.NaN) }
    // Timed habits kept from LiveHabit while this sheet is open, so their newly mounted HabitLine plays its celebration.
    var justKept by remember { mutableStateOf(emptySet<String>()) }
    Spacer(Modifier.fillMaxWidth().onGloballyPositioned { top = it.boundsInRoot().top })
    for (h in live) {
        Box(Modifier.coachTarget("habit:${h.id}")) {
            LiveHabit(vm, h, onEdit, onTrader, onKeep = { justKept = justKept + h.id })
        }
        Spacer(Modifier.height(10.dp))
    }
    val counted = Rules.forToday(habits, today)
    val cues = Routines.cues(vm.state)
    // The rows as they show, top to bottom: a routine's habits stand together under its cue, where
    // its first habit stands in the list.
    val group = HashMap<String, String>()
    val order = buildList {
        val seen = mutableSetOf<String>()
        for (h in habits) {
            if (h in live) continue
            val cue = h.routine?.takeIf { it in cues }
            if (cue == null) add(h.id)
            else if (seen.add(cue)) Routines.of(vm.state, cue).forEach { m -> if (m !in live) { add(m.id); group[m.id] = cue } }
        }
    }
    val reorder = remember { Reorder() }
    reorder.order = order
    reorder.group = group
    val kw = rememberKwHaptics()
    val longPress = LocalHapticFeedback.current
    // A row held still and let go opens the editor, as a long press always did; held and dragged, it moves.
    fun row(h: Habit) = Modifier.reorderable(
        reorder, h.id,
        onLift = { longPress.performHapticFeedback(HapticFeedbackType.LongPress) },
        onDrop = { still, sorted ->
            when {
                still -> onEdit(Draft.HabitDraft(h, isNew = false))
                sorted != null -> { kw.light(); vm.sortHabits(sorted) }
            }
        },
    ).semantics { onLongClick("Edit ${h.name}") { onEdit(Draft.HabitDraft(h, isNew = false)); true } }
    // The last habit of the day and a whole routine kept are the big moments: their rows glow
    // and the phone gives a stronger knock, once even when one keep completes both.
    val allKept = counted.isNotEmpty() && counted.all { today in it.doneOn }
    val dayCheer = rememberCheer(allKept)
    val big = rememberCheer(cues.count { Routines.complete(vm.state, it, today) } + if (allKept) 1 else 0)
    val haptics = rememberKwHaptics()
    LaunchedEffect(big) {
        if (big == 0) return@LaunchedEffect
        delay(KwMotion.Stamp.toLong())
        haptics.strong()
    }
    Column(Modifier.fillMaxWidth().kwGlow(dayCheer)) {
        SectionLabel("Habits · ${counted.count { today in it.doneOn }} of ${counted.size} kept", Modifier.kwPop(dayCheer, delay = KwMotion.Stamp))
        vm.screen?.let { lock ->
            val bank = ScreenLock.bank(ScreenLock.kept(habits, today), lock.plan.on(today).perHabit, lock.focusMinutes)
            ScreenTimeLine(lock, bank, today, Modifier.padding(bottom = 8.dp))
        }
        val shown = mutableSetOf<String>()
        for (h in habits) {
            if (h in live) continue
            val cue = h.routine?.takeIf { it in cues }
            if (cue == null) {
                key(h.id) { Column(row(h)) { if (h.quit) QuitLine(vm, h, onUrge) else HabitLine(vm, h, sheetTop = { top }, cheered = h.id in justKept) } }
                continue
            }
            if (!shown.add(cue)) continue
            val members = Routines.of(vm.state, cue)
            val kept = members.count { today in it.doneOn }
            key(cue) {
                val cheer = rememberCheer(kept == members.size)
                // A habit dragged out of its routine is drawn over the rows after the routine too.
                Column(Modifier.fillMaxWidth().zIndex(if (members.any { it.id == reorder.id }) 1f else 0f).kwGlow(cheer)) {
                    RoutineHeader(cue, kept, members.size, Routines.bonus(vm.state, cue), cheer)
                    for (m in members) if (m !in live) key(m.id) { Column(row(m)) { HabitLine(vm, m, indent = true, sheetTop = { top }, cheered = m.id in justKept) } }
                }
            }
        }
    }
    AddRow(vm, onEdit)
    Note("Long press a habit to change it, or hold and drag it to move it.", Modifier.padding(top = 10.dp, start = 4.dp), small = true)
}

/**
 * The Today list's rows while one is dragged: which one, how far, and where each row stood before
 * the drag, in root coordinates. The others make room as the dragged row passes their middles.
 */
private class Reorder {
    var id by mutableStateOf<String?>(null)
    var dy by mutableFloatStateOf(0f)
    var order: List<String> = emptyList()
    /** The routine cue of each row shown under one. */
    var group: Map<String, String> = emptyMap()
    /** Each row's bounds while nothing is dragged. */
    val rows = HashMap<String, Rect>()
    /** [rows] as they were when the drag began, since a moving row reports moved bounds. */
    var frozen: Map<String, Rect> = emptyMap()

    /** Where the dragged row would land among the other rows. */
    fun slot(): Int {
        val d = id ?: return 0
        val f = frozen[d] ?: return order.indexOf(d)
        val middle = f.center.y + dy
        val others = order.filter { it != d }
        val to = others.count { (frozen[it]?.center?.y ?: 0f) < middle }
        val cue = group[d]
        // A routine's habits always show together under its cue, so one of them moves only among the others.
        if (cue != null) {
            val lo = others.indexOfFirst { group[it] == cue }
            return if (lo < 0) to else to.coerceIn(lo, others.indexOfLast { group[it] == cue } + 1)
        }
        // A habit dropped inside a routine would show after it, so it goes to the nearer end instead.
        val inside = others.getOrNull(to - 1)?.let(group::get) ?: return to
        if (others.getOrNull(to)?.let(group::get) != inside) return to
        val lo = others.indexOfFirst { group[it] == inside }
        val hi = others.indexOfLast { group[it] == inside } + 1
        return if (to - lo <= hi - to) lo else hi
    }

    /** The rows' order with the dragged one at [slot], or null when it stays where it was. */
    fun sorted(): List<String>? {
        val d = id ?: return null
        val to = slot()
        if (to == order.indexOf(d)) return null
        return order.filter { it != d }.toMutableList().apply { add(to, d) }
    }

    /** How far row [row] moves out of the way of the dragged one. */
    fun shift(row: String): Float {
        val d = id ?: return 0f
        if (row == d) return dy
        val from = order.indexOf(d)
        val i = order.indexOf(row)
        if (from < 0 || i < 0) return 0f
        val j = if (i > from) i - 1 else i
        val now = if (j < slot()) j else j + 1
        val h = frozen[d]?.height ?: 0f
        return when { now > i -> h; now < i -> -h; else -> 0f }
    }
}

/**
 * Lets a row of [r] be lifted by a long press and dragged up or down. It listens before the row's
 * own tap and the sheet's scroll, so once lifted neither of them sees the finger. [onDrop] gets
 * whether the finger stayed still, and the rows' new order, or null when the row stays where it was.
 */
private fun Modifier.reorderable(
    r: Reorder,
    id: String,
    onLift: () -> Unit,
    onDrop: (still: Boolean, sorted: List<String>?) -> Unit,
): Modifier = composed {
    val shift by animateFloatAsState(if (r.id == null || r.id == id) 0f else r.shift(id), tween(KwMotion.Fast), label = "make room")
    val dropNow by rememberUpdatedState(onDrop)
    val liftNow by rememberUpdatedState(onLift)
    this
        .onGloballyPositioned { if (r.id == null) r.rows[id] = it.boundsInRoot() }
        .pointerInput(id) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val slop = viewConfiguration.touchSlop
                // A lift before the long press is the row's tap, and a slide is the sheet's scroll.
                val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        if (!c.pressed || (c.position - down.position).getDistance() > slop) break
                    }
                }
                if (early != null) return@awaitEachGesture
                r.frozen = HashMap(r.rows)
                r.dy = 0f
                r.id = id
                liftNow()
                var far = 0f
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    e.changes.forEach { it.consume() }
                    val c = e.changes.firstOrNull { it.id == down.id }
                    if (c == null || !c.pressed) {
                        val sorted = r.sorted()
                        r.id = null
                        r.dy = 0f
                        // A finger the system took away drops nothing.
                        if (c != null) dropNow(far <= slop, sorted)
                        return@awaitEachGesture
                    }
                    r.dy = c.position.y - down.position.y
                    far = maxOf(far, abs(r.dy))
                }
            }
        }
        .zIndex(if (r.id == id) 1f else 0f)
        .graphicsLayer {
            translationY = if (r.id == id) r.dy else if (r.id == null) 0f else shift
            val up = if (r.id == id) 1.03f else 1f
            scaleX = up
            scaleY = up
        }
}

/** One habit in the Today list: tap to keep it. The list round it takes a long press. */
@Composable
private fun HabitLine(
    vm: GameUi,
    h: Habit,
    indent: Boolean = false,
    sheetTop: () -> Float = { Float.NaN },
    cheered: Boolean = false,
) {
    val today = vm.today
    val at = vm.timeOfDay
    val kw = rememberKwHaptics()
    val done = today in h.doneOn
    // A weekly habit whose count is met can still be ticked, but it asks nothing more this week.
    val met = !done && !Rules.isDue(h, today)
    val closed = !done && h.window != null && !h.window.contains(at)
    // A habit kept while the owner watches: the seal stamps, sparks fly in its resource's colour,
    // the amount counts up and the gain flies to its pile (a gain for the store flies from its bar).
    // A timed habit kept from LiveHabit mounts here already done, so [cheered] fires the same cheer once.
    val cheer = rememberCheer(done) + if (done && cheered) 1 else 0
    // A kept habit brings in its share of the day's harvest: some of every resource the yards yield.
    val pay = Rules.harvestShare(vm.state, h, today)
    val n = pay.parts.sumOf { it.second }
    val main = pay.parts.maxByOrNull { it.second }?.first ?: h.yields
    val streak = if (cheer > 0) Streaks.milestone(h, today) else null
    val flights = LocalFlights.current
    val piled = Piles.yard(main)?.let { y -> vm.state.buildings.any { it.kind == y } } == true
    val density = LocalDensity.current
    LaunchedEffect(cheer) {
        if (cheer == 0 || n == 0 || flights == null) return@LaunchedEffect
        // A pile shown for the first time has its place only after a layout.
        withFrameNanos { }
        // The storage bars hide while Today is open, and the sheet may cover the pile: then the
        // gain flies up out of the sheet and fades into the village.
        val edge = sheetTop() - with(density) { 64.dp.toPx() }
        val pile = if (piled) flights.target("pile:${main.name}") else null
        if (pile != null && pile.y < edge) flights.launch(main.icon, pile, 2)
        else if (!edge.isNaN()) flights.launchUp(main.icon, edge, 2)
    }
    Box {
        TapRow(
            onClick = { if (!done) { if (!closed) kw.light(); vm.checkHabit(h.id) } },
            clickLabel = if (done) "${h.name} is done today" else "Mark ${h.name} done",
            faded = done || met || closed, vertical = 6.dp,
            sound = if (closed) null else Sfx.Tap,
            modifier = Modifier.coachTarget("habit:${h.id}").padding(start = if (indent) 14.dp else 0.dp),
        ) {
            Box {
                WaxSeal(
                    if (done) SealState.Kept else SealState.Open,
                    Modifier
                        .kwBurst(cheer, CheerColors.of(h.yields.fill), if (h.yields.organic) BurstStyle.Petals else BurstStyle.Sparks, delay = KwMotion.Stamp)
                        .let { if (done && cheered) it.kwStamp(cheer) else it },
                )
                if (streak != null) FlameFlare(cheer, Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-10).dp))
            }
            RowText(h.name, habitMeta(h, today, done, at), Modifier.weight(1f), titleColor = if (done || met || closed) KwColors.InkFaint else KwColors.Ink)
            // A weekly habit whose count is met pays nothing more this week, so it shows no amount.
            if (n > 0) Column(
                Modifier.kwPop(cheer, delay = KwMotion.Stamp + KwMotion.Count).clearAndSetSemantics { contentDescription = "brings a deed and ${pay.describe()}" },
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // The deed leads: it is what a kept habit lets the village do today. The harvest share is the small print.
                Amount(KwIcon.Seal, "+1", large = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // The count starts with the stamp and from 1, so it never reads "+0".
                    for ((r, k) in pay.parts) Amount(r.icon, "+${countUp(k, cheer, from = minOf(1, k))}", iconSize = 14.dp)
                }
            }
        }
        // Inside the kept row, left of its amount, so it covers no other row.
        if (streak != null) KwToast("$streak days in a row", KwIcon.Flame, cheer, Modifier.align(Alignment.CenterEnd).offset(x = (-72).dp))
    }
    Spacer(Modifier.height(6.dp))
}

/**
 * A quit habit in the Today list: its days without, and Urge, which starts the timer that shows what
 * to do instead. In the evening it asks for the day ("Not today"); "I slipped" is there all day and
 * takes nothing away. It shows the owner's day, so after midnight it still asks for the evening before.
 */
@Composable
fun QuitLine(vm: GameUi, h: Habit, onUrge: (String) -> Unit, modifier: Modifier = Modifier) {
    val at = vm.timeOfDay
    val day = Rhythms.day(vm.state, vm.today, at)
    val kw = rememberKwHaptics()
    val done = day in h.doneOn
    val slipped = day in h.slipped
    val evening = Quits.blockedConfirm(vm.state, at) == null
    val n = Quits.days(h)
    val urge = vm.urgeSecondsLeft?.takeIf { vm.state.urge?.habit == h.id }
    Column(modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        // The row itself takes no tap: its buttons act, and a long press on it opens the editor.
        TapRow(
            onClick = null,
            faded = done || slipped, vertical = 6.dp,
            modifier = Modifier.coachTarget("habit:${h.id}"),
        ) {
            WaxSeal(if (done) SealState.Kept else if (slipped) SealState.Missed else SealState.Open)
            RowText(h.name, quitMeta(n, done, slipped, evening), Modifier.weight(1f), titleColor = if (done || slipped) KwColors.InkFaint else KwColors.Ink)
            KwButton(
                if (urge != null) "%d:%02d".format(urge / 60, urge % 60) else "Urge", { onUrge(h.id) },
                Modifier.semantics { role = Role.Button }, tone = ButtonTone.Gold, size = ButtonSize.Small,
            )
        }
        if (!done && !slipped) Row(
            Modifier.fillMaxWidth().padding(start = 48.dp, top = 2.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (evening) KwButton(
                "Not today", { kw.light(); vm.confirmQuit(h.id) },
                Modifier.weight(1f).semantics { role = Role.Button }, tone = ButtonTone.Gold, size = ButtonSize.Small,
            ) else Spacer(Modifier.weight(1f))
            GhostButton("I slipped", { vm.slipQuit(h.id) }, Modifier.semantics { role = Role.Button }, color = KwColors.InkMuted)
        }
    }
}

/** "23 days without · Confirm from 18:00", and the like, for a quit habit's row. */
fun quitMeta(n: Int, done: Boolean, slipped: Boolean, evening: Boolean): String {
    val days = "$n ${if (n == 1) "day" else "days"} without"
    return when {
        done -> "$days · Kept today"
        slipped -> "$days · Tomorrow is a new day"
        evening -> "$days · How did today go?"
        else -> "$days · Confirm from ${clockText(Rhythms.CLOSE_OPENS)}"
    }
}

/** Food and timber grow, so they shed petals; iron and embers throw sparks. */
private val Res.organic get() = this == Res.Food || this == Res.Timber

/**
 * A routine's cue over its habits, with how many are kept and the embers the whole routine brings.
 * When [cheer] rises the routine was just kept: its "Kept" badge stamps in and throws embers.
 */
@Composable
private fun RoutineHeader(cue: String, kept: Int, of: Int, bonus: Int, cheer: Int = 0) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 6.dp)
            .clearAndSetSemantics { contentDescription = "Routine $cue: $kept of $of kept. All of them bring $bonus embers." },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(cue, style = Kw.type.titleSmall.copy(color = KwColors.Ink))
            BasicText(if (kept == of) "Routine kept today" else "Routine · $kept of $of", style = Kw.type.bodySmall.copy(color = KwColors.InkMuted))
        }
        Amount(
            KwIcon.Embers, if (kept == of) "Kept" else "+$bonus",
            Modifier.kwBurst(cheer, CheerColors.Embers, count = 11, reach = 40.dp, delay = KwMotion.Stamp * 2).kwStamp(cheer, delay = KwMotion.Stamp),
        )
    }
}

/**
 * A timed habit with its window open: what it brings, the time left and a button to keep it. While
 * the trader's cart stands by the Hearth, a line under it opens his sheet.
 */
@Composable
private fun LiveHabit(vm: GameUi, h: Habit, onEdit: (Draft) -> Unit, onTrader: () -> Unit, onKeep: () -> Unit) {
    val w = h.window ?: return
    val at = vm.timeOfDay
    val haptics = LocalHapticFeedback.current
    val kw = rememberKwHaptics()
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
                val pay = Rules.harvestShare(vm.state, h, vm.today)
                if (!pay.isEmpty) {
                    Amount(KwIcon.Seal, "+1", Modifier.clearAndSetSemantics { contentDescription = "brings a deed" }, large = true)
                    for ((r, k) in pay.parts) Amount(r.icon, "+$k", Modifier.clearAndSetSemantics { contentDescription = "brings $k ${r.label}" })
                    Amount(KwIcon.Embers, "+${Rules.TIMED_EMBERS}", Modifier.clearAndSetSemantics { contentDescription = "and ${Rules.TIMED_EMBERS} embers for keeping it in its window" })
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WaxSeal(SealState.Now, size = 40.dp)
            KwButton(
                "Keep it now", { kw.light(); onKeep(); vm.checkHabit(h.id) },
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
