package app.keepwell.ui

import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import app.keepwell.core.Cairns
import android.app.Activity
import android.content.ContextWrapper
import android.view.View
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animate
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.keepwell.core.Tour
import app.keepwell.ui.kit.KwShadow
import app.keepwell.ui.kit.KwRadius
import app.keepwell.ui.kit.kwReducedMotion
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.keepwell.core.DayPhase
import java.time.ZoneId
import java.time.LocalDateTime
import app.keepwell.core.Sun
import app.keepwell.core.Weather
import app.keepwell.core.Actions
import app.keepwell.core.Building
import app.keepwell.core.Construction
import app.keepwell.core.Defence
import app.keepwell.core.Showcase
import app.keepwell.core.GameState
import app.keepwell.core.Goal
import app.keepwell.core.Goals
import app.keepwell.core.Ground
import app.keepwell.core.Growth
import app.keepwell.core.Feast
import app.keepwell.core.Festivals
import app.keepwell.core.Incursions
import app.keepwell.core.Traps
import app.keepwell.core.Keepsakes
import app.keepwell.core.Piles
import app.keepwell.core.Kind
import app.keepwell.core.Offer
import app.keepwell.core.Res
import app.keepwell.core.Rules
import app.keepwell.core.Trader
import app.keepwell.core.Storage
import app.keepwell.core.Training
import app.keepwell.core.Troop
import app.keepwell.core.Spells
import app.keepwell.core.Village
import app.keepwell.core.Walls
import app.keepwell.core.describe
import app.keepwell.ui.kit.coachTarget
import app.keepwell.ui.kit.coachExtent
import app.keepwell.ui.kit.KwMotion
import app.keepwell.ui.kit.Amount
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.NavTile
import app.keepwell.core.Habit
import app.keepwell.core.Homes
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.FramedPanel
import app.keepwell.ui.kit.GhostButton
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.ReasonFits
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.EventTray
import app.keepwell.ui.kit.KwFill
import app.keepwell.ui.kit.MarkState
import app.keepwell.ui.kit.KeptMark
import app.keepwell.ui.kit.rowCard
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.LabeledProgressBar
import app.keepwell.ui.kit.LevelCoin
import app.keepwell.ui.kit.ProfileBadge
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.SheetFoot
import app.keepwell.ui.kit.kwFrame
import app.keepwell.ui.kit.rememberKwHaptics
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.floor

/** Which sheet is open over the village. The sheets are drawn at the app's top level. */
class Overlays {
    var editing by mutableStateOf<Draft?>(null)
    var building by mutableStateOf(false)
    var buildTab by mutableIntStateOf(0)
    var today by mutableStateOf(false)
    var todayTab by mutableIntStateOf(0)
    var trading by mutableStateOf(false)
    var growth by mutableStateOf(false)
    var sound by mutableStateOf(false)
    var screen by mutableStateOf(false)
    var apps by mutableStateOf(false)
    var evening by mutableStateOf(false)
    /** The gift is on screen, closed or just opened ([GiftLayer]). */
    var gift by mutableStateOf(false)
    var friends by mutableStateOf(false)
    /** The quit habit whose urge timer shows, by id, or null. */
    var urge by mutableStateOf<String?>(null)
}

@Composable
fun VillageScreen(vm: GameUi, overlays: Overlays, onArmy: () -> Unit, onFocus: () -> Unit, onBattle: () -> Unit = {}) {
    val s = vm.state
    // The village sits in the open band between the header and the bottom row, so the camera looks
    // a little past the middle of the plot, towards the near corner. It pans as far as the fog.
    val haptics = LocalHapticFeedback.current
    val kw = rememberKwHaptics()
    // A new Hearth level is felt as well as heard.
    val hearth = Village.hearth(s)
    var shownHearth by remember { mutableIntStateOf(hearth) }
    LaunchedEffect(hearth) {
        if (hearth > shownHearth) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            kotlinx.coroutines.delay(180)
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        }
        shownHearth = hearth
    }
    NightStatusIcons(vm, overlays)
    // A young village is small, so the camera starts closer to it.
    val cam = rememberIsoCam(centre = Village.SIZE / 2f + LOOK_AHEAD, half = START_HALF.getOrElse(Village.hearth(s) - 1) { 12f }, reach = Village.open(Village.hearth(s)) / 2f + 2f)
    val held = remember { HeldFinger() }
    // The tour turns to the first habit's home as it is kept and again at its farewell.
    val home = tourHome(vm, overlays.today)
    val reduced = kwReducedMotion()
    val scope = rememberCoroutineScope()
    LaunchedEffect(home?.id, s.tour) { home?.let { glide(cam, it, reduced) } }
    // A habit kept on the home board turns the camera to its home, where its villager goes to work.
    val kept = vm.keptNow
    LaunchedEffect(kept) {
        if (kept == null || overlays.today) return@LaunchedEffect
        val b = Homes.of(vm.state)[kept.habit]?.let { id -> vm.state.buildings.firstOrNull { it.id == id } } ?: return@LaunchedEffect
        glide(cam, b, reduced)
    }
    Box(Modifier.fillMaxSize()) {
        World(see = true) {
            VillageScene(
                s, Modifier.fillMaxSize(), cam,
                placing = vm.placing, placeFits = vm.placeFits, selected = vm.selected,
                wallDraft = vm.wallDraft?.tiles.orEmpty(),
                walling = vm.wallDraft != null,
                trapping = vm.trapping != null,
                wallFits = vm.wallDraft?.tiles?.let { Walls.blockedLine(s, it) == null } ?: true,
                selectedWall = vm.selectedWall,
                props = vm.props,
                selectedTrap = vm.selectedTrap,
                selectedKeepsake = vm.selectedKeepsake,
                selectedCairn = vm.selectedCairn,
                covered = overlays.today || overlays.evening || overlays.urge != null || overlays.editing != null || vm.selectedCairn != null,
                onCairnMark = { c -> scope.launch { glide(cam, Cairns.standIn(c), reduced) } },
                keepsaking = vm.placingKeepsake != null,
                forced = vm.debugSky,
                sky = vm.sky?.sky,
                onTap = { x, z, g ->
                    when {
                        vm.wallDraft != null -> { kw.light(); vm.aimWall(x, z) }
                        vm.placing != null -> vm.aim(x, z)
                        vm.trapping != null -> { kw.light(); vm.placeTrap(x, z) }
                        vm.placingKeepsake != null -> { kw.light(); vm.placeKeepsake(x, z) }
                        else -> {
                            val hit = pickAt(s, g)?.let { id -> s.buildings.firstOrNull { it.id == id } }
                            // A farm or a lumber camp with a pile collects on the first tap and opens its card on the next.
                            if (hit != null && Piles.ready(s, hit.kind) && vm.selected != hit.id) {
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                vm.collect()
                            }
                            else if (hit == null && pickFind(s, g) != null) {
                                // A find clears on the first tap: the tap is the collect.
                                val f = pickFind(s, g)!!
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                vm.selected = null; vm.selectedWall = null; vm.selectedTrap = null; vm.selectedKeepsake = null; vm.selectedCairn = null
                                vm.clearFind(f.x, f.z)
                            }
                            else {
                                vm.selected = pickAt(s, g)
                                vm.selectedWall = if (vm.selected == null) pickWall(s, g) else null
                                vm.selectedTrap = if (vm.selected == null && vm.selectedWall == null) Traps.at(s, x, z)?.let { it.x to it.z } else null
                                vm.selectedKeepsake = if (vm.selected == null && vm.selectedWall == null && vm.selectedTrap == null) {
                                    pickKeepsake(s, g)
                                } else null
                                vm.selectedCairn = if (vm.selected == null && vm.selectedWall == null && vm.selectedTrap == null && vm.selectedKeepsake == null) {
                                    pickCairn(s, g)
                                } else null
                            }
                        }
                    }
                },
                onGrab = { g, long -> grab(vm, held, g, long).also { if (it && long) haptics.performHapticFeedback(HapticFeedbackType.LongPress) } },
                onHold = { g ->
                    if (g == null) {
                        // A building lifted by a long press is set down where it fits; a ghost from the
                        // build sheet only moves, since building it spends resources.
                        when (held.what) {
                            Held.Building -> if (vm.placeFits) { kw.firm(); vm.confirmPlace() }
                            Held.Carry -> { if (vm.carryFits) kw.firm(); vm.dropCarried() }
                            else -> {}
                        }
                        held.what = Held.None
                    } else drag(vm, held, g)
                },
                carried = vm.carried,
                carryFits = vm.carryFits,
                collected = vm.collected,
                cleared = vm.cleared,
                onFright = { kw.light() },
                onCollect = vm::collect,
                // A kept habit's villager waits at its door while the camera turns to it.
                walkLead = WALK_LEAD,
                overlay = { size -> home?.let { HomeMark(cam, size, it) } },
            )
        }
        Mist()
        VillageHud(vm, overlays, onArmy, onFocus, onBattle)
    }
}

