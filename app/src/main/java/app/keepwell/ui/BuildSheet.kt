package app.keepwell.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.keepwell.audio.Sfx
import app.keepwell.core.Actions
import app.keepwell.core.Goals
import app.keepwell.core.Kind
import app.keepwell.core.Onboarding
import app.keepwell.core.Stock
import app.keepwell.core.TrapKind
import app.keepwell.core.KeepsakeKind
import app.keepwell.core.Keepsakes
import app.keepwell.core.Traps
import app.keepwell.core.Village
import app.keepwell.core.Walls
import app.keepwell.core.describe
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.CssRadial
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.LockBadge
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.SheetTab
import app.keepwell.ui.kit.SheetTabs
import app.keepwell.ui.kit.animatedFill
import app.keepwell.ui.kit.coachTarget
import app.keepwell.ui.kit.kwAppear
import app.keepwell.ui.kit.kwClickable
import app.keepwell.ui.kit.kwFrame
import app.keepwell.ui.kit.rowCard

/**
 * The groups of the Build sheet. Every kind but the Hearth is in exactly one, which BuildRolesTest
 * checks. Goal buildings come with a habit's goal and cannot be placed from here; they are listed
 * so the player sees them.
 */
enum class BuildRole(val title: String, val kinds: List<Kind>) {
    Homes("Homes and harvest", listOf(Kind.House, Kind.Farm, Kind.Lumber, Kind.Watermill)),
    Storage("Storage", listOf(Kind.Granary, Kind.TimberYard, Kind.EmberChest)),
    Defence("Defence", listOf(Kind.Tower, Kind.Mortar, Kind.AirPost, Kind.PatrolPost)),
    Army("Army and magic", listOf(Kind.Camp, Kind.Barracks, Kind.Stoneworks, Kind.Loft, Kind.Shrine, Kind.Forge)),
    Goals("Goals", listOf(Kind.BellTower, Kind.TrainingYard, Kind.Scriptorium, Kind.StandingStone)),
}

/** What a building does, in a few words that fit two lines of a card. [Kind.blurb] is the full story. */
val Kind.tagline: String
    get() {
        val l = levels[0]
        return when (this) {
            Kind.Hall -> "Opens more buildings and levels"
            Kind.House -> "One more builder each"
            Kind.Camp -> "Room for ${l.space} more troops"
            Kind.Farm, Kind.Lumber -> "Adds ${l.yields.describe()} to the harvest"
            Kind.Barracks -> "Trains brutes and archers"
            Kind.Stoneworks -> "Trains moss colossi"
            Kind.Loft -> "Trains lantern wisps"
            Kind.Granary, Kind.TimberYard, Kind.EmberChest -> "Holds ${l.holds.describe()} more"
            Kind.Tower -> "Shoots raiders, ${l.damage} damage a shot"
            Kind.Mortar -> "Fires embers a long way"
            Kind.AirPost -> "Shoots fliers, far and fast"
            Kind.PatrolPost -> "${l.patrol} clay brutes on patrol"
            Kind.Forge -> "Opens troop research"
            Kind.Watermill -> "Dew catchers make 50% more"
            Kind.Shrine -> "Brews spells from embers"
            Kind.BellTower -> "Towers hit harder"
            Kind.TrainingYard -> "Troops get more health"
            Kind.Scriptorium -> "Forge research costs less"
            Kind.StandingStone -> "Bigger harvest and tribute"
        }
    }

private val TrapKind.tagline: String
    get() = when (this) {
        TrapKind.Spike -> "A heavy blow to one raider"
        TrapKind.Fire -> "Burns raiders near it"
    }

/** Everything that can be built, what each costs, and why some cannot be built yet. */
@Composable
fun BuildSheet(vm: GameUi, visible: Boolean, tab: Int = 0, onTab: (Int) -> Unit = {}, next: Kind? = null, onClose: () -> Unit) {
    val s = vm.state
    Sheet(
        visible, onClose, "Build",
        bottomBar = {
            SheetTabs(
                listOf(
                    SheetTab("Buildings", "${Village.buildersFree(s)}/${Village.builders(s)} builders free"),
                    SheetTab("Walls", "${s.walls.size}/${Walls.max(s)} tiles"),
                    SheetTab("Keepsakes", "${Keepsakes.forSale(s, vm.today).size + Keepsakes.stored(s).size} ready"),
                ),
                tab, onTab,
            )
        },
        // The storage bars stay in view above the list, so the player sees what each build leaves.
        maxHeight = 0.68f,
    ) {
        TabSwap(tab) {
            when (it) {
                0 -> Buildings(vm, next, onClose)
                1 -> WallsTab(vm, onClose)
                else -> KeepsakesTab(vm, onClose)
            }
        }
    }
}

