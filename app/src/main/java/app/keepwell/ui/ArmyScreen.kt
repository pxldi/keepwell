package app.keepwell.ui

import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwRadius
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.LocalFlights
import app.keepwell.core.aOrAn
import app.keepwell.core.Stock
import app.keepwell.core.Spells
import app.keepwell.core.Spell
import app.keepwell.core.Keeper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.keepwell.audio.Audio
import app.keepwell.audio.Sfx
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.keepwell.core.Actions
import app.keepwell.core.GameState
import app.keepwell.core.IsoView
import app.keepwell.core.Kind
import app.keepwell.core.Models
import app.keepwell.core.Res
import app.keepwell.core.Troop
import app.keepwell.core.Training
import app.keepwell.core.Village
import app.keepwell.stage.Actor
import app.keepwell.stage.Item
import app.keepwell.stage.Poses
import app.keepwell.stage.Scene
import app.keepwell.ui.kit.coachTarget
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwFill
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.LabeledProgressBar
import app.keepwell.ui.kit.LockBadge
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.SheetTab
import app.keepwell.ui.kit.SheetTabs
import app.keepwell.ui.kit.StepButton
import app.keepwell.ui.kit.kwFrame
import app.keepwell.ui.kit.rememberKwHaptics

/**
 * The army on parade: every troop in camp stands in ranks. Below, a sheet trains each troop and,
 * with a forge, raises its level.
 */
@Composable
fun ArmyScreen(vm: GameUi, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        World(see = true) {
            val tall = 420.dp
            Box(Modifier.fillMaxWidth().height(tall)) { Parade(vm.state) }
            // The parade ground fades into the backdrop at the bottom, so it has no hard edge.
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawRect(Backdrop)
                        drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.55f to Color.Transparent, 1f to Color.Black, startY = 0f, endY = tall.toPx()), blendMode = BlendMode.DstIn)
                    },
            )
        }
        Mist(bottom = 0.dp)
        ArmyHud(vm, onClose = onClose)
    }
}