/**
 * How far past a building, on both axes, the camera looks to show it: the village sits in the open
 * band between the header and the bottom row, so the camera aims a little towards the near corner.
 */
private const val LOOK_AHEAD = 2.5f

/** Seconds a kept habit's villager waits at its door while the camera turns to it. */
private const val WALK_LEAD = 0.7f

/** The camera's half height as the app opens, by the Hearth's level. */
private val START_HALF = listOf(9f, 10f, 11f)

/** Turns the status bar icons light while the village behind them is dark and nothing pale covers it. */
@Composable
private fun NightStatusIcons(vm: GameUi, o: Overlays) {
    val now by produceState(LocalDateTime.now()) {
        while (true) { kotlinx.coroutines.delay(60_000L); value = LocalDateTime.now() }
    }
    val forced = vm.debugSky.phase
    val sun = (if (forced != null) Sun.light(Sun.middle(forced), Sun.FIXED) else Sun.light(now, ZoneId.systemDefault(), vm.sky?.sky)).sun
    if (sun < 0.6f && !o.gift && vm.present == null && vm.state.tour != Tour.Welcome) LightStatusIcons()
}

/** Moves the camera so [b] sits where the Hearth sits on a fresh village. */
private suspend fun glide(cam: IsoCam, b: Building, reduced: Boolean) {
    val tx = (b.cx + LOOK_AHEAD).coerceIn(cam.bounds)
    val tz = (b.cz + LOOK_AHEAD).coerceIn(cam.bounds)
    cam.drive {
        val from = cam.view
        // A pinch stretched past its end finishes its way back here, since the glide takes over from its spring.
        val half = from.halfHeight.coerceIn(cam.minHalf, cam.maxHalf)
        if (reduced) cam.view = from.copy(targetX = tx, targetZ = tz, halfHeight = half)
        else animate(0f, 1f, animationSpec = KwMotion.move(KwMotion.Travel + KwMotion.Base)) { f, _ ->
            cam.view = cam.view.copy(
                targetX = from.targetX + (tx - from.targetX) * f, targetZ = from.targetZ + (tz - from.targetZ) * f,
                halfHeight = from.halfHeight + (half - from.halfHeight) * f,
            )
        }
    }
}

/** An empty box over building [b] on screen, which the tour's coach mark rings ([TOUR_HOME]). */
@Composable
private fun HomeMark(cam: IsoCam, size: IntSize, b: Building) {
    if (size.width == 0) return
    val top = minOf(heightOf(b.kind, b.level), 2.6f)
    val n = b.kind.size.toFloat()
    val corners = listOf(0f, top).flatMap { y -> listOf(0f to 0f, n to 0f, 0f to n, n to n).map { (dx, dz) -> cam.screen(b.x + dx, y, b.z + dz, size) } }
    val left = corners.minOf { it.x }
    val topY = corners.minOf { it.y }
    val w = corners.maxOf { it.x } - left
    val h = corners.maxOf { it.y } - topY
    val d = LocalDensity.current
    Box(
        Modifier.offset { IntOffset(left.roundToInt(), topY.roundToInt()) }
            .size(with(d) { w.toDp() }, with(d) { h.toDp() })
            .coachTarget(TOUR_HOME),
    )
}

/** What a held finger moves in the village. */
private enum class Held { None, Building, Ghost, Wall, Carry }

/**
 * The finger held on the village: what it moves, the tile it was last over, and the tiles from the
 * finger to the thing's own anchor, so a building lifted by its roof does not jump to the finger.
 */
private class HeldFinger {
    var what = Held.None
    var dx = 0
    var dz = 0
    var tile: Pair<Int, Int>? = null
}

/**
 * Decides what a finger on the village takes. As it goes down ([long] false) it takes only the ghost
 * of a building being placed; at a long press it lifts a building, site, trap or keepsake, or starts
 * a wall line. Every grab starts afresh, since a finger the system cancels never reports its lift.
 */
private fun grab(vm: GameUi, h: HeldFinger, g: Ground, long: Boolean): Boolean {
    h.what = Held.None
    val tx = floor(g.x).toInt()
    val tz = floor(g.z).toInt()
    h.tile = tx to tz
    val s = vm.state
    val p = vm.placing
    fun anchor(what: Held, x: Int, z: Int): Boolean {
        h.what = what
        h.dx = x - tx
        h.dz = z - tz
        return true
    }
    // aim() centres a footprint on the tile it gets, so the anchor of a building is its middle tile.
    fun middle(p: Placement) = (p.kind.size - 1) / 2
    if (!long) return p != null && onGhost(p, g) && anchor(Held.Ghost, p.x + middle(p), p.z + middle(p))
    when {
        vm.wallDraft != null -> { vm.startWall(tx, tz); h.what = Held.Wall; return true }
        p != null || vm.trapping != null -> return false
        vm.placingKeepsake != null -> {
            vm.liftKeepsake(tx, tz)
            val c = vm.carried ?: return false
            return anchor(Held.Carry, c.x, c.z)
        }
    }
    pickAt(s, g)?.let { id ->
        vm.beginMove(id)
        val q = vm.placing ?: return false
        return anchor(Held.Building, q.x + middle(q), q.z + middle(q))
    }
    // Walls are laid in lines and stay put; a long press on one does nothing.
    if (pickWall(s, g) != null) return false
    Traps.at(s, tx, tz)?.let { t ->
        vm.liftTrap(t.x, t.z)
        return anchor(Held.Carry, t.x, t.z)
    }
    pickKeepsake(s, g)?.let { (x, z) ->
        vm.liftKeepsake(x, z)
        return anchor(Held.Carry, x, z)
    }
    pickCairn(s, g)?.let { id ->
        vm.liftCairn(id)
        val c = vm.carried ?: return false
        return anchor(Held.Carry, c.x, c.z)
    }
    return false
}