@Composable
private fun ColumnScope.Buildings(vm: GameUi, next: Kind?, onClose: () -> Unit) {
    val s = vm.state
    Note(
        "${Village.buildersFree(s)} of ${Village.builders(s)} builders free. They work ${Village.FOCUS_BUILD_SPEED} times faster while you focus.",
        Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp),
    )
    if (s.sites.isNotEmpty()) {
        SectionLabel("At work")
        for (c in s.sites) {
            SiteRow(
                c.kind, if (c.upgrade) "Upgrading to level ${c.level}" else "New",
                shortTime(Actions.timeLeft(s, c, s.focus != null)), c.progress,
            ) { onClose(); vm.selected = c.id }
            Spacer(Modifier.height(8.dp))
        }
    }
    // The first-run tour lights the building it suggests and puts it on top, where the coach mark finds it;
    // so does a first-time moment for the building it asks for ([momentBuild]), while one stands to be built.
    val suggested = tourBuild(s) ?: next?.takeIf { Village.count(s, it) == 0 }
    if (suggested != null) {
        SectionLabel("Build this next")
        KindCard(vm, suggested, onClose, wide = true, live = true, modifier = Modifier.coachTarget("row:${suggested.name}"))
    }
    for (role in BuildRole.entries) {
        // What can be built now comes first in each group, then what is all built, then what is still locked.
        val kinds = role.kinds.filter { it != suggested }.sortedBy { k ->
            when {
                Village.maxCount(s, k) == 0 -> 2
                Village.count(s, k) >= Village.maxCount(s, k) -> 1
                else -> 0
            }
        }
        if (kinds.isEmpty()) continue
        SectionLabel(role.title)
        if (role == BuildRole.Goals) Note(
            "These come with a goal. Give a habit one in its editor.",
            Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp).fillMaxWidth(), small = true,
        )
        CardGrid(kinds) { k, m -> KindCard(vm, k, onClose, modifier = m.coachTarget("row:${k.name}")) }
    }
    Note(
        "Embers come from each kept day, focus sessions, timed habits kept in their window, whole routines and blight camps. Everything else comes from habits, buildings, attacks and defences.",
        Modifier.padding(top = 14.dp, start = 4.dp, end = 4.dp), small = true,
    )
}

