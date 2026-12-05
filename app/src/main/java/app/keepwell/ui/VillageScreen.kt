package app.keepwell.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.keepwell.core.Actions
import app.keepwell.core.Building
import app.keepwell.core.Construction
import app.keepwell.core.GameState
import app.keepwell.core.Kind
import app.keepwell.core.Res
import app.keepwell.core.Troop
import app.keepwell.core.Village
import app.keepwell.core.Walls
import app.keepwell.core.describe
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.CornerTile
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.FlameMedallion
import app.keepwell.ui.kit.FramedPanel
import app.keepwell.ui.kit.GhostButton
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwFill
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.LabeledProgressBar
import app.keepwell.ui.kit.LevelCoin
import app.keepwell.ui.kit.LockBadge
import app.keepwell.ui.kit.ProfileBadge
import app.keepwell.ui.kit.ResourceChip
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.SheetFoot
import app.keepwell.ui.kit.SheetTab
import app.keepwell.ui.kit.SheetTabs
import app.keepwell.ui.kit.TileTone
import app.keepwell.ui.kit.kwFrame
import app.keepwell.ui.kit.painter
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Which sheet is open over the village. The sheets are drawn at the app's top level. */
class Overlays {
    var editing by mutableStateOf<Draft?>(null)
    var building by mutableStateOf(false)
    var today by mutableStateOf(false)
    var todayTab by mutableIntStateOf(0)
    var battle by mutableStateOf(false)
}

@Composable
fun VillageScreen(vm: GameUi, overlays: Overlays, onArmy: () -> Unit, onFocus: () -> Unit) {
    val s = vm.state
    // The village sits in the open band between the header and the bottom row, so the camera looks
    // a little past the middle of the plot, towards the near corner. It pans as far as the fog.
    val cam = rememberIsoCam(centre = Village.SIZE / 2f + 2.5f, half = 12f, reach = Village.open(Village.hearth(s)) / 2f + 2f)
    Box(Modifier.fillMaxSize()) {
        World(see = true) {
            VillageScene(
                s, Modifier.fillMaxSize(), cam,
                placing = vm.placing, placeFits = vm.placeFits, selected = vm.selected,
                wallDraft = vm.wallDraft?.tiles.orEmpty(),
                wallFits = vm.wallDraft?.tiles?.let { Walls.blockedLine(s, it) == null } ?: true,
                selectedWall = vm.selectedWall,
                onTap = { x, z, g ->
                    when {
                        vm.wallDraft != null -> vm.aimWall(x, z)
                        vm.placing != null -> vm.aim(x, z)
                        else -> {
                            vm.selected = pickAt(s, g)
                            vm.selectedWall = if (vm.selected == null) pickWall(s, g) else null
                        }
                    }
                },
            )
        }
        Mist()
        VillageHud(vm, overlays, onArmy, onFocus)
    }
}

/** The resources the village HUD shows. The Today sheet spends nothing, so it shows none. */
private fun hudKeys(o: Overlays): List<Res> = when {
    o.today || o.editing != null -> emptyList()
    o.battle -> listOf(Res.Food, Res.Timber, Res.Iron)
    else -> listOf(Res.Food, Res.Timber, Res.Stone, Res.Lore, Res.Work)
}

/**
 * Everything drawn over the village: the profile and storage bars at the top; at the bottom the
 * Battle and Build tiles with the start banner between them, or the placement bar while placing.
 */