/** Moves what the finger holds to the tile under it, once per tile. */
private fun drag(vm: GameUi, h: HeldFinger, g: Ground) {
    val t = floor(g.x).toInt() to floor(g.z).toInt()
    if (h.what == Held.None || t == h.tile) return
    h.tile = t
    val (x, z) = t
    when (h.what) {
        Held.Building, Held.Ghost -> vm.aim(x + h.dx, z + h.dz)
        Held.Wall -> vm.aimWall(x, z)
        Held.Carry -> vm.carryTo(x + h.dx, z + h.dz)
        Held.None -> {}
    }
}

/** True when [g], walked back along the view ray as [pickAt] does, lands on the ghost of [p]. */
private fun onGhost(p: Placement, g: Ground): Boolean {
    val tall = heightOf(p.kind, 1)
    var t = 1.9f
    while (t >= 0f) {
        val x = floor(g.x + t).toInt()
        val z = floor(g.z + t).toInt()
        if (tall >= t && x in p.x until p.x + p.kind.size && z in p.z until p.z + p.kind.size) return true
        t -= 0.25f
    }
    return false
}

/** The storage bars over the village: those of the sheet on top, or of the village itself ([BarsOn]). */
private fun hudKeys(vm: GameUi, o: Overlays): List<Res> {
    val s = vm.state
    val b = s.buildings.firstOrNull { it.id == vm.selected }
    val site = s.sites.firstOrNull { it.id == vm.selected }
    // The sheets are listed from the one drawn on top down.
    return when {
        vm.chronicle != null -> BarsOn.Chronicle.bars(s)
        o.evening -> BarsOn.Evening.bars(s)
        o.editing != null -> BarsOn.Editor.bars(s)
        o.growth -> BarsOn.Growth.bars(s)
        o.sound -> BarsOn.Sound.bars(s)
        o.trading -> BarsOn.Trader.bars(s)
        o.today -> BarsOn.Today.bars(s)
        vm.selectedWall != null -> BarsOn.Wall.bars(s)
        b != null && Goals.goalOf(b.kind) != null -> BarsOn.Goal.bars(s)
        b != null -> BarsOn.Building.bars(s, if (b.level < b.kind.levels.size && s.sites.none { it.upgrade && it.id == b.id }) b.kind.levels[b.level].cost else app.keepwell.core.Stock())
        site != null -> BarsOn.Site.bars(s)
        o.building -> (if (o.buildTab == 1) BarsOn.Walls else BarsOn.Build).bars(s)
        vm.wallDraft != null -> BarsOn.Walls.bars(s)
        vm.placing?.moving == null && vm.placing != null -> BarsOn.Placing.bars(s, vm.placing!!.kind.levels[0].cost)
        else -> BarsOn.Village.bars(s)
    }
}

/** When the trader's cart leaves, or null when it is not here: a while after the last open window closes. */
fun traderUntil(s: GameState, at: LocalTime): LocalTime? {
    if (!Trader.here(s, at)) return null
    val minute = at.hour * 60 + at.minute
    return s.habits.mapNotNull { it.window }
        .filter { minute in it.opens.hour * 60 + it.opens.minute..it.closes.hour * 60 + it.closes.minute + Trader.STAYS }
        .maxOfOrNull { it.closes }?.plusMinutes(Trader.STAYS.toLong())
}

/**
 * Everything drawn over the village: the profile and storage bars at the top; at the bottom the
 * Battle and Build tiles with the start banner between them, or the placement bar while placing.
 */
@Composable
fun VillageHud(vm: GameUi, overlays: Overlays, onArmy: () -> Unit, onFocus: () -> Unit, onBattle: () -> Unit = {}) {
    val s = vm.state
    Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 12.dp)) {
            Profile(vm, Modifier, onSound = { overlays.sound = true })
            // Events stack under the profile as trays, each a tap away from what it offers. The
            // storage bars sit beside them, so the copy stays short.
            vm.outpostRaid?.let { t ->
                Spacer(Modifier.height(10.dp))
                EventTray(
                    KwIcon.Battle, "Outpost", t.name.let { if (it.length > 18) it.take(17).trimEnd() + "…" else it },
                    expanded = true, onToggle = vm::defendOutpost,
                    modifier = Modifier.semantics { role = Role.Button; contentDescription = "Defend the outpost at ${t.name}" },
                )
            }
            vm.suggestion?.let { g ->
                val h = s.habits.firstOrNull { it.id == g.habitId } ?: return@let
                Spacer(Modifier.height(10.dp))
                EventTray(
                    KwIcon.Reward, "Ready for more", h.name.let { if (it.length > 18) it.take(17).trimEnd() + "…" else it },
                    expanded = true, onToggle = { overlays.growth = true },
                    modifier = Modifier.semantics { role = Role.Button; contentDescription = "Open the harder version of ${h.name}" },
                )
            }
            Festivals.today(s, vm.today)?.let { f ->
                Spacer(Modifier.height(10.dp))
                var open by remember(f) { mutableStateOf(true) }
                val icon = when (f) {
                    Feast.Bell -> KwIcon.Belltower
                    Feast.Market -> KwIcon.Trader
                    Feast.Fire -> KwIcon.Flame
                }
                EventTray(
                    icon, f.label,
                    when (f) {
                        Feast.Bell -> "Builders work faster"
                        Feast.Market -> "Dew and gold in the piles"
                        Feast.Fire -> "A rally horn for battle"
                    },
                    expanded = open, onToggle = { open = !open },
                    modifier = Modifier.semantics { contentDescription = "${f.label}: ${f.blurb}" },
                )
            }
            Traps.sprung(s).takeIf { it.isNotEmpty() }?.let { sprung ->
                Spacer(Modifier.height(10.dp))
                EventTray(
                    KwIcon.Spikepit, "Traps sprung", "Set ${sprung.size} again for ${Traps.rearmCost(s).describe()}",
                    expanded = true, onToggle = vm::rearmTraps,
                    modifier = Modifier.semantics { role = Role.Button; contentDescription = "Set ${sprung.size} sprung traps again" },
                )
            }
            vm.evening?.let { e ->
                Spacer(Modifier.height(10.dp))
                EveningTray(e, onOpen = { overlays.evening = true })
            }
            traderUntil(s, vm.timeOfDay)?.let { until ->
                Spacer(Modifier.height(10.dp))
                // Always open: a tap goes to the trader, so the tray never hides what it says.
                EventTray(
                    KwIcon.Trader, "Trader",
                    if (!Trader.sold(s, vm.today).offer) Trader.offer(vm.today).label else "Until ${clockText(until)}",
                    expanded = true, onToggle = { overlays.trading = true },
                    modifier = Modifier.semantics { role = Role.Button; contentDescription = "Open the trader" },
                )
            }
        }
        // The foot swaps between the tiles and the bar for placing a building or laying a wall.
        val foot = when {
            vm.wallDraft != null -> Foot.Wall
            vm.placing != null -> Foot.Place
            vm.trapping != null -> Foot.Trap
            vm.placingKeepsake != null -> Foot.Keepsake
            else -> Foot.Tiles
        }
        AnimatedContent(
            foot, Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            transitionSpec = {
                (fadeIn(KwMotion.enter()) + slideInVertically(KwMotion.enter()) { it / 3 }) togetherWith
                    (fadeOut(KwMotion.exit()) + slideOutVertically(KwMotion.exit()) { it / 3 })
            },
            contentAlignment = Alignment.BottomCenter,
            label = "foot",
        ) { shown -> Column(Modifier.fillMaxWidth()) {
            when (shown) {
                Foot.Wall -> WallBar(vm)
                Foot.Trap -> TrapBar(vm)
                Foot.Keepsake -> KeepsakeBar(vm)
                Foot.Place -> PlacementBar(vm)
                Foot.Tiles -> {
                    HomeBoard(
                        vm, Modifier.padding(horizontal = 12.dp),
                        onOpen = { overlays.todayTab = 0; overlays.today = true },
                        onAdd = { overlays.editing = Draft.HabitDraft(Habit(vm.newId(), ""), isNew = true) },
                        onGift = { if (s.gifts.waiting > 0) overlays.gift = true else overlays.friends = true },
                    )
                    Spacer(Modifier.height(14.dp))
                    NavRow(vm, onArmy = onArmy, onFocus = {
                        // A running session opens its own screen; otherwise the picker, where its length is set.
                        if (vm.focusSecondsLeft != null) onFocus() else { overlays.todayTab = 1; overlays.today = true }
                    }, onBattle = onBattle, onBuild = { overlays.building = true })
                }
            }
        } }
        // Last, so a store's popover and the layer that closes it lie over the foot as well.
        StoreBars(s, hudKeys(vm, overlays), Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 12.dp), onSeen = vm::seeResource)
    }
}