/** Two cards to a row, each row as tall as its tallest card. */
@Composable
private fun <T> CardGrid(items: List<T>, card: @Composable (T, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in items.chunked(2)) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (item in row) card(item, Modifier.weight(1f).fillMaxHeight())
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** A building kind as a card: its state decides the badge, the line under the name and the foot. */
@Composable
private fun KindCard(vm: GameUi, k: Kind, onClose: () -> Unit, modifier: Modifier = Modifier, wide: Boolean = false, live: Boolean = false) {
    val s = vm.state
    val count = Village.count(s, k)
    val max = Village.maxCount(s, k)
    val goal = Goals.goalOf(k) != null
    val why = Village.blockedBuild(s, k)
    val locked = !goal && max == 0
    val full = !goal && !locked && count >= max
    val blocked = why != null || !s.store.covers(k.levels[0].cost)
    // What stops a build for now, such as busy builders. The other reasons have their own place on the card.
    val warn = why.takeIf { !goal && !locked && !full }
    ShopCard(
        icon = k.icon, name = k.label,
        line = warn ?: k.tagline, warn = warn != null,
        cost = k.levels[0].cost.takeIf { !goal && !locked && !full }, store = s.store,
        time = when {
            goal || locked || full -> null
            // The tour's tower goes up in seconds ([Onboarding.quick]).
            Onboarding.active(s) && k == Onboarding.BUILD -> shortTime(Onboarding.QUICK_MS)
            else -> buildTime(k.levels[0].minutes)
        },
        count = when {
            goal -> if (count > 0) "Built" else null
            locked -> null
            else -> "$count/$max"
        },
        full = full || (goal && count > 0),
        foot = when {
            goal -> if (count > 0) "Level ${Village.level(s, k)}" else "Comes with a goal"
            locked || full -> why
            else -> null
        },
        locked = locked, faded = locked || full || goal, live = live, wide = wide,
        clickLabel = "Build ${k.label}", modifier = modifier, blocked = blocked,
    ) { if (!blocked) onClose(); vm.beginBuild(k) }
}

/**
 * One thing the shop sells. The icon on its parchment stage leads; the name, a line on what it does
 * and the cost (red where the store is short) follow. [foot] replaces the cost when it cannot be
 * bought, with the reason. [wide] lays it out as a row, for a single card that stands alone.
 */
@Composable
private fun ShopCard(
    icon: KwIcon,
    name: String,
    line: String,
    warn: Boolean,
    cost: Stock?,
    store: Stock,
    time: String?,
    count: String?,
    full: Boolean,
    foot: String?,
    locked: Boolean,
    faded: Boolean,
    live: Boolean,
    wide: Boolean,
    clickLabel: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    blocked: Boolean = false,
    onClick: () -> Unit,
) {
    val card = modifier
        .kwAppear()
        .then(if (faded && !live) Modifier.kwFrame(Corners(14.dp), KwBrush.vertical(Color(0x66FFFAEC), Color(0x59FFFAEC)), rings = listOf(Ring(1.dp, KwColors.RowLine))) else Modifier.rowCard(live = live))
        .kwClickable(onClickLabel = clickLabel, depth = 0.97f, sound = if (blocked) null else Sfx.Tap, onClick = onClick)
        .semantics(mergeDescendants = true) { contentDescription = listOfNotNull(name, line, count, foot).joinToString(". ") }
        .padding(8.dp)
    val text: @Composable ColumnScope.() -> Unit = {
        BasicText(name, style = Kw.type.titleSmall.copy(color = if (locked) KwColors.InkMuted else KwColors.Ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
        BasicText(
            line, Modifier.padding(top = 2.dp),
            style = Kw.type.bodySmall.copy(color = if (warn) KwColors.Short else KwColors.InkFaint),
            minLines = if (wide) 1 else 2, maxLines = 3,
        )
        // In the grid the cost sits on the card's floor, so the chips of a row line up.
        if (wide) Spacer(Modifier.height(6.dp)) else Spacer(Modifier.weight(1f).height(6.dp))
        when {
            foot != null -> Foot(foot, locked)
            cost != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                CostChips(cost, store, Modifier.weight(1f, fill = false))
                if (unit != null) BasicText(unit, Modifier.padding(start = 6.dp), style = Kw.type.bodySmall.copy(color = KwColors.InkFaint))
            }
        }
    }
    if (wide) {
        Row(card.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stage(icon, Modifier.size(104.dp), locked, time, count, full, iconSize = 92.dp)
            Column(Modifier.weight(1f), content = text)
        }
    } else {
        Column(card) {
            Stage(icon, Modifier.fillMaxWidth().height(104.dp), locked, time, count, full, iconSize = 96.dp)
            Spacer(Modifier.height(8.dp))
            Column(Modifier.weight(1f).padding(horizontal = 2.dp), content = text)
        }
    }
}

/**
 * The parchment stage a thing stands on: a lit centre fading to a warm edge in a bronze ring.
 * The build time sits in its lower left and the count in its upper right. Locked, the thing is
 * greyed and a lock stands in for the count.
 */
@Composable
private fun Stage(icon: KwIcon, modifier: Modifier, locked: Boolean, time: String?, count: String?, full: Boolean, iconSize: Dp) {
    val light = if (locked) Color(0xFFEDE4D0) else KwColors.SelectedHi
    val edge = if (locked) Color(0xFFD3C5A6) else Color(0xFFE6C88E)
    Box(
        modifier
            .kwFrame(Corners(12.dp), CssRadial(0.5f, 0.42f, false, listOf(0f to light, 1f to edge)), rings = listOf(Ring(1.5.dp, if (locked) KwColors.Label else KwColors.BronzeMid))),
        contentAlignment = Alignment.Center,
    ) {
        KwIconImage(icon, iconSize, dull = locked)
        if (locked) LockBadge(null, Modifier.align(Alignment.TopEnd).padding(5.dp), size = 26.dp)
        if (count != null) Badge(count, full, Modifier.align(Alignment.TopEnd).padding(5.dp))
        if (time != null) TimeChip(time, Modifier.align(Alignment.BottomStart).padding(5.dp))
    }
}

/** The count on a stage: oak while more can be built, worn brass once every one allowed is up. */
@Composable
private fun Badge(text: String, full: Boolean, modifier: Modifier) {
    Box(
        modifier
            .kwFrame(
                Corners(9.dp),
                if (full) KwBrush.vertical(KwColors.OffHi, KwColors.OffLo) else KwBrush.vertical(KwColors.WoodHi, KwColors.Wood),
                rings = listOf(Ring(1.dp, if (full) KwColors.BronzeLo else KwColors.BronzeHi)),
            )
            .padding(horizontal = 6.dp, vertical = 1.dp),
    ) { BasicText(text, style = Kw.type.number.copy(fontSize = Kw.type.number.fontSize * 0.87f, color = if (full) KwColors.Ink else Color.White)) }
}

@Composable
private fun TimeChip(text: String, modifier: Modifier) {
    Row(
        modifier
            .kwFrame(Corners(9.dp), KwBrush.vertical(Color(0xD93A2515), Color(0xD92C1C10)))
            .padding(start = 3.dp, end = 6.dp, top = 1.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        KwIconImage(KwIcon.Timer, 15.dp)
        BasicText(text, style = Kw.type.number.copy(fontSize = Kw.type.number.fontSize * 0.8f, color = KwColors.LightCream))
    }
}

/** A cost as chips, one per resource. A chip the store cannot cover turns red. */
@Composable
private fun CostChips(cost: Stock, store: Stock, modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((r, n) in cost.parts) {
            val short = store[r] < n
            Row(
                Modifier
                    .kwFrame(
                        Corners(8.dp),
                        if (short) KwBrush.vertical(Color(0xFFFBE1D8), Color(0xFFF3C9BC)) else KwBrush.vertical(KwColors.SelectedHi, KwColors.Brass),
                        rings = listOf(Ring(1.dp, if (short) Color(0xA6B32A2A) else KwColors.BronzeMid)),
                    )
                    .padding(start = 2.dp, end = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                KwIconImage(r.icon, 18.dp)
                BasicText(compact(n), style = Kw.type.number.copy(fontSize = Kw.type.number.fontSize * 0.93f, color = if (short) KwColors.Short else KwColors.Ink))
            }
        }
    }
}

/** Why a card cannot be bought, where its cost would be. */
@Composable
private fun Foot(text: String, locked: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (locked) KwIconImage(KwIcon.Lock, 15.dp)
        BasicText(text, style = Kw.type.bodySmall.copy(color = KwColors.Label))
    }
}

/** A building going up: its icon, what is happening, the time left and a fill for the progress. */
@Composable
private fun SiteRow(kind: Kind, detail: String, left: String, progress: Float, onClick: () -> Unit) {
    val done = animatedFill(progress)
    TapRow(
        onClick, clickLabel = "Open the ${kind.label.lowercase()}",
        modifier = Modifier.drawBehind {
            drawRoundRect(Color(0x59A7D65A), size = size.copy(width = size.width * done), cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()))
        },
    ) {
        Stage(kind.icon, Modifier.size(56.dp), locked = false, time = null, count = null, full = false, iconSize = 52.dp)
        Column(Modifier.weight(1f)) {
            BasicText(kind.label, style = Kw.type.title.copy(color = KwColors.Ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(detail, Modifier.padding(top = 2.dp), style = Kw.type.bodySmall.copy(color = KwColors.InkFaint))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            KwIconImage(KwIcon.Timer, 18.dp)
            BasicText(left, style = Kw.type.number.copy(color = KwColors.InkMuted))
        }
    }
}

@Composable
private fun ColumnScope.WallsTab(vm: GameUi, onClose: () -> Unit) {
    val s = vm.state
    val full = s.walls.size >= Walls.max(s)
    val wallBlocked = full || !s.store.covers(Walls.LEVELS[0].cost)
    SectionLabel("Walls")
    ShopCard(
        // The look of the village's best wall, so a stone village's card does not show a palisade.
        icon = wallIcon(s.walls.maxOfOrNull { it.level } ?: 1), name = "Wall",
        line = "Lay a line of wall, a tile at a time. No builders needed.", warn = false,
        cost = Walls.LEVELS[0].cost.takeIf { !full }, store = s.store, unit = "a tile",
        time = null, count = "${s.walls.size}/${Walls.max(s)}", full = full,
        foot = if (full) "More at the next Hearth level" else null,
        locked = false, faded = full, live = false, wide = true, clickLabel = "Lay wall",
        blocked = wallBlocked,
    ) { if (!wallBlocked) onClose(); vm.beginWalls() }
    Note(
        "${s.walls.size} of ${Walls.max(s)} tiles laid. Tap a wall in the village to upgrade or take it down.",
        Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp), small = true,
    )
    SectionLabel("Traps")
    val h = Village.hearth(s)
    CardGrid(TrapKind.entries) { k, m ->
        val why = Traps.blocked(s, k)
        val locked = h < k.hearth
        val set = !locked && Traps.count(s, k) >= Traps.limit(k, h)
        val trapBlocked = why != null
        ShopCard(
            icon = k.icon, name = k.label,
            // A short store already shows on the red chips, so the line keeps saying what the trap does.
            line = k.tagline, warn = false,
            cost = k.cost.takeIf { !locked && !set }, store = s.store,
            time = null, count = if (locked) null else "${Traps.count(s, k)}/${Traps.limit(k, h)}", full = set,
            foot = if (locked) why else if (set) "More at the next Hearth level" else null,
            locked = locked, faded = why != null && (locked || set), live = false, wide = false,
            clickLabel = "Set a ${k.label.lowercase()}", modifier = m, blocked = trapBlocked,
        ) { if (!trapBlocked) onClose(); vm.beginTrap(k) }
    }
    Note(
        "A trap goes off once. One tap on a sprung trap sets every trap again. Raiders never see them.",
        Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp), small = true,
    )
}

/**
 * Keepsakes ([Keepsakes]): the ones bought and put away, ready to place; the ones earned and not
 * bought yet; and the milestones still ahead, with how far along they are.
 */
@Composable
private fun ColumnScope.KeepsakesTab(vm: GameUi, onClose: () -> Unit) {
    val s = vm.state
    val embers = Keepsakes.embers(s)
    Note(
        "A keepsake marks a milestone. Reach one, then buy its keepsake with embers, those in piles included. Keepsakes do nothing in battle.",
        Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp),
    )
    val stored = Keepsakes.stored(s)
    if (stored.isNotEmpty()) {
        SectionLabel("Ready to place")
        CardGrid(stored) { k, m ->
            ShopCard(
                icon = k.kind.icon, name = keepsakeName(k.kind, k.name), line = "Tap a free tile to set it down", warn = false,
                cost = null, store = s.store, time = null, count = null, full = false, foot = null,
                locked = false, faded = false, live = true, wide = false, clickLabel = "Place the ${keepsakePlaceName(k.kind, k.name)}", modifier = m,
            ) { onClose(); vm.beginKeepsake(k) }
        }
    }
    val sale = Keepsakes.forSale(s, vm.today)
    if (sale.isNotEmpty()) {
        SectionLabel("Earned")
        CardGrid(sale) { e, m ->
            val why = Keepsakes.blocked(s, e, vm.today)
            ShopCard(
                icon = e.kind.icon, name = e.label, line = e.kind.blurb, warn = false,
                // The embers in the pile count too, so the chip compares the price with both.
                cost = Stock(embers = e.kind.price), store = Stock(embers = embers), time = null, count = null, full = false,
                foot = why, locked = false, faded = why != null, live = why == null, wide = false,
                clickLabel = "Buy the ${e.label.lowercase()}", modifier = m, blocked = why != null,
            ) { if (why == null) onClose(); vm.buyKeepsake(e) }
        }
    }
    // Every kind not earned yet, and the statue while some habit has none: the next milestone to reach.
    val earned = Keepsakes.earned(s, vm.today).map { it.kind }.toSet()
    val ahead = KeepsakeKind.entries.filter { it !in earned || (it == KeepsakeKind.Statue && s.habits.any { h -> Keepsakes.bestRun(h) < Keepsakes.STATUE_RUN }) }
    if (ahead.isNotEmpty()) {
        SectionLabel("Milestones ahead")
        CardGrid(ahead) { k, m ->
            val p = Keepsakes.progress(s, k)
            ShopCard(
                icon = k.icon, name = k.label, line = k.milestone, warn = false,
                cost = Stock(embers = k.price), store = Stock(embers = embers), time = null,
                count = p?.let { (done, need) -> "$done/$need" }, full = false, foot = null,
                locked = true, faded = true, live = false, wide = false,
                clickLabel = k.label, modifier = m, blocked = true,
            ) {}
        }
    }
    Note(
        "A keepsake is yours for good. Tap one in the village to put it away and place it somewhere else.",
        Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp), small = true,
    )
}

/** "statue of Walk" or "lantern arch": the name in a sentence, with the habit's name as the owner wrote it. */
fun keepsakePlaceName(kind: KeepsakeKind, habit: String?): String =
    if (kind == KeepsakeKind.Statue && habit != null) "statue of $habit" else kind.label.lowercase()

/** "Statue of Walk" for a statue that keeps its habit's name, else the kind's label. */
fun keepsakeName(kind: KeepsakeKind, habit: String?): String = if (kind == KeepsakeKind.Statue && habit != null) "Statue of $habit" else kind.label