@Composable
fun VillageHud(vm: GameUi, overlays: Overlays, onArmy: () -> Unit, onFocus: () -> Unit) {
    val s = vm.state
    Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Profile(vm, Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 12.dp))
        StoreBars(s, hudKeys(overlays), Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 12.dp))
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            when {
                vm.wallDraft != null -> WallBar(vm)
                vm.placing != null -> PlacementBar(vm)
                else -> {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        val ready = Troop.entries.sumOf { Village.ready(s, it) }
                        ResourceChip(KwIcon.Army, "Army $ready", Modifier.clickable(role = Role.Button, onClickLabel = "Open the army", onClick = onArmy))
                        Spacer(Modifier.weight(1f))
                        vm.focusSecondsLeft?.let { left ->
                            ResourceChip(KwIcon.Focus, "%d:%02d".format(left / 60, left % 60), Modifier.clickable(role = Role.Button, onClickLabel = "Open the focus session", onClick = onFocus))
                            Spacer(Modifier.weight(1f))
                        }
                        ResourceChip(KwIcon.Builder, "${Village.buildersFree(s)}/${Village.builders(s)}", Modifier.semantics { contentDescription = "${Village.buildersFree(s)} of ${Village.builders(s)} builders free" })
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 18.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // The pip says today's defence still pays.
                        CornerTile(
                            "Battle", KwIcon.Battle, TileTone.Battle, { overlays.battle = true },
                            Modifier.semantics { role = Role.Button },
                            pipIcon = if (s.defendedOn != vm.today) KwIcon.Flame else null,
                        )
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            TodayChip(vm) { overlays.todayTab = 0; overlays.today = true }
                            Spacer(Modifier.height(10.dp))
                            StartBanner(vm, onAddTask = { overlays.editing = newTaskDraft(vm) })
                        }
                        CornerTile("Build", KwIcon.Build, TileTone.Build, { overlays.building = true }, Modifier.semantics { role = Role.Button })
                    }
                }
            }
        }
    }
}

/** The Hearth's medallion and name. Debug builds hide shortcuts behind a long press on it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Profile(vm: GameUi, modifier: Modifier) {
    val age = Village.hearth(vm.state)
    var tools by remember { mutableStateOf(false) }
    Column(modifier) {
        ProfileBadge(
            Village.hearthName(age), "Hearth $age · ${dateLine(vm.today)}", age,
            Modifier.combinedClickable(onClick = {}, onLongClick = { if (vm.debug) tools = !tools }),
        )
        if (tools) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((label, act) in listOf("+ all" to vm::debugGrant, "+ day" to vm::debugAddDay, "H2" to { vm.debugJump(2) }, "H3" to { vm.debugJump(3) })) {
                    KwButton(label, act, tone = ButtonTone.Gold, size = ButtonSize.Small)
                }
            }
        }
    }
}

fun dateLine(d: LocalDate) =
    "${d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())}"

/**
 * A kit button that can say no. The kit's button has no disabled state, so a button that cannot
 * act wears the Off enamel and ignores the tap.
 */
@Composable
fun ActButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: ButtonTone = ButtonTone.Crimson,
    enabled: Boolean = true,
    size: ButtonSize = ButtonSize.Regular,
    icon: KwIcon? = null,
) {
    KwButton(
        text, { if (enabled) onClick() },
        modifier.semantics { role = Role.Button; if (!enabled) contentDescription = "$text, not possible yet" },
        tone = if (enabled) tone else ButtonTone.Off, size = size, icon = icon,
    )
}

@Composable
private fun PlacementBar(vm: GameUi) {
    val p = vm.placing ?: return
    FramedPanel(Modifier.padding(horizontal = 16.dp, vertical = 16.dp).fillMaxWidth()) {
        RowText(if (p.moving != null) "Move the ${p.kind.label.lowercase()}" else "Place the ${p.kind.label.lowercase()}", null)
        Note(
            if (vm.placeFits) "Tap the ground to move it. Drag to look around." else "Something is in the way. Tap a free spot.",
            color = if (vm.placeFits) KwColors.InkMuted else KwColors.Short,
        )
        if (p.moving == null) CostRow(p.kind.levels[0].cost, vm.state.store, Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KwButton("Cancel", { vm.placing = null }, Modifier.weight(1f), tone = ButtonTone.Gold)
            ActButton(if (p.moving != null) "Move here" else "Build here", vm::confirmPlace, Modifier.weight(1.3f), enabled = vm.placeFits)
        }
    }
}