private enum class Foot { Tiles, Place, Wall, Trap, Keepsake }

/**
 * The row under the home board: the map, the army, a focus session and building. A new village has
 * only the last two. The map comes with the first tower or troop, and the army with the first camp,
 * so the first days are about the habits and the village.
 */
@Composable
private fun NavRow(vm: GameUi, onArmy: () -> Unit, onFocus: () -> Unit, onBattle: () -> Unit, onBuild: () -> Unit) {
    val s = vm.state
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
            .kwFrame(Corners(KwRadius.Card), KwBrush.Glass, shadows = KwShadow.Float).padding(horizontal = 6.dp),
    ) {
        // The tag says today's defence still pays, in the word the map's Defend button uses.
        // No tag while the defence waits for a tower, since the map would only refuse it.
        // When today's defence is done, it says a weekly blight camp waits.
        val defend = Defence.waits(s, vm.today)
        val blight = !defend && Incursions.of(s, vm.today).any { !Incursions.cleared(s, it) }
        if (Village.meetsRaiders(s)) NavTile(
            "Battle", if (s.taken.isEmpty()) "Map" else "${s.taken.size} taken", KwIcon.Battle, onBattle,
            Modifier.weight(1f).coachTarget("battle").semantics {
                role = Role.Button
                when {
                    defend -> stateDescription = "Today's defence still pays"
                    blight -> stateDescription = "Blight camps on the map"
                }
            },
            pip = when {
                defend -> "Defend"
                blight -> "Blight"
                else -> null
            },
            pipModifier = Modifier.coachExtent("battle"),
        )
        // Counted in camp places, as the army sheet counts them, so a shield counts twice.
        val ready = Troop.entries.sumOf { Village.ready(s, it) * it.space }
        val queued = Training.queuedSpace(s)
        if (Village.meetsArmy(s)) NavTile(
            "Army",
            when {
                Training.armyReady(s) -> "$ready ready"
                queued > 0 -> "$ready +$queued"
                Training.busy(s) -> "$ready, brewing"
                else -> "$ready"
            },
            KwIcon.Army, onArmy, Modifier.weight(1f).coachTarget("army").semantics { role = Role.Button },
        )
        val left = vm.focusSecondsLeft
        NavTile(
            "Focus", if (left != null) "%d:%02d".format(left / 60, left % 60) else "${vm.focusPlanned} min",
            KwIcon.Focus, onFocus, Modifier.weight(1f).coachTarget("focus").semantics { role = Role.Button },
        )
        val free = Village.buildersFree(s)
        NavTile(
            "Build", if (free > 0) "$free free" else "All busy", KwIcon.Build, onBuild,
            Modifier.weight(1f).coachTarget("build").semantics {
                role = Role.Button
                stateDescription = "$free of ${Village.builders(s)} builders free"
            },
        )
    }
}

/** The Hearth's medallion and name. A tap opens the settings; debug builds hide shortcuts behind a long press. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Profile(vm: GameUi, modifier: Modifier, onSound: () -> Unit) {
    val age = Village.hearth(vm.state)
    var tools by remember { mutableStateOf(false) }
    var bare by remember { mutableStateOf(false) }
    val view = LocalView.current
    Column(modifier) {
        ProfileBadge(
            Village.hearthName(age), "Hearth $age · ${dateLine(vm.today)}", age,
            Modifier.combinedClickable(onClickLabel = "Open the settings", onClick = onSound, onLongClick = { if (vm.debug) tools = !tools }),
            settings = true,
        )
        if (tools) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((label, act) in listOf("+ all" to vm::debugGrant, "+ day" to vm::debugAddDay, "H2" to { vm.debugJump(2) }, "H3" to { vm.debugJump(3) })) {
                    KwButton(label, act, tone = ButtonTone.Sun, size = ButtonSize.Small)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Replay starts a new village at the tour's first step, as a fresh install does.
                KwButton("Replay tour", { tools = false; vm.replayTour() }, tone = ButtonTone.Sun, size = ButtonSize.Small)
                KwButton("Samples", vm::debugSamples, tone = ButtonTone.Sun, size = ButtonSize.Small)
                // Screenshots for the README and the store leave out Android's own bars.
                KwButton(if (bare) "Bars" else "No bars", { bare = !bare; systemBars(view, shown = !bare) }, tone = ButtonTone.Sun, size = ButtonSize.Small)
            }
            Spacer(Modifier.height(8.dp))
            // Each tap moves to the next part of the day or weather, then back to the clock and the sky.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val sky = vm.debugSky
                KwButton("Time: ${sky.phase?.name ?: "Clock"}", { vm.debugSky = sky.copy(phase = next(DayPhase.entries, sky.phase)) }, tone = ButtonTone.Sun, size = ButtonSize.Small)
                KwButton("Weather: ${sky.weather?.name ?: "Sky"}", { vm.debugSky = sky.copy(weather = next(Weather.entries, sky.weather)) }, tone = ButtonTone.Sun, size = ButtonSize.Small)
            }
            Spacer(Modifier.height(8.dp))
            // Hand-laid villages for screenshots; three full labels would not fit on one row.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicText("Showcase:", style = Kw.type.label.copy(color = KwColors.Ink))
                for (stage in Showcase.Stage.entries) {
                    KwButton(stage.label.replaceFirstChar { it.uppercase() }, { tools = false; vm.debugShowcase(stage) }, tone = ButtonTone.Sun, size = ButtonSize.Small)
                }
            }
        }
    }
}

/** The entry after [now] in [all], then null, then the first again. */
private fun <T> next(all: List<T>, now: T?): T? = if (now == null) all.first() else all.getOrNull(all.indexOf(now) + 1)

