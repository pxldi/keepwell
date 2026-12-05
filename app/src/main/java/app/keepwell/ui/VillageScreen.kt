package app.keepwell.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.keepwell.core.Actions
import app.keepwell.core.Building
import app.keepwell.core.Construction
import app.keepwell.core.Campaign
import app.keepwell.core.GameState
import app.keepwell.core.Goal
import app.keepwell.core.Goals
import app.keepwell.core.Growth
import app.keepwell.core.Nudges
import app.keepwell.core.IsoView
import app.keepwell.core.Kind
import app.keepwell.core.Res
import app.keepwell.core.Village
import app.keepwell.core.Walls
import app.keepwell.core.Trader
import app.keepwell.core.describe
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Which sheet is open. The sheets are drawn at the app's top level, over the nav bar. */
class Overlays {
    var editing by mutableStateOf<Draft?>(null)
    var building by mutableStateOf(false)
    var trading by mutableStateOf(false)
    var growth by mutableStateOf(false)
}

@Composable
fun VillageScreen(vm: GameViewModel, insets: PaddingValues, overlays: Overlays) {
    val s = vm.state
    // The village sits in the open band between the header and the stakes, so the camera looks a
    // little past the middle of the plot, towards the near corner. It pans as far as the fog.
    val cam = rememberIsoCam(centre = Village.SIZE / 2f + 2.5f, half = 12f, reach = Village.open(Village.hearth(s)) / 2f + 2f)
    Box(Modifier.fillMaxSize()) {
        World(see = true) {
            VillageScene(
                s, Modifier.fillMaxSize(), cam,
                placing = vm.placing, placeFits = vm.placeFits, selected = vm.selected,
                wallDraft = vm.wallDraft?.tiles.orEmpty(),
                wallFits = vm.wallDraft?.tiles?.let { Walls.blockedLine(s, it) == null } ?: true,
                selectedWall = vm.selectedWall,
                props = vm.props,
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
        Scrims()
        Column(Modifier.fillMaxSize().padding(top = insets.calculateTopPadding(), bottom = insets.calculateBottomPadding())) {
            Header(vm)
            Spacer(Modifier.weight(1f))
            if (vm.wallDraft != null) WallBar(vm)
            else if (vm.placing != null) PlacementBar(vm)
            else {
                if (vm.raiders) {
                    Pill(
                        "Raiders at the fog edge", GlyphKind.Shield, Modifier.padding(horizontal = 16.dp).fillMaxWidth(), solid = false,
                        sub = "${Nudges.scoutLine(s)} Optional. Up to ${Nudges.most(Village.hearth(s))} iron, more the more stands. Or let them leave at midnight.",
                        onClick = vm::fightRaiders,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                vm.outpostRaid?.let { t ->
                    Pill(
                        "Raiders at ${t.name}", GlyphKind.Shield, Modifier.padding(horizontal = 16.dp).fillMaxWidth(), solid = false,
                        sub = "They want the outpost back. Optional. Or let them leave at midnight.", onClick = vm::defendOutpost,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                vm.suggestion?.let { g ->
                    val h = s.habits.first { it.id == g.habitId }
                    Pill(
                        "Ready for more: ${h.name}", GlyphKind.Up, Modifier.padding(horizontal = 16.dp).fillMaxWidth(), solid = false,
                        sub = "Three good weeks. Try a harder version?",
                    ) { overlays.growth = true }
                    Spacer(Modifier.height(8.dp))
                }
                if (Trader.here(s, vm.timeOfDay)) {
                    val left = Trader.embersLeft(s, vm.today)
                    Pill(
                        "The trader's cart", GlyphKind.Ember, Modifier.padding(horizontal = 16.dp).fillMaxWidth(), solid = false,
                        sub = if (left > 0) "$left embers for sale" else "by the Hearth while your window is open",
                    ) { overlays.trading = true }
                    Spacer(Modifier.height(8.dp))
                }
                // The scout report, so the owner can place towers and pick troops for who is coming.
                Text(
                    app.keepwell.core.Campaign.scoutLine(app.keepwell.core.Campaign.waves(app.keepwell.core.Village.hearth(s))) +
                        if (s.watch.wisp) " A wisp from the night watch joins you." else "",
                    style = MaterialTheme.typography.bodySmall, color = Glass.Muted,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 6.dp),
                )
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Build", GlyphKind.Hammer, Modifier.weight(1f), solid = false) { overlays.building = true }
                    val paid = s.defendedOn == vm.today
                    Pill(if (paid) "Defend again" else "Defend", GlyphKind.Shield, Modifier.weight(1f), solid = false, onClick = vm::defend)
                }
                Spacer(Modifier.height(10.dp))
                Stakes(vm, onEdit = { overlays.editing = it })
                Spacer(Modifier.height(10.dp))
                StartPill(vm, onAddTask = { overlays.editing = newTaskDraft(vm) })
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/** Shade over the top and bottom of a full-bleed scene, so text and glass stay readable on grass. */
@Composable
fun Scrims(top: androidx.compose.ui.unit.Dp = 200.dp, bottom: androidx.compose.ui.unit.Dp = 300.dp) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(top).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Glass.Deep.copy(alpha = 0.85f), Color.Transparent))))
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottom)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Glass.Deep.copy(alpha = 0.8f)))),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Header(vm: GameViewModel) {
    val s = vm.state
    val age = Village.hearth(s)
    var tools by androidx.compose.runtime.remember { mutableStateOf(false) }
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp)) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                Village.hearthTitle(age),
                style = MaterialTheme.typography.headlineMedium, color = Glass.Ink,
                // Debug builds hide shortcuts behind a long press on the title.
                modifier = Modifier.combinedClickable(onClick = {}, onLongClick = { if (vm.debug) tools = !tools }),
            )
            Spacer(Modifier.weight(1f))
            Text(dateLine(vm.today), style = MaterialTheme.typography.bodyMedium, color = Glass.Muted, modifier = Modifier.padding(bottom = 4.dp))
        }
        Spacer(Modifier.height(8.dp))
        ResourceBar(s.store, embers = s.habits.any { it.window != null })
        if (tools) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((label, act) in listOf("+ all" to vm::debugGrant, "+ day" to vm::debugAddDay, "Hearth 2" to { vm.debugJump(2) }, "Hearth 3" to { vm.debugJump(3) })) {
                    Box(
                        Modifier.weight(1f).height(36.dp).pane(RoundedCornerShape(18.dp)).clickable(onClick = act),
                        contentAlignment = Alignment.Center,
                    ) { Text(label, style = MaterialTheme.typography.labelMedium, color = Glass.Ink) }
                }
            }
        }
    }
}