@Composable
private fun WallBar(vm: GameUi) {
    val d = vm.wallDraft ?: return
    val s = vm.state
    val tiles = d.tiles
    val blocked = if (tiles.isEmpty()) null else Walls.blockedLine(s, tiles)
    val new = tiles.count { (x, z) -> Walls.at(s, x, z) == null }
    FramedPanel(Modifier.padding(horizontal = 16.dp, vertical = 16.dp).fillMaxWidth()) {
        RowText("Lay a wall", null)
        Note(
            when {
                d.start == null -> "Tap where the wall starts."
                blocked != null -> blocked
                else -> "Tap where it ends. $new tiles, ${s.walls.size + new} of ${Walls.max(s)} allowed."
            },
            color = if (blocked != null) KwColors.Short else KwColors.InkMuted,
        )
        if (new > 0) CostRow(Walls.cost(s, tiles), s.store, Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KwButton("Done", { vm.wallDraft = null }, Modifier.weight(1f), tone = ButtonTone.Gold)
            ActButton("Build wall", vm::confirmWalls, Modifier.weight(1.3f), enabled = new > 0 && blocked == null)
        }
    }
}

// The build sheet.

/** Everything that can be built, what each costs, and why some cannot be built yet. */
@Composable
fun BuildSheet(vm: GameUi, visible: Boolean, onClose: () -> Unit) {
    val s = vm.state
    var tab by remember { mutableIntStateOf(0) }
    Sheet(
        visible, onClose, "Build",
        bottomBar = {
            SheetTabs(
                listOf(SheetTab("${Village.buildersFree(s)}/${Village.builders(s)}", "Buildings"), SheetTab("${s.walls.size}/${Walls.max(s)}", "Walls")),
                tab, { tab = it },
            )
        },
        // The storage bars stay in view above the list, so the player sees what each build leaves.
        maxHeight = 0.68f,
    ) {
        if (tab == 0) Buildings(vm, onClose) else WallsTab(vm, onClose)
    }
}

@Composable
private fun ColumnScope.Buildings(vm: GameUi, onClose: () -> Unit) {
    val s = vm.state
    Note(
        "${Village.buildersFree(s)} of ${Village.builders(s)} builders free. They work ${Village.FOCUS_BUILD_SPEED}× faster while you focus.",
        Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp),
    )
    if (s.sites.isNotEmpty()) {
        SectionLabel("At work")
        for (c in s.sites) {
            BuildRow(
                c.kind, c.kind.label,
                if (c.upgrade) "Level ${c.level - 1} → ${c.level} · done in ${shortTime(Actions.timeLeft(s, c, false))}" else "New · done in ${shortTime(Actions.timeLeft(s, c, false))}",
                trailingTop = if (s.focus != null) "Focus ×${Village.FOCUS_BUILD_SPEED}" else shortTime(Actions.timeLeft(s, c, false)),
                cost = null, progress = c.progress,
                clickLabel = "Open the ${c.kind.label.lowercase()}",
            ) { onClose(); vm.selected = c.id }
            Spacer(Modifier.height(6.dp))
        }
    }
    val kinds = Kind.entries.filter { it != Kind.Hall }
    val (open, shut) = kinds.partition { Village.blockedBuild(s, it) == null }
    if (open.isNotEmpty()) {
        SectionLabel("Ready to build")
        for (k in open) {
            BuildRow(
                k, k.label, if (Village.count(s, k) == 0) k.blurb else "${Village.count(s, k)} of ${Village.maxCount(s, k)} built",
                trailingTop = buildTime(k.levels[0].minutes), cost = k.levels[0].cost, store = s.store,
                clickLabel = "Build ${k.label}",
            ) { onClose(); vm.beginBuild(k) }
            Spacer(Modifier.height(6.dp))
        }
    }
    if (shut.isNotEmpty()) {
        SectionLabel("Not yet")
        for (k in shut) {
            BuildRow(
                k, k.label, Village.blockedBuild(s, k) ?: k.blurb,
                trailingTop = buildTime(k.levels[0].minutes), cost = k.levels[0].cost, store = s.store, locked = true,
                clickLabel = "Build ${k.label}",
            ) { onClose(); vm.beginBuild(k) }
            Spacer(Modifier.height(6.dp))
        }
    }
    Note(
        "Work comes from focus sessions and finished steps. Everything else comes from habits, your buildings and war.",
        Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp), small = true,
    )
}