/** Shows or hides the status and navigation bars. Hidden, a swipe from an edge brings them back for a moment. */
private fun systemBars(view: View, shown: Boolean) {
    var c = view.context
    while (c is ContextWrapper && c !is Activity) c = c.baseContext
    val window = (c as? Activity)?.window ?: return
    WindowCompat.getInsetsController(window, view).run {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (shown) show(WindowInsetsCompat.Type.systemBars()) else hide(WindowInsetsCompat.Type.systemBars())
    }
}

fun dateLine(d: LocalDate) =
    "${d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())}"

@Composable
private fun PlacementBar(vm: GameUi) {
    val p = vm.placing ?: return
    val kw = rememberKwHaptics()
    FramedPanel(Modifier.padding(horizontal = 16.dp, vertical = 16.dp).fillMaxWidth()) {
        RowText(if (p.moving != null) "Move the ${p.kind.label.lowercase()}" else "Place the ${p.kind.label.lowercase()}", null)
        Note(
            if (vm.placeFits) "Drag it or tap the ground to move it." else "Something is in the way. Drag it or tap a free spot.",
            color = if (vm.placeFits) KwColors.InkMuted else KwColors.Bad,
        )
        if (p.moving == null) CostRow(p.kind.levels[0].cost, vm.state.store, Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(12.dp))
        // Cancel is a quiet word, so the one filled button is the build.
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            GhostButton("Cancel", { vm.placing = null }, color = KwColors.InkMuted)
            KwButton(if (p.moving != null) "Move here" else "Build here", { kw.firm(); vm.confirmPlace() }, Modifier.weight(1f).coachTarget("place"), enabled = vm.placeFits, reason = "Something is in the way")
        }
    }
}

@Composable
private fun WallBar(vm: GameUi) {
    val d = vm.wallDraft ?: return
    val kw = rememberKwHaptics()
    val s = vm.state
    val tiles = d.tiles
    val blocked = if (tiles.isEmpty()) null else Walls.blockedLine(s, tiles)
    val new = tiles.count { (x, z) -> Walls.at(s, x, z) == null }
    FramedPanel(Modifier.padding(horizontal = 16.dp, vertical = 16.dp).fillMaxWidth()) {
        RowText("Lay a wall", null)
        Note(
            when {
                d.start == null -> "Tap where the wall starts, or hold and drag to draw it."
                blocked != null -> blocked
                else -> "Tap where it ends. $new tiles, ${s.walls.size + new} of ${Walls.max(s)} allowed."
            },
            color = if (blocked != null) KwColors.Bad else KwColors.InkMuted,
        )
        if (new > 0) CostRow(Walls.cost(s, tiles), s.store, Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KwButton("Done", { vm.wallDraft = null }, Modifier.weight(1f), tone = ButtonTone.Sun)
            KwButton("Build wall", { kw.firm(); vm.confirmWalls() }, Modifier.weight(1.3f), enabled = new > 0 && blocked == null, reason = blocked ?: "Tap the ground first")
        }
    }
}

/** The bar while traps are being set: one tap on a free tile sets one. */
@Composable
private fun TrapBar(vm: GameUi) {
    val k = vm.trapping ?: return
    val s = vm.state
    val h = Village.hearth(s)
    FramedPanel(Modifier.padding(horizontal = 16.dp, vertical = 16.dp).fillMaxWidth()) {
        RowText("Set a ${k.label.lowercase()}", null)
        Note(
            "Tap a free tile where raiders walk. ${Traps.count(s, k)} of ${Traps.limit(k, h)} set. Raiders never see them.",
            color = KwColors.InkMuted,
        )
        CostRow(k.cost, s.store, Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(12.dp))
        KwButton("Done", { vm.trapping = null }, Modifier.fillMaxWidth(), tone = ButtonTone.Sun)
    }
}

/** The bar while a keepsake is being placed: one tap on a free tile sets it down. */
@Composable
private fun KeepsakeBar(vm: GameUi) {
    val k = vm.placingKeepsake ?: return
    FramedPanel(Modifier.padding(horizontal = 16.dp, vertical = 16.dp).fillMaxWidth()) {
        RowText("Place the ${keepsakePlaceName(k.kind, k.name)}", null)
        Note(
            if (k.kind.size > 1) "Tap a free tile for its corner. It takes ${k.kind.size} by ${k.kind.size} tiles." else "Tap a free tile to set it down.",
            color = KwColors.InkMuted,
        )
        Spacer(Modifier.height(12.dp))
        KwButton("Later", { vm.placingKeepsake = null }, Modifier.fillMaxWidth(), tone = ButtonTone.Sun)
    }
}

/** The sheet for a keepsake tapped in the village: what it marks, and putting it away to place it elsewhere. */
@Composable
fun KeepsakeSheet(vm: GameUi, at: Pair<Int, Int>?, visible: Boolean, onClose: () -> Unit) {
    val s = vm.state
    val k = at?.let { (x, z) -> Keepsakes.at(s, x, z) }
    if (k == null) { Sheet(visible, onClose, "") {}; return }
    Sheet(
        visible, onClose, keepsakeName(k.kind, k.name),
        bottomBar = {
            SheetFoot {
                KwButton("Move", { vm.moveKeepsake(k.x!!, k.z!!); onClose() }, Modifier.weight(1f), tone = ButtonTone.Sun)
                GhostButton("Put away", { vm.putAwayKeepsake(k.x!!, k.z!!); onClose() }, Modifier.semantics { role = Role.Button })
            }
        },
    ) {
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Medal(k.kind.icon, 56.dp)
            RowText("Keepsake", k.kind.blurb, Modifier.weight(1f))
        }
        Note("It is yours for good. Put away, it waits under Build, Keepsakes.", Modifier.padding(top = 10.dp, start = 4.dp), small = true)
    }
}