fun dateLine(d: LocalDate) =
    "${d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())}"

/** A rounded action. [solid] is the screen's one primary action, in moss. */
@Composable
fun Pill(text: String, glyph: GlyphKind?, modifier: Modifier = Modifier, solid: Boolean = true, enabled: Boolean = true, sub: String? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Row(
        // Faded as a whole, fill included, so a disabled action does not look ready.
        modifier.heightIn(min = 52.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .then(if (solid) Modifier.clip(shape).background(Glass.Moss) else Modifier.pane(shape))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val fg = if (solid) Glass.OnMoss else Glass.Ink
        if (glyph != null) {
            Glyph(glyph, if (solid) fg else Glass.Moss, size = 20.dp)
            Spacer(Modifier.width(8.dp))
        }
        Column {
            Text(text, style = MaterialTheme.typography.titleMedium, color = fg, maxLines = 1)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.75f), maxLines = 1)
        }
    }
}

@Composable
private fun PlacementBar(vm: GameViewModel) {
    val p = vm.placing ?: return
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().pane(RoundedCornerShape(24.dp)).padding(18.dp)) {
        Text(if (p.moving != null) "Move the ${p.kind.label.lowercase()}" else "Place the ${p.kind.label.lowercase()}", style = MaterialTheme.typography.titleMedium, color = Glass.Ink)
        Text(
            if (vm.placeFits) "Tap the ground to move it. Drag to look around." else "Something is in the way. Tap a free spot.",
            style = MaterialTheme.typography.bodyMedium, color = if (vm.placeFits) Glass.Muted else Glass.Cap,
        )
        if (p.moving == null) {
            Spacer(Modifier.height(8.dp))
            CostLine(p.kind.levels[0].cost, vm.state.store)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Cancel", null, Modifier.weight(1f), solid = false) { vm.placing = null }
            Pill(if (p.moving != null) "Move here" else "Build here", GlyphKind.Check, Modifier.weight(1f), enabled = vm.placeFits, onClick = vm::confirmPlace)
        }
    }
}