/**
 * A building in the build list. The kit's BuildingCard shows a single cost, and most buildings
 * cost two or three things, so this row lays out the same parts with a full cost.
 */
@Composable
private fun BuildRow(
    kind: Kind,
    name: String,
    detail: String,
    trailingTop: String,
    cost: app.keepwell.core.Stock?,
    store: app.keepwell.core.Stock? = null,
    progress: Float? = null,
    locked: Boolean = false,
    clickLabel: String,
    onClick: () -> Unit,
) {
    TapRow(
        onClick, clickLabel = clickLabel, faded = locked,
        modifier = if (progress != null) Modifier.drawBehind {
            drawRoundRect(Color(0x59A7D65A), size = size.copy(width = size.width * progress.coerceIn(0f, 1f)), cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()))
        } else Modifier,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Thumb(kind, Modifier.alpha(if (locked) 0.6f else 1f))
            if (locked) LockBadge(null, size = 26.dp)
        }
        // A cost of three or more parts does not fit beside the name, so it goes under it.
        val wide = cost?.takeIf { it.parts.size > 2 }
        Column(Modifier.weight(1f)) {
            RowText(name, detail)
            wide?.let { CostRow(it, store, Modifier.padding(top = 4.dp), iconSize = 15.dp) }
        }
        Column(horizontalAlignment = Alignment.End) {
            BasicText(trailingTop, style = Kw.type.number.copy(color = KwColors.InkMuted))
            if (wide == null && cost != null) CostRow(cost, store, iconSize = 15.dp)
        }
    }
}

/** A building's thumbnail: its stand-in icon in the kit's brass frame. */
@Composable
fun Thumb(kind: Kind, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 52.dp) {
    Box(
        modifier.size(size).kwFrame(Corners(10.dp), KwBrush.vertical(KwColors.SelectedHi, KwColors.Brass), rings = listOf(Ring(1.5.dp, KwColors.BronzeMid))).clip(Corners(10.dp).shape),
        contentAlignment = Alignment.Center,
    ) { Image(kind.icon.painter(), null, Modifier.size(size * 0.8f), contentScale = ContentScale.Fit) }
}

@Composable
private fun ColumnScope.WallsTab(vm: GameUi, onClose: () -> Unit) {
    val s = vm.state
    val full = s.walls.size >= Walls.max(s)
    SectionLabel("Walls")
    TapRow({ onClose(); vm.beginWalls() }, clickLabel = "Lay wall", faded = full) {
        Medal(KwIcon.Defend)
        RowText("Wall", if (full) "More at the next Hearth level" else "Lay a line of wall, a tile at a time. No builders needed.", Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            BasicText("a tile", style = Kw.type.number.copy(color = KwColors.InkMuted))
            CostRow(Walls.LEVELS[0].cost, s.store, iconSize = 15.dp)
        }
    }
    Note(
        "${s.walls.size} of ${Walls.max(s)} tiles laid. Tap a wall in the village to raise or take it down.",
        Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp), small = true,
    )
}

// The building, site and wall sheets.