/** The sheet for a trap tapped in the village: whether it is set, re-arming every sprung one, taking it up. */
@Composable
fun TrapSheet(vm: GameUi, at: Pair<Int, Int>?, visible: Boolean, onClose: () -> Unit) {
    val s = vm.state
    val t = at?.let { (x, z) -> Traps.at(s, x, z) }
    if (t == null) { Sheet(visible, onClose, "") {}; return }
    val sprung = Traps.sprung(s)
    val cost = Traps.rearmCost(s)
    Sheet(
        visible, onClose, t.kind.label,
        bottomBar = {
            SheetFoot {
                GhostButton("Take up", { vm.removeTrap(t.x, t.z); onClose() }, Modifier.semantics { role = Role.Button })
                if (sprung.isNotEmpty()) KwButton(
                    if (sprung.size == 1) "Set again" else "Set all ${sprung.size} again", { vm.rearmTraps(); onClose() }, Modifier.weight(1f),
                    enabled = s.store.covers(cost), reason = shortfall(s.store, cost),
                )
            }
        },
    ) {
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Medal(t.kind.icon, 56.dp)
            RowText(
                if (t.armed) "Set · ${t.kind.damage} damage" else "Sprung",
                if (t.armed) t.kind.blurb else "A raider set it off. It does nothing until it is set again.",
                Modifier.weight(1f),
            )
        }
        if (sprung.isNotEmpty()) TapRow(null, Modifier.padding(top = 10.dp)) {
            RowText("Set ${sprung.size} again", "One tap sets every sprung trap again", Modifier.weight(1f))
            CostRow(cost, s.store)
        }
        Note("Taking a trap up pays nothing back.", Modifier.padding(top = 10.dp, start = 4.dp), small = true)
    }
}

// The building, site and wall sheets.

/** The sheet for whatever is selected in the village: a building or a site still going up. */
@Composable
fun SelectionSheet(vm: GameUi, id: Int?, visible: Boolean, onClose: () -> Unit, onFocus: () -> Unit, onTrader: () -> Unit = {}) {
    val b = vm.state.buildings.firstOrNull { it.id == id }
    val c = vm.state.sites.firstOrNull { it.id == id && !it.upgrade }
    val goal = b?.let { Goals.goalOf(it.kind) }
    when {
        b != null && goal != null -> GoalSheet(vm, b, goal, visible, onClose, onTrader)
        b != null -> BuildingSheet(vm, b, visible, onClose)
        c != null -> SiteSheet(vm, c, visible, onClose, onFocus)
        else -> Sheet(visible, onClose, "") {}
    }
}

/** One building: what it does now, what the next level costs, and moving it. */
@Composable
private fun BuildingSheet(vm: GameUi, b: Building, visible: Boolean, onClose: () -> Unit) {
    val s = vm.state
    val site = s.sites.firstOrNull { it.upgrade && it.id == b.id }
    val blocked = Village.blockedUpgrade(s, b)
    val canRise = b.level < b.kind.levels.size && site == null
    Sheet(
        visible, onClose, b.kind.label,
        bottomBar = {
            SheetFoot {
                KwButton("Move", { vm.beginMove(b.id) }, Modifier.weight(1f), tone = ButtonTone.Sun)
                if (canRise) {
                    val why = blocked ?: shortfall(s.store, b.kind.levels[b.level].cost)
                    KwButton("Upgrade", { vm.upgrade(b.id); onClose() }, Modifier.weight(1.3f), enabled = why == null, reason = why)
                }
            }
        },
    ) {
        Hero(b.kind, b.level, if (b.kind == Kind.Hall) "Level ${b.level} · ${Village.hearthName(b.level)}" else "Level ${b.level}", b.kind.blurb)
        effect(s, b)?.let { Note(it, Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp), color = KwColors.InkSoft) }
        if (site != null) {
            SectionLabel(if (b.kind == Kind.Hall) "Building level ${site.level} · ${Village.hearthName(site.level)}" else "Building level ${site.level}")
            Progress(vm, site)
        } else if (b.level < b.kind.levels.size) {
            val next = b.kind.levels[b.level]
            SectionLabel(if (b.kind == Kind.Hall) "Level ${b.level + 1} · ${Village.hearthName(b.level + 1)}" else "Level ${b.level + 1}")
            TapRow(null) {
                RowText(nextEffect(b) ?: "A stronger ${b.kind.label.lowercase()}", buildTime(next.minutes), Modifier.weight(1f))
                CostRow(next.cost, s.store)
            }
            // The Upgrade button says why it is blocked; a reason too long for its second line also shows here.
            if (blocked != null && blocked.length > ReasonFits) Needs(blocked, Modifier.padding(top = 6.dp, start = 4.dp))
        } else {
            SectionLabel("Top level")
            Note(
                if (b.kind == Kind.Hall) "${Village.hearthName(b.level)} is as far as the Hearth goes for now. Later versions of Keepwell add more levels."
                else "The ${b.kind.label.lowercase()} goes no higher for now.",
                Modifier.padding(horizontal = 4.dp), small = true,
            )
        }
    }
}

/** A building that is not finished yet. */
@Composable
private fun SiteSheet(vm: GameUi, c: Construction, visible: Boolean, onClose: () -> Unit, onFocus: () -> Unit) {
    Sheet(
        visible, onClose, c.kind.label,
        bottomBar = {
            SheetFoot {
                KwButton("Move", { vm.beginMove(c.id) }, Modifier.weight(1f), tone = ButtonTone.Sun)
                if (vm.state.focus == null) KwButton("Focus", onFocus, Modifier.weight(1.3f), tone = ButtonTone.Coral, icon = KwIcon.Focus)
            }
        },
    ) {
        Hero(c.kind, null, "Being built", c.kind.blurb)
        SectionLabel("At work")
        Progress(vm, c)
    }
}

/** The big icon in its medal, the level coin, a title and a line, at the top of a sheet. */
@Composable
private fun Hero(kind: Kind, level: Int?, title: String, detail: String) {
    Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(76.dp)) {
            Box(
                Modifier.size(72.dp).kwFrame(Corners.Circle, KwBrush.solid(KwColors.SunTint)),
                contentAlignment = Alignment.Center,
            ) { KwIconImage(kind.icon, 50.dp) }
            if (level != null) LevelCoin(level, Modifier.align(Alignment.BottomEnd), size = 28.dp)
        }
        Column(Modifier.weight(1f)) {
            BasicText(title, style = Kw.type.titleLarge.copy(color = KwColors.Ink))
            Note(detail, Modifier.padding(top = 4.dp), color = KwColors.InkMuted)
        }
    }
}

/** A wide bar with the time left, now and if the owner focuses. */
@Composable
private fun Progress(vm: GameUi, c: Construction) {
    val focusing = vm.state.focus != null
    LabeledProgressBar(c.progress, "${shortTime(Actions.timeLeft(vm.state, c, false))} left", fill = KwFill.Work)
    Note(
        if (focusing) "${shortTime(Actions.timeLeft(vm.state, c, true))} left while your session runs."
        else "${shortTime(Actions.timeLeft(vm.state, c, false))} left, or ${shortTime(Actions.timeLeft(vm.state, c, true))} if you focus the whole time. Builders work ${Village.FOCUS_BUILD_SPEED} times faster during a focus session.",
        Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp), small = true,
    )
}