@Composable
private fun WallBar(vm: GameViewModel) {
    val d = vm.wallDraft ?: return
    val s = vm.state
    val tiles = d.tiles
    val blocked = if (tiles.isEmpty()) null else Walls.blockedLine(s, tiles)
    val new = tiles.count { (x, z) -> Walls.at(s, x, z) == null }
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().pane(RoundedCornerShape(24.dp)).padding(18.dp)) {
        Text("Lay a wall", style = MaterialTheme.typography.titleMedium, color = Glass.Ink)
        Text(
            when {
                d.start == null -> "Tap where the wall starts."
                blocked != null -> blocked
                else -> "Tap where it ends. $new tiles, ${s.walls.size + new} of ${Walls.max(s)} allowed."
            },
            style = MaterialTheme.typography.bodyMedium, color = if (blocked != null) Glass.Cap else Glass.Muted,
        )
        if (new > 0) {
            Spacer(Modifier.height(8.dp))
            CostLine(Walls.cost(s, tiles), s.store)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Done", null, Modifier.weight(1f), solid = false) { vm.wallDraft = null }
            Pill("Build wall", GlyphKind.Check, Modifier.weight(1f), enabled = new > 0 && blocked == null, onClick = vm::confirmWalls)
        }
    }
}

/** The card for a tile of wall: its level, upgrading it or its whole row, and taking it down. */
@Composable
fun ColumnScope.WallCard(vm: GameViewModel, x: Int, z: Int, onClose: () -> Unit) {
    val s = vm.state
    val w = Walls.at(s, x, z) ?: return
    val spec = Walls.LEVELS[w.level - 1]
    Text(spec.label, style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
    Text("Level ${w.level} · ${spec.hp} hit points", style = MaterialTheme.typography.titleSmall, color = Glass.Moss)
    Spacer(Modifier.height(6.dp))
    Text("Raiders walk round a wall when the way round is short and break through when it is not.", style = MaterialTheme.typography.bodyMedium, color = Glass.Muted)
    Spacer(Modifier.height(16.dp))
    val row = Walls.row(s, x, z)
    if (w.level < Walls.LEVELS.size) {
        val next = Walls.LEVELS[w.level]
        Text("Next: ${next.label.lowercase()}, ${next.hp} hit points", style = MaterialTheme.typography.titleSmall, color = Glass.Ink)
        Spacer(Modifier.height(6.dp))
        CostLine(next.cost, s.store)
        Walls.blockedUpgrade(s, listOf(w))?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = Glass.Label)
        }
        Spacer(Modifier.height(14.dp))
        val ok = Walls.blockedUpgrade(s, listOf(w)) == null
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Upgrade", GlyphKind.Up, Modifier.weight(1f), enabled = ok && s.store.covers(next.cost)) { vm.upgradeWalls(listOf(w)) }
            if (row.size > 1) {
                val cost = Walls.upgradeCost(row)
                Pill("Row of ${row.size}", GlyphKind.Up, Modifier.weight(1f), enabled = ok && s.store.covers(cost), sub = cost.describe()) { vm.upgradeWalls(row) }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    Pill("Take down", null, Modifier.fillMaxWidth(), solid = false, sub = "Nothing is paid back") { vm.removeWall(x, z); onClose() }
}

/** The list of everything that can be built, with what each costs and why it may not be possible yet. */
@Composable
fun BuildSheet(vm: GameViewModel, onClose: () -> Unit) {
    val s = vm.state
    Text("Build", style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
    Text("Work comes from focus sessions and finished steps. Everything else comes from habits, your buildings and war.", style = MaterialTheme.typography.bodyMedium, color = Glass.Muted)
    Spacer(Modifier.height(6.dp))
    Text(
        "${Village.buildersFree(s)} of ${Village.builders(s)} builders free. They work ${Village.FOCUS_BUILD_SPEED}× faster while you focus.",
        style = MaterialTheme.typography.bodyMedium, color = Glass.Ink,
    )
    Spacer(Modifier.height(12.dp))
    Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
        WallRow(vm, onClose)
        val kinds = Kind.entries.filter { it != Kind.Hall }.sortedBy { if (Village.blockedBuild(s, it) == null) 0 else 1 }
        for (k in kinds) {
            val blocked = Village.blockedBuild(s, k)
            val cost = k.levels[0].cost
            val affordable = s.store.covers(cost)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClickLabel = "Build ${k.label}") { onClose(); vm.beginBuild(k) }
                    .padding(vertical = 12.dp, horizontal = 6.dp)
                    .alpha(if (blocked == null) 1f else 0.55f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(k.label, style = MaterialTheme.typography.titleMedium, color = Glass.Ink)
                        Spacer(Modifier.width(8.dp))
                        Text("${Village.count(s, k)} of ${Village.maxCount(s, k)}", style = MaterialTheme.typography.bodySmall, color = Glass.Muted)
                    }
                    Text(blocked ?: k.blurb, style = MaterialTheme.typography.bodySmall, color = if (blocked != null) Glass.Label else Glass.Muted)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CostLine(cost, s.store)
                        Spacer(Modifier.width(10.dp))
                        Text(buildTime(k.levels[0].minutes), style = MaterialTheme.typography.labelSmall, color = Glass.Muted)
                    }
                }
                if (blocked == null && affordable) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(Glass.Moss), contentAlignment = Alignment.Center) {
                        Glyph(GlyphKind.Plus, Glass.OnMoss, size = 18.dp)
                    }
                }
            }
        }
    }
}