/** The sheet for whatever is selected in the village: a building or a site still going up. */
@Composable
fun SelectionSheet(vm: GameUi, id: Int?, visible: Boolean, onClose: () -> Unit, onFocus: () -> Unit) {
    val b = vm.state.buildings.firstOrNull { it.id == id }
    val c = vm.state.sites.firstOrNull { it.id == id && !it.upgrade }
    when {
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
                KwButton("Move", { vm.beginMove(b.id) }, Modifier.weight(1f), tone = ButtonTone.Gold)
                if (canRise) {
                    val ok = blocked == null && s.store.covers(b.kind.levels[b.level].cost)
                    ActButton("Upgrade", { vm.upgrade(b.id); onClose() }, Modifier.weight(1.3f), enabled = ok)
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
            if (blocked != null) Warning(blocked, Modifier.padding(top = 6.dp, start = 4.dp))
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
                KwButton("Move", { vm.beginMove(c.id) }, Modifier.weight(1f), tone = ButtonTone.Gold)
                if (vm.state.focus == null) KwButton("Focus", onFocus, Modifier.weight(1.3f), tone = ButtonTone.Ember, icon = KwIcon.Focus)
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
                Modifier.size(72.dp).kwFrame(Corners.Circle, KwBrush.disc(KwColors.BrassHi, KwColors.Brass, KwColors.BrassLo), rings = listOf(Ring(3.dp, KwColors.Bronze), Ring(4.5.dp, KwColors.Outline))),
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
        else "${shortTime(Actions.timeLeft(vm.state, c, false))} left, or ${shortTime(Actions.timeLeft(vm.state, c, true))} if you focus the whole time. Builders work ${Village.FOCUS_BUILD_SPEED}× faster during a focus session.",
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
                if (next != null) ActButton("Upgrade", { vm.upgradeWalls(listOf(w)) }, Modifier.weight(1f), enabled = ok && s.store.covers(next.cost))
            }
        },
    ) {
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Medal(KwIcon.Defend, 56.dp)
            RowText("Level ${w.level} · ${spec.hp} hit points", "Raiders walk round a wall when the way round is short and break through when it is not.", Modifier.weight(1f))
        }
        if (next != null) {
            SectionLabel("Next: ${next.label.lowercase()}")
            TapRow(null) {
                RowText("This tile", "${next.hp} hit points", Modifier.weight(1f))
                CostRow(next.cost, s.store)
            }
            if (row.size > 1) {
                Spacer(Modifier.height(6.dp))
                TapRow(null) {
                    Column(Modifier.weight(1f)) {
                        RowText("The row of ${row.size}", "${next.hp} hit points each")
                        CostRow(Walls.upgradeCost(row), s.store, Modifier.padding(top = 4.dp))
                    }
                    ActButton(
                        "Upgrade ${row.size}", { vm.upgradeWalls(row) }, tone = ButtonTone.Gold, size = ButtonSize.Small,
                        enabled = ok && s.store.covers(Walls.upgradeCost(row)),
                    )
                }
            }
            Walls.blockedUpgrade(s, listOf(w))?.let { Warning(it, Modifier.padding(top = 6.dp, start = 4.dp)) }
        }
        Note("Taking a wall down pays nothing back.", Modifier.padding(top = 10.dp, start = 4.dp), small = true)
    }
}

/** "Builds in 45 min". */
private fun buildTime(minutes: Int) = if (minutes <= 0) "At once" else shortTime(minutes * 60_000L)

private fun effect(s: GameState, b: Building): String? {
    val l = b.spec
    return when {
        !l.yields.isEmpty -> "Brings ${l.yields.describe()} on every day you show up."
        l.space > 0 -> "Room for ${l.space} troops. Your army has ${Village.used(s)} of ${Village.space(s)} places filled."
        b.kind == Kind.House -> "Gives one builder. Your ${Village.builders(s)} builders work at ${Village.buildPercent(s)}% speed."
        l.damage > 0 -> "Shoots raiders for ${l.damage} damage."
        b.kind == Kind.Hall -> "${s.activeDays.size} active days so far. ${Kind.entries.count { Village.maxCount(s, it) > 0 }} kinds of building open."
        b.kind == Kind.Forge -> "Troops can reach level ${b.level + 1}."
        b.kind == Kind.Barracks -> if (b.level >= 2) "Wakes clay brutes, wicker archers and moss colossi." else "Wakes clay brutes and wicker archers."
        else -> null
    }
}

private fun nextEffect(b: Building): String? {
    val n = b.kind.levels[b.level]
    return when {
        !n.yields.isEmpty -> "Brings ${n.yields.describe()} a day"
        n.space > 0 -> "Room for ${n.space} troops"
        b.kind == Kind.House -> "Builders ${Village.HOUSE_SPEED}% faster"
        n.damage > 0 -> "${n.damage} damage a shot"
        b.kind == Kind.Hall -> "Needs ${n.activeDays} active days"
        else -> null
    }
}