/** The sheet for a tile of wall: its level, upgrading it or its whole row, and taking it down. */
@Composable
fun WallSheet(vm: GameUi, at: Pair<Int, Int>?, visible: Boolean, onClose: () -> Unit) {
    val s = vm.state
    val (x, z) = at ?: (0 to 0)
    val w = if (at == null) null else Walls.at(s, x, z)
    if (w == null) { Sheet(visible, onClose, "") {}; return }
    val spec = Walls.LEVELS[w.level - 1]
    val row = Walls.row(s, x, z)
    val next = Walls.LEVELS.getOrNull(w.level)
    val ok = next != null && Walls.blockedUpgrade(s, listOf(w)) == null
    Sheet(
        visible, onClose, spec.label,
        bottomBar = {
            SheetFoot {
                GhostButton("Take down", { vm.removeWall(x, z); onClose() }, Modifier.semantics { role = Role.Button })
                if (next != null) {
                    val why = Walls.blockedUpgrade(s, listOf(w)) ?: shortfall(s.store, next.cost)
                    KwButton("Upgrade", { vm.upgradeWalls(listOf(w)) }, Modifier.weight(1f), enabled = why == null, reason = why)
                }
            }
        },
    ) {
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Medal(wallIcon(w.level), 56.dp)
            RowText("Level ${w.level} · ${spec.hp} health", "Raiders walk round a wall when the way round is short and break through when it is not.", Modifier.weight(1f))
        }
        if (next != null) {
            SectionLabel("Next: ${next.label.lowercase()}")
            TapRow(null) {
                RowText("This tile", "${next.hp} health", Modifier.weight(1f))
                CostRow(next.cost, s.store)
            }
            if (row.size > 1) {
                Spacer(Modifier.height(6.dp))
                TapRow(null) {
                    Column(Modifier.weight(1f)) {
                        RowText("The row of ${row.size}", "${next.hp} health each")
                        CostRow(Walls.upgradeCost(row), s.store, Modifier.padding(top = 4.dp))
                    }
                    val why = Walls.blockedUpgrade(s, row) ?: shortfall(s.store, Walls.upgradeCost(row))
                    KwButton(
                        "Upgrade ${row.size}", { vm.upgradeWalls(row) }, tone = ButtonTone.Sun, size = ButtonSize.Small,
                        enabled = why == null, reason = why,
                    )
                }
            }
            Walls.blockedUpgrade(s, listOf(w))?.takeIf { it.length > ReasonFits }?.let { Needs(it, Modifier.padding(top = 6.dp, start = 4.dp)) }
        }
        Note("Taking a wall down pays nothing back.", Modifier.padding(top = 10.dp, start = 4.dp), small = true)
    }
}

/** "Builds in 45 min". */
internal fun buildTime(minutes: Int) = if (minutes <= 0) "At once" else shortTime(minutes * 60_000L)

private fun effect(s: GameState, b: Building): String? {
    val l = b.spec
    return when {
        !l.yields.isEmpty -> "Adds ${l.yields.describe()} to the day's harvest. Kept habits bring the harvest in."
        b.kind in Storage.KINDS -> "Holds ${l.holds.describe()}. The store holds " + l.holds.parts.joinToString { (r, _) -> "${Storage.cap(s)[r]} ${r.label}" } + " in all."
        l.space > 0 -> "Room for ${l.space} troops. Your army has ${Village.used(s)} of ${Village.space(s)} places filled."
        b.kind == Kind.House -> "Gives one builder. Your ${Village.builders(s)} builders work at ${Village.buildPercent(s)}% speed."
        l.damage > 0 -> "Shoots raiders for ${l.damage} damage."
        l.patrol > 0 -> "A clay brute and a wicker archer walk round it and join every defence at level ${b.level}. They are back after each one."
        b.kind == Kind.Hall -> "Holds ${l.holds.describe()} itself; storage buildings hold the rest. ${s.activeDays.size} kept days so far. ${Kind.entries.count { Village.maxCount(s, it) > 0 }} kinds of building open."
        b.kind == Kind.Forge -> "Troops can reach level ${b.level + 1}."
        b.kind == Kind.Shrine -> "Holds ${Spells.CAPACITY[b.level]} spells. ${Spells.held(s)} brewed. Brew them on the Army sheet."
        b.kind in Training.TROOP_KINDS -> "Trains " + Troop.entries.filter { it.building == b.kind && it.level <= b.level }.joinToString(" and ") { it.plural } + ". Queue them on the Army sheet."
        else -> null
    }
}

private fun nextEffect(b: Building): String? {
    val n = b.kind.levels[b.level]
    return when {
        !n.yields.isEmpty -> "Harvest +${n.yields.describe()}"
        n.space > 0 -> "Room for ${n.space} troops"
        !n.holds.isEmpty && b.kind != Kind.Hall -> "Holds ${n.holds.describe()}"
        b.kind in Training.TROOP_KINDS -> Troop.entries.filter { it.building == b.kind && it.level == b.level + 1 }.takeIf { it.isNotEmpty() }?.let { t -> "Trains " + t.joinToString(" and ") { it.plural } }
        b.kind == Kind.House -> "Builders ${Village.HOUSE_SPEED}% faster"
        n.damage > 0 -> "${n.damage} damage a shot"
        n.patrol > 0 -> "Brute and archer at level ${b.level + 1}"
        b.kind == Kind.Hall -> "Needs ${n.activeDays} kept days"
        else -> null
    }
}

/**
 * A goal building: what it does, the last seven days of its goal, and how it reaches the next level.
 * Without a timed habit it levels by days kept; with one it is raised with embers.
 */