/** The wall entry of the build list: walls need no builders and go up at once. */
@Composable
private fun WallRow(vm: GameViewModel, onClose: () -> Unit) {
    val s = vm.state
    val full = s.walls.size >= Walls.max(s)
    val cost = Walls.LEVELS[0].cost
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClickLabel = "Lay wall") { onClose(); vm.beginWalls() }
            .padding(vertical = 12.dp, horizontal = 6.dp)
            .alpha(if (full) 0.55f else 1f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Wall", style = MaterialTheme.typography.titleMedium, color = Glass.Ink)
                Spacer(Modifier.width(8.dp))
                Text("${s.walls.size} of ${Walls.max(s)}", style = MaterialTheme.typography.bodySmall, color = Glass.Muted)
            }
            Text(
                if (full) "More at the next Hearth level" else "Lay a line of wall, a tile at a time. No builders needed.",
                style = MaterialTheme.typography.bodySmall, color = if (full) Glass.Label else Glass.Muted,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CostLine(cost, s.store)
                Spacer(Modifier.width(6.dp))
                Text("a tile", style = MaterialTheme.typography.labelSmall, color = Glass.Muted)
            }
        }
        if (!full && s.store.covers(cost)) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(Glass.Moss), contentAlignment = Alignment.Center) {
                Glyph(GlyphKind.Plus, Glass.OnMoss, size = 18.dp)
            }
        }
    }
}