/** The storage bars and the army sheet, without the parade. */
@Composable
fun ArmyHud(vm: GameUi, startTab: Int = 0, onClose: () -> Unit) {
    var tab by remember { mutableIntStateOf(startTab) }
    val s = vm.state
    // The army's sheet comes with the screen, so it rustles open with it; its close button rustles it shut.
    LaunchedEffect(Unit) { Audio.play(Sfx.SheetOpen) }
    Box(Modifier.fillMaxSize()) {
        StoreBars(s, (when (tab) { 0 -> BarsOn.Troops; 1 -> BarsOn.Forge; else -> BarsOn.Shrine }).bars(s), Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 10.dp, end = 12.dp), onSeen = vm::seeResource)
        Box(Modifier.align(Alignment.BottomCenter)) {
            SheetBody(
                onClose, "Army",
                bottomBar = {
                    SheetTabs(
                        listOf(
                            SheetTab("Troops", "${Village.used(s)}/${Village.space(s)}"),
                            SheetTab("Forge", Village.level(s, Kind.Forge).let { if (it == 0) "Not built" else "Level $it" }),
                            SheetTab("Shrine", "${Spells.held(s) + Training.queuedSpells(s)}/${Spells.capacity(s)} spells"),
                        ),
                        tab, { tab = it },
                    )
                },
            ) {
                TabSwap(tab) {
                    when (it) {
                        0 -> Troops(vm)
                        1 -> Forge(vm)
                        else -> Shrine(vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Troops(vm: GameUi) {
    val s = vm.state
    val queued = Training.queuedSpace(s)
    Spacer(Modifier.height(12.dp))
    LabeledProgressBar(
        Village.used(s).toFloat() / Village.space(s).coerceAtLeast(1),
        "${Village.used(s)} of ${Village.space(s)} in the camps" + if (queued > 0) " · $queued training" else "", fill = KwFill.Work, height = 24.dp,
    )
    // Said once here, not on every troop it stops.
    Training.roomNote(s)?.let { Needs(it, Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp)) }
    Spacer(Modifier.height(6.dp))
    KeeperRow(vm)
    for (k in Training.TROOP_KINDS) {
        Spacer(Modifier.height(4.dp))
        QueueHeader(s, k)
        Spacer(Modifier.height(4.dp))
        for (t in Troop.entries.filter { it.building == k }) {
            TroopRow(vm, t)
            Spacer(Modifier.height(6.dp))
        }
    }
    Note(
        "Each building trains one troop at a time, and all of them train at once. Every habit you keep takes ${Training.HABIT_MS / 60_000} minutes off each queue, " +
            "and they train ${Training.FOCUS_SPEED} times faster while you focus. Troops you send into an attack are spent, win or lose.",
        Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp), small = true,
    )
}

/** A training building's name and level, and its queue: how many wait and when the last is done. */
@Composable
private fun QueueHeader(s: GameState, k: Kind) {
    val level = Village.level(s, k)
    val q = Training.queue(s, k)
    SectionLabel(if (level == 0) k.label else "${k.label} · level $level")
    if (level == 0) {
        val opens = k.counts.indexOfFirst { it > 0 } + 1
        Note(
            if (Village.hearth(s) < opens) "Opens at ${Village.hearthTitle(opens)}." else "Build ${aOrAn(k.label.lowercase())} to train these.",
            Modifier.padding(horizontal = 4.dp), small = true,
        )
        return
    }
    if (q.isEmpty) {
        Note("Nothing in training.", Modifier.padding(horizontal = 4.dp), small = true)
        return
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((i, t) in q.troops.take(8).withIndex()) Portrait(t, if (i == 0) 36.dp else 28.dp)
        if (q.size > 8) BasicText("+${q.size - 8}", style = Kw.type.bodySmall.copy(color = KwColors.InkSoft))
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            BasicText("next in ${shortTime(q.left)}", style = Kw.type.bodySmall.copy(color = KwColors.Ink))
            BasicText("all in ${shortTime(Training.timeLeft(s, k))}", style = Kw.type.bodySmall.copy(color = KwColors.InkSoft))
        }
    }
}

/** "3 min", "1 h 20 min": a training time. */
private fun trainTime(seconds: Int): String = shortTime(seconds * 1000L)

/** A troop's portrait: its own icon on a parchment tile. */
@Composable
fun Portrait(t: Troop, size: androidx.compose.ui.unit.Dp = 56.dp, locked: Boolean = false) {
    Box(
        Modifier.size(size).alpha(if (locked) 0.6f else 1f)
            .kwFrame(Corners(KwRadius.Field), KwBrush.Well),
        contentAlignment = Alignment.Center,
    ) { KwIconImage(t.icon, size * 0.72f, dull = locked) }
}

@Composable
private fun TroopRow(vm: GameUi, t: Troop) {
    val s = vm.state
    val kw = rememberKwHaptics()
    val flights = LocalFlights.current
    val trainBlock = Actions.blockedTrain(s, t)
    val locked = Village.level(s, t.building) < t.level
    val queued = Training.queued(s, t)
    TapRow(null, faded = locked, vertical = 6.dp) {
        Portrait(t, locked = locked)
        Column(Modifier.weight(1f)) {
            // Level and health are on the Forge tab; here the role is what helps pick a troop.
            RowText(t.label.capitalised(), role(t).capitalised())
            if (locked) Needs(trainBlock ?: "", Modifier.padding(top = 2.dp))
            else Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                CostRow(t.cost, s.store, iconSize = 15.dp)
                BasicText(" · ${trainTime(t.seconds)} · ${t.space} space", style = Kw.type.bodySmall.copy(color = KwColors.InkSoft))
            }
            val saidAbove = Training.roomNote(s) != null && t.space > Training.freeSpace(s)
            if (!locked && trainBlock != null && !saidAbove) Needs(trainBlock, Modifier.padding(top = 2.dp))
        }
        if (locked) LockBadge(null, size = 30.dp)
        else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (queued > 0) StepButton(false, { flights?.refund(); vm.untrain(t) }, Modifier.semantics { role = Role.Button; contentDescription = "Take ${aOrAn(t.label)} off the queue" }, size = 26.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BasicText("${s.army[t] ?: 0}", style = Kw.type.titleLarge.copy(color = KwColors.Ink))
                if (queued > 0) BasicText("+$queued", style = Kw.type.bodySmall.copy(color = KwColors.InkSoft))
            }
            StepButton(true, { if (trainBlock == null) kw.light(); vm.train(t) }, Modifier.coachTarget("train:${t.name}").semantics { role = Role.Button; contentDescription = "Train ${aOrAn(t.label)}" }, dim = trainBlock != null)
        }
    }
}

/** The Keeper: his level comes from steady days, and his iron gear is tempered with war iron. */
@Composable
private fun KeeperRow(vm: GameUi) {
    val s = vm.state
    val kw = rememberKwHaptics()
    val awake = Keeper.awake(s)
    val level = Keeper.level(s)
    val nextCost = Keeper.nextGearCost(s)
    val temperBlock = Keeper.blockedTemper(s)
    TapRow(null, faded = !awake, vertical = 8.dp) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(56.dp).alpha(if (awake) 1f else 0.6f)
                        .kwFrame(Corners(KwRadius.Field), KwBrush.Well),
                    contentAlignment = Alignment.Center,
                ) { KwIconImage(KwIcon.Keeper, 40.dp, dull = !awake) }
                RowText(
                    if (awake) "The Keeper · level $level" else "The Keeper",
                    "Joins every attack and defence and rallies troops near him",
                    Modifier.weight(1f),
                )
            }
            val next = Keeper.toNext(s)
            if (!awake) Needs("Joins at ${Village.hearthTitle(Keeper.HEARTH)}", Modifier.padding(top = 6.dp))
            else Row(
                Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Note("${if (next == 1) "1 more full day" else "$next more full days"} to level ${level + 1}", small = true)
                    if (s.keeperGear > 0) Note("Iron gear rank ${s.keeperGear}" + if (nextCost == null) ", the highest" else "", small = true)
                    if (temperBlock != null && nextCost != null) Needs(temperBlock)
                }
                if (nextCost != null) KwButton(
                    "Upgrade",
                    { kw.firm(); vm.temperKeeper() },
                    enabled = temperBlock == null,
                    reason = temperBlock,
                    size = ButtonSize.Small,
                    tone = app.keepwell.ui.kit.ButtonTone.Sun,
                    costIcon = KwIcon.Iron,
                    cost = "${nextCost.iron}",
                )
            }
        }
    }
}