@Composable
private fun GoalSheet(vm: GameUi, b: Building, g: Goal, visible: Boolean, onClose: () -> Unit, onTrader: () -> Unit) {
    val s = vm.state
    val timed = Goals.timed(s, g)
    val top = b.level >= Goals.cap(s, g)
    val next = b.kind.levels.getOrNull(b.level)
    val raise = timed && next != null && !top
    val trader = Trader.here(s, vm.timeOfDay)
    // Three buttons do not fit the foot with a price on one, so Move then goes to the end of the sheet.
    val moveInFoot = !(raise && trader)
    Sheet(
        visible, onClose, b.kind.label,
        bottomBar = {
            SheetFoot {
                if (moveInFoot) KwButton("Move", { vm.beginMove(b.id) }, Modifier.weight(1f), tone = ButtonTone.Sun)
                if (raise) {
                    val why = Village.blockedUpgrade(s, b) ?: shortfall(s.store, next.cost)
                    KwButton("Upgrade", { vm.upgrade(b.id); onClose() }, Modifier.weight(1.3f), enabled = why == null, reason = why, costIcon = KwIcon.Embers, cost = "${next.cost.embers}")
                }
                if (trader) KwButton("Trader", { onClose(); onTrader() }, Modifier.weight(1f), tone = ButtonTone.Sun, icon = KwIcon.Trader)
            }
        },
    ) {
        Hero(b.kind, b.level, g.label, goalNow(g))
        val habits = s.habits.filter { it.goal == g }
        val week = (6 downTo 0).map { vm.today.minusDays(it.toLong()) }
        val kept = week.count { d -> habits.any { d in it.doneOn } }
        val timedHabit = habits.firstOrNull { it.window != null }
        SectionLabel((timedHabit?.let { "${it.name} · " } ?: "") + "$kept of the last 7")
        Row(Modifier.fillMaxWidth().rowCard().padding(horizontal = 8.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            for (d in week) {
                val state = when {
                    habits.any { d in it.doneOn } -> MarkState.Kept
                    d != vm.today -> MarkState.Missed
                    habits.any { h -> h.window?.contains(vm.timeOfDay) == true } -> MarkState.Now
                    else -> MarkState.Open
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicText(d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()), style = Kw.type.section.copy(color = KwColors.InkMuted))
                    KeptMark(state, size = 30.dp)
                }
            }
        }
        if (next != null && !top) {
            SectionLabel("Level ${b.level + 1}")
            TapRow(null) {
                Column(Modifier.weight(1f)) {
                    if (timed) {
                        val need = next.cost.embers
                        LabeledProgressBar((s.store.embers.toFloat() / need).coerceIn(0f, 1f), "${minOf(s.store.embers, need)} of $need embers")
                    } else {
                        val need = Goals.DAYS[b.level]
                        LabeledProgressBar((Goals.days(s, g).toFloat() / need).coerceIn(0f, 1f), "${minOf(Goals.days(s, g), need)} of $need days", fill = KwFill.Work)
                    }
                    Note(goalNext(g), Modifier.padding(top = 6.dp), small = true)
                }
                KwIconImage(if (timed) KwIcon.Embers else KwIcon.Day, 34.dp)
            }
            Note(
                when {
                    g !in Goals.live(s) -> "No habit has this goal now, so it stays as it is."
                    timed -> "Its habit is timed, so you upgrade it with embers."
                    else -> "It grows with the days its goal is kept. With a timed habit you would upgrade it with embers."
                },
                Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp), small = true,
            )
        } else if (next != null) {
            // Below the last level but at the cap: a harder version of its habit lifts the cap.
            SectionLabel("Level ${b.level + 1}")
            TapRow(null) {
                KwIconImage(KwIcon.Lock, 34.dp)
                RowText("Stops at level ${b.level}", Village.blockedUpgrade(s, b), Modifier.weight(1f))
            }
        }
        val hearth = Village.hearth(s) + 1
        if (g in Goals.live(s) && hearth <= Kind.Hall.levels.size) {
            val need = Goals.FOR_HEARTH.getOrElse(hearth - 1) { 3 }
            if (need > 0) {
                Spacer(Modifier.height(10.dp))
                TapRow(null) {
                    KwIconImage(KwIcon.Flame, 34.dp)
                    RowText(
                        "Hearth $hearth needs level $need",
                        if (b.level >= need) "Done. Every goal building needs this level." else "Every goal building needs this level first.",
                        Modifier.weight(1f),
                    )
                    KeptMark(if (b.level >= need) MarkState.Kept else MarkState.Open, size = 30.dp)
                }
            }
        }
        if (!moveInFoot) {
            Spacer(Modifier.height(10.dp))
            TapRow({ vm.beginMove(b.id) }, clickLabel = "Move the ${b.kind.label.lowercase()}") {
                KwIconImage(KwIcon.Build, 30.dp)
                RowText("Move the ${b.kind.label.lowercase()}", "Pick it up and set it down elsewhere", Modifier.weight(1f))
            }
        }
    }
}

/**
 * What a goal building does for the village. In words only, as docs/VOICE.md asks of a sheet:
 * the sizes by level are in [Goals] and docs/CONTENT.md.
 */
internal fun goalNow(g: Goal): String = when (g) {
    Goal.Sleep -> "Towers hit harder in a defence, and the night wisp is tougher."
    Goal.Exercise -> "Your troops have more health."
    Goal.Study -> "Forge research costs less."
    Goal.Other -> "Every harvest and tribute is bigger."
}

/** What the next level of a goal building brings. */
internal fun goalNext(g: Goal): String = when (g) {
    Goal.Sleep -> "Towers hit harder still."
    Goal.Exercise -> "Troops get tougher still."
    Goal.Study -> "Research costs less still."
    Goal.Other -> "The harvest grows more."
}

/** The trader's cart, which comes with the timed habits: one offer a day. */
@Composable
fun TraderSheet(vm: GameUi, visible: Boolean, onClose: () -> Unit) {
    val s = vm.state
    val day = vm.today
    val at = vm.timeOfDay
    Sheet(visible, onClose, "The trader") {
        TapRow(null, Modifier.padding(top = 12.dp)) {
            KwIconImage(KwIcon.Trader, 56.dp)
            RowText(
                traderUntil(s, at)?.let { "Here until ${clockText(it)}" } ?: "Gone for today",
                "The trader comes while a timed habit's window is open.", Modifier.weight(1f), large = true,
            )
        }
        SectionLabel("Today only")
        val o = Trader.offer(day)
        val blocked = Trader.blockedOffer(s, day, at)
        TapRow(null) {
            Medal(o.icon)
            Column(Modifier.weight(1f)) {
                RowText(o.label, o.blurb)
                CostRow(o.cost, s.store, Modifier.padding(top = 4.dp), iconSize = 15.dp)
            }
            KwButton("Buy", vm::buyOffer, tone = ButtonTone.Sun, size = ButtonSize.Small, enabled = blocked == null, reason = blocked)
        }
        blocked?.let { Needs(it, Modifier.padding(top = 6.dp, start = 4.dp)) }
        Row(Modifier.padding(top = 14.dp, start = 4.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KwIconImage(KwIcon.Info, 22.dp)
            Note("Keeping a timed habit in its window pays ${Rules.TIMED_EMBERS} embers. The trader brings a new offer each day.", small = true)
        }
    }
}

private val Offer.icon: KwIcon
    get() = when (this) {
        Offer.Brute -> Troop.Warden.icon
        Offer.BuildersHour -> KwIcon.Builder
        Offer.Iron -> KwIcon.Iron
        Offer.Grain -> KwIcon.Food
    }

/** The harder version the game suggests: yes pays embers and lets the goal building grow; no costs nothing. */
@Composable
fun GrowthSheet(vm: GameUi, visible: Boolean, onEdit: (Draft) -> Unit, onClose: () -> Unit) {
    val g = vm.suggestion
    val h = g?.let { vm.state.habits.firstOrNull { it.id == g.habitId } }
    Sheet(
        visible, onClose, "Ready for more?",
        bottomBar = {
            if (g != null && h != null) SheetFoot {
                GhostButton("Not now", { vm.declineGrowth(); onClose() }, Modifier.semantics { role = Role.Button })
                Spacer(Modifier.weight(0.3f))
                KwButton(
                    if (g.next != null) "Yes" else "Write it",
                    {
                        onClose()
                        val next = g.next
                        if (next != null) vm.acceptGrowth(next)
                        else { vm.growing = h.id; onEdit(Draft.HabitDraft(h, isNew = false)) }
                    },
                    Modifier.weight(1.3f),
                )
            }
        },
    ) {
        if (g == null || h == null) return@Sheet
        Note("You kept ${h.name} for three weeks. Here is a harder version.", Modifier.padding(top = 12.dp, start = 4.dp, end = 4.dp))
        SectionLabel("The harder version")
        TapRow(null) {
            Medal(h.yields.icon)
            RowText(g.text, h.name, Modifier.weight(1f))
            Amount(KwIcon.Embers, "+${Growth.EMBERS}")
        }
        val goal = h.goal
        if (goal != null) Note(
            "The ${goal.kind.label.lowercase()} can grow a level higher.",
            Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp), small = true,
        )
        Note("Saying no costs nothing. The next offer comes in three weeks.", Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp), small = true)
    }
}