/** The card for one building: what it does now, what the next level costs, and moving it. */
@Composable
fun ColumnScope.BuildingCard(vm: GameViewModel, b: Building, onClose: () -> Unit) {
    val s = vm.state
    Text(b.kind.label, style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
    Text(
        if (b.kind == Kind.Hall) "Level ${b.level} · ${Village.hearthName(b.level)}" else "Level ${b.level}",
        style = MaterialTheme.typography.titleSmall, color = Glass.Moss,
    )
    Spacer(Modifier.height(6.dp))
    Text(b.kind.blurb, style = MaterialTheme.typography.bodyMedium, color = Glass.Muted)
    effect(s, b)?.let {
        Spacer(Modifier.height(10.dp))
        Text(it, style = MaterialTheme.typography.bodyMedium, color = Glass.Ink)
    }
    Spacer(Modifier.height(16.dp))
    val site = s.sites.firstOrNull { it.upgrade && it.id == b.id }
    val blocked = Village.blockedUpgrade(s, b)
    if (site != null) {
        Text(
            if (b.kind == Kind.Hall) "Building level ${site.level} · ${Village.hearthName(site.level)}" else "Building level ${site.level}",
            style = MaterialTheme.typography.titleSmall, color = Glass.Ink,
        )
        Spacer(Modifier.height(8.dp))
        Progress(vm, site)
        Spacer(Modifier.height(14.dp))
    } else if (b.level < b.kind.levels.size) {
        val next = b.kind.levels[b.level]
        Text(
            if (b.kind == Kind.Hall) "Level ${b.level + 1} · ${Village.hearthName(b.level + 1)}" else "Level ${b.level + 1}",
            style = MaterialTheme.typography.titleSmall, color = Glass.Ink,
        )
        nextEffect(b)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Glass.Muted) }
        Spacer(Modifier.height(6.dp))
        val goal = Goals.goalOf(b.kind)
        // A goal building without a timed habit levels by days kept, so it has no price to show.
        if (goal == null || Goals.timed(s, goal)) Row(verticalAlignment = Alignment.CenterVertically) {
            CostLine(next.cost, s.store)
            Spacer(Modifier.width(10.dp))
            Text(buildTime(next.minutes), style = MaterialTheme.typography.labelSmall, color = Glass.Muted)
        }
        if (blocked != null) {
            Spacer(Modifier.height(6.dp))
            Text(blocked, style = MaterialTheme.typography.bodySmall, color = Glass.Label)
        }
        Spacer(Modifier.height(14.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill("Move", GlyphKind.Move, Modifier.weight(1f), solid = false) { vm.beginMove(b.id) }
        if (b.level < b.kind.levels.size && site == null && Goals.goalOf(b.kind)?.let { Goals.timed(s, it) } != false) {
            val ok = blocked == null && s.store.covers(b.kind.levels[b.level].cost)
            Pill("Upgrade", GlyphKind.Up, Modifier.weight(1f), enabled = ok) { vm.upgrade(b.id); onClose() }
        }
    }
}

/** The card for a building that is not finished yet. */
@Composable
fun ColumnScope.SiteCard(vm: GameViewModel, c: Construction, onFocus: () -> Unit) {
    Text(c.kind.label, style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
    Text("Being built", style = MaterialTheme.typography.titleSmall, color = Glass.Moss)
    Spacer(Modifier.height(6.dp))
    Text(c.kind.blurb, style = MaterialTheme.typography.bodyMedium, color = Glass.Muted)
    Spacer(Modifier.height(14.dp))
    Progress(vm, c)
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill("Move", GlyphKind.Move, Modifier.weight(1f), solid = false) { vm.beginMove(c.id) }
        if (vm.state.focus == null) Pill("Focus", GlyphKind.Focus, Modifier.weight(1f), onClick = onFocus)
    }
}

/** A wide bar and the time left, now and if the owner focuses. */
@Composable
private fun Progress(vm: GameViewModel, c: Construction) {
    val focusing = vm.state.focus != null
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = 0.4f))) {
        Box(Modifier.fillMaxWidth(c.progress).height(8.dp).background(Glass.Moss))
    }
    Spacer(Modifier.height(8.dp))
    Text(
        if (focusing) "${shortTime(Actions.timeLeft(vm.state, c, true))} left while your session runs"
        else "${shortTime(Actions.timeLeft(vm.state, c, false))} left, or ${shortTime(Actions.timeLeft(vm.state, c, true))} if you focus the whole time",
        style = MaterialTheme.typography.bodyMedium, color = Glass.Ink,
    )
    Text(
        "Builders work ${Village.FOCUS_BUILD_SPEED}× faster during a focus session.",
        style = MaterialTheme.typography.bodySmall, color = Glass.Muted,
    )
}

/** "Builds in 45 min". */
private fun buildTime(minutes: Int) = if (minutes <= 0) "Ready at once" else "Builds in ${shortTime(minutes * 60_000L)}"