/** The ember shrine: brew spells with embers, each used once in an attack. Each takes its brew time. */
@Composable
private fun ColumnScope.Shrine(vm: GameUi) {
    val s = vm.state
    val kw = rememberKwHaptics()
    val flights = LocalFlights.current
    val shrine = Village.level(s, Kind.Shrine)
    val q = Training.queue(s, Kind.Shrine)
    SectionLabel(if (shrine == 0) "No ember shrine yet" else "Ember shrine level $shrine · holds ${Spells.capacity(s)}")
    if (shrine == 0) Note("Build an ember shrine to brew spells from embers.", Modifier.padding(horizontal = 4.dp))
    val full = Spells.fullNote(s)
    full?.let { Needs(it, Modifier.padding(horizontal = 4.dp)) }
    if (!q.isEmpty) Note(
        "Brewing ${q.size}: the next is ready in ${shortTime(q.left)}, all in ${shortTime(Training.timeLeft(s, Kind.Shrine))}.",
        Modifier.padding(horizontal = 4.dp), small = true,
    )
    Spacer(Modifier.height(4.dp))
    for (sp in Spell.entries) {
        val block = Spells.blocked(s, sp)
        val brewing = q.spells.count { it == sp }
        TapRow(null, faded = shrine < sp.shrine, vertical = 6.dp) {
            Medal(sp.icon, 48.dp)
            Column(Modifier.weight(1f)) {
                RowText("${sp.label} · ${s.spells[sp] ?: 0} ready" + if (brewing > 0) ", $brewing brewing" else "", sp.blurb)
                Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    CostRow(Stock(embers = sp.cost), s.store, iconSize = 15.dp)
                    BasicText(" · ${trainTime(sp.seconds)}", style = Kw.type.bodySmall.copy(color = KwColors.InkSoft))
                }
                // A spell the shrine is too low for still says so; a full shrine is said once above.
                if (block != null && (full == null || shrine < sp.shrine)) Needs(block, Modifier.padding(top = 2.dp))
            }
            if (brewing > 0) StepButton(false, { flights?.refund(); vm.unbrew(sp) }, Modifier.semantics { role = Role.Button; contentDescription = "Stop brewing ${aOrAn(sp.label.lowercase())}" }, size = 26.dp)
            KwButton("Brew", { kw.light(); vm.brew(sp) }, enabled = block == null, reason = block, size = ButtonSize.Small, tone = app.keepwell.ui.kit.ButtonTone.Sun)
        }
        Spacer(Modifier.height(6.dp))
    }
    Note("Pick a spell in an attack, then tap the field. Spells cast are used up, win or lose.", Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp), small = true)
}