private fun effect(s: GameState, b: Building): String? {
    val l = b.spec
    goalEffect(s, b)?.let { return it }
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

/** What a goal building does now and how it grows. */
private fun goalEffect(s: GameState, b: Building): String? {
    val g = Goals.goalOf(b.kind) ?: return null
    val now = when (g) {
        Goal.Sleep -> "Builders work ${Goals.BELL_SPEED[b.level - 1]}× as fast for an hour after it rings."
        Goal.Exercise -> "Your troops have ${percent(Goals.TOUGHNESS[b.level - 1] - 1f)} more health."
        Goal.Study -> "Copies ${b.spec.yields.lore} lore on every day you show up."
        Goal.Other -> "Everything the village yields grows by ${percent(Goals.BOOST[b.level - 1])}."
    }
    val grows = when {
        g !in Goals.live(s) -> "No habit has this goal now, so it stays as it is."
        Goals.timed(s, g) -> "A timed habit serves it, so it grows with embers from the trader."
        else -> "${Goals.days(s, g)} days kept."
    }
    return "$now $grows"
}

private fun percent(f: Float) = "${(f * 100 + 0.5f).toInt()}%"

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

/** The trader's cart: embers for an owner who kept a timed habit in its window, and one offer a day. */
@Composable
fun TraderSheet(vm: GameViewModel) {
    val s = vm.state
    val day = vm.today
    val at = vm.timeOfDay
    Text("The trader's cart", style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
    Text(
        "He comes while a timed habit's window is open and sells what no one else has.",
        style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
    )
    Spacer(Modifier.height(16.dp))
    val left = Trader.embersLeft(s, day)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Glyph(GlyphKind.Ember, Res.Embers.colour, size = 22.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text("Embers", style = MaterialTheme.typography.titleMedium, color = Glass.Ink)
            Text(
                Trader.blockedEmbers(s, day, at) ?: "$left left today. Embers raise goal buildings.",
                style = MaterialTheme.typography.bodySmall, color = Glass.Muted,
            )
        }
    }
    // One row per price, so the owner pays in food or in work.
    for (price in Trader.EMBER_PRICES) {
        Spacer(Modifier.height(10.dp))
        val can = Trader.blockedEmbers(s, day, at, price) == null
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CostLine(price, s.store)
            Pill("Buy 1", GlyphKind.Plus, Modifier.weight(1f), solid = false, enabled = can) { vm.buyEmbers(1, price) }
            Pill("Buy all", GlyphKind.Plus, Modifier.weight(1f), enabled = can && left > 1) { vm.buyEmbers(left, price) }
        }
    }
    Spacer(Modifier.height(20.dp))
    val o = Trader.offer(day)
    val blocked = Trader.blockedOffer(s, day, at)
    Text("Today only", style = MaterialTheme.typography.titleSmall, color = Glass.Muted)
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(o.label, style = MaterialTheme.typography.titleMedium, color = Glass.Ink)
            Text(blocked ?: o.blurb, style = MaterialTheme.typography.bodySmall, color = if (blocked != null) Glass.Label else Glass.Muted)
            Spacer(Modifier.height(4.dp))
            CostLine(o.cost, s.store)
        }
        Pill("Buy", GlyphKind.Check, solid = false, enabled = blocked == null, onClick = vm::buyOffer)
    }
}

/** The harder version the game suggests: yes pays embers and lets the goal building grow; no costs nothing. */
@Composable
fun GrowthSheet(vm: GameViewModel, onEdit: (Draft) -> Unit, onClose: () -> Unit) {
    val g = vm.suggestion ?: return
    val h = vm.state.habits.firstOrNull { it.id == g.habitId } ?: return
    Text("Ready for more?", style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
    Text(
        "You kept ${h.name} for three good weeks. A harder version keeps it worth doing.",
        style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
    )
    Spacer(Modifier.height(16.dp))
    Text(g.text, style = MaterialTheme.typography.titleMedium, color = Glass.Ink)
    val goal = h.goal
    Text(
        "+${Growth.EMBERS} embers" + if (goal != null) ", and the ${goal.kind.label.lowercase()} can grow a level higher." else ".",
        style = MaterialTheme.typography.bodySmall, color = Glass.Muted,
    )
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill("Not now", null, Modifier.weight(1f), solid = false) { vm.declineGrowth(); onClose() }
        Pill(if (g.next != null) "Yes" else "Write it", GlyphKind.Up, Modifier.weight(1f)) {
            onClose()
            val next = g.next
            if (next != null) vm.acceptGrowth(next)
            else { vm.growing = h.id; onEdit(Draft.HabitDraft(h, isNew = false)) }
        }
    }
}