@Composable
private fun ColumnScope.Forge(vm: GameUi) {
    val s = vm.state
    val kw = rememberKwHaptics()
    val forge = Village.level(s, Kind.Forge)
    SectionLabel(if (forge == 0) "No forge yet" else "Forge level $forge")
    if (forge == 0) Note("Build a forge to research troop levels.", Modifier.padding(horizontal = 4.dp))
    Spacer(Modifier.height(4.dp))
    for (t in Troop.entries) {
        val level = Village.troopLevel(s, t)
        TapRow(null, vertical = 6.dp) {
            Portrait(t, 48.dp)
            Column(Modifier.weight(1f)) {
                RowText(t.label.capitalised(), "Level $level · ${troopStats(t, level)}")
                val gate = if (level >= Village.LEVEL_MULT.size) null else Village.researchGate(s, t, level)
                if (level < Village.LEVEL_MULT.size) {
                    Note(troopGain(t, level), Modifier.padding(top = 2.dp), color = KwColors.InkSoft, small = true)
                }
                when {
                    level >= Village.LEVEL_MULT.size -> Note("Highest level reached", small = true)
                    gate != null -> Needs(gate)
                    else -> CostRow(Village.research(s, t, level), s.store, Modifier.padding(top = 2.dp), iconSize = 15.dp)
                }
            }
            if (level < Village.LEVEL_MULT.size) {
                val why = Village.researchGate(s, t, level) ?: shortfall(s.store, Village.research(s, t, level))
                KwButton("Research", { kw.firm(); vm.research(t) }, enabled = why == null, reason = why, size = ButtonSize.Small, tone = app.keepwell.ui.kit.ButtonTone.Sun)
            }
        }
        Spacer(Modifier.height(6.dp))
    }
    Note(
        "Research gives a troop one more level; the + line under it says what that level adds. It needs no builder and no time.",
        Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp), small = true,
    )
}

@Composable
private fun Parade(s: GameState) {
    // The ranks stand around (8, 8); the camera looks at them from the near corner.
    val cam = remember { IsoCam(IsoView(targetX = 8f, targetZ = 8.0f, halfHeight = 3.7f), 2f, 6f, 4f..12f) }
    val spots = paradeSpots(s)
    val scene = remember(spots.map { it.troop }) {
        Scene(
            items = listOf(Item("field", listOf(0f, 0f, 0f), m = "field")),
            actors = spots.mapIndexed { i, p -> Actor(i, Models.unit(p.troop.unit)) },
        )
    }
    IsoStage(cam, scene, onFrame = { nanos, poses ->
        val t = nanos / 1e9f
        // Ranks face the camera and stand at ease, each out of step with the next.
        spots.forEachIndexed { i, p -> poses.add(i, p.x, 0f, p.z, 45f, clip = Poses.IDLE, time = t + i * 0.61f) }
    })
}

private class Spot(val troop: Troop, val x: Float, val z: Float)

/**
 * One rank per troop, front to back, centred on the screen's horizontal. Screen-right in this view
 * is world (+x, -z) and away from the camera is (-x, -z). At most 8 to a rank.
 */
private fun paradeSpots(s: GameState): List<Spot> {
    val out = mutableListOf<Spot>()
    var rank = 0
    for (t in Troop.entries) {
        val n = Village.ready(s, t).coerceAtMost(8)
        if (n == 0) continue
        for (j in 0 until n) {
            val along = (j - (n - 1) / 2f) * 0.8f
            val back = rank * 1.1f - 0.6f
            out += Spot(t, 8f + along * 0.707f - back * 0.707f, 8f - along * 0.707f - back * 0.707f)
        }
        rank++
    }
    return out
}

private fun mult(level: Int) = Village.LEVEL_MULT[(level - 1).coerceIn(0, Village.LEVEL_MULT.lastIndex)]

/** What troop [t] has at [level], rounded as the battle rounds it: its health. */
internal fun troopStats(t: Troop, level: Int): String = "${(t.unit.hp * mult(level)).toInt()} health"

/** What the forge's next level adds to troop [t] at [level]: health, and damage or mending. */
internal fun troopGain(t: Troop, level: Int): String {
    val u = t.unit
    fun gain(base: Int) = (base * mult(level + 1)).toInt() - (base * mult(level)).toInt()
    return "+${gain(u.hp)} health, " + if (u.heals > 0) "heals +${gain(u.heals)}" else "+${gain(u.damage)} damage"
}

private fun role(t: Troop) = when (t) {
    Troop.Warden -> "fights up close"
    Troop.Archer -> "shoots from range"
    Troop.Shield -> "draws the towers' fire"
    Troop.Slinger -> "long range, hits fliers twice as hard"
    Troop.Rider -> "fast, goes for towers"
    Troop.Wisp -> "flies, heals troops near it"
    Troop.Ram -> "goes for walls first and breaks them fast"
}
