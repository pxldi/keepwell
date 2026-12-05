package app.keepwell.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.keepwell.core.Campaign
import app.keepwell.core.GameState
import app.keepwell.core.Gates
import app.keepwell.core.Outposts
import app.keepwell.core.describe
import app.keepwell.core.Target
import app.keepwell.core.Troop
import app.keepwell.core.Village
import app.keepwell.ui.kit.coachTarget
import app.keepwell.ui.kit.BackButton
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.KwShadow
import app.keepwell.ui.kit.KwTextShadow
import app.keepwell.ui.kit.PlaceMarker
import app.keepwell.ui.kit.PlaceState
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.StarRating
import app.keepwell.ui.kit.BoxShadow
import app.keepwell.ui.kit.kwFrame
import app.keepwell.ui.kit.rowCard
import kotlin.math.roundToInt

/** The campaign's region. The game has one so far. */
/** The name of campaign [map], as the map's title and the Battle sheet show it. */
fun mapName(map: Int) = Campaign.CAMPAIGNS[map] ?: "Campaign $map"

/**
 * The map of the lands around the village, drawn by Godot (CampaignScene). Places not yet open sit
 * under cloud. Tapping a place or its plaque shows what holds it.
 */
@Composable
fun CampaignScreen(vm: GameUi, onBack: () -> Unit, onArmy: () -> Unit) {
    val s = vm.state
    // Taking a place moves the selection on to the next goal.
    var picked by remember(s.taken) { mutableStateOf(nextGoal(s)?.id ?: Campaign.TARGETS.first().id) }
    val target = Campaign.target(picked)?.takeIf { Campaign.open(s, it) } ?: nextGoal(s) ?: Campaign.TARGETS.first()
    // The map shown is the picked place's campaign; the header switches between opened campaigns.
    val map = target.campaign
    val places = Campaign.of(map)

    Box(Modifier.fillMaxSize()) {
        CampaignScene(s, map, target.id, { picked = it }) { at -> Plaques(s, places, at) { picked = it } }
        CampaignChrome(vm, target, onBack, onArmy) { picked = it }
    }
}

/** The title bar and the place card, over whatever map is drawn below. */
@Composable
fun CampaignChrome(vm: GameUi, target: Target, onBack: () -> Unit, onArmy: () -> Unit, onPick: (String) -> Unit = {}) {
    val s = vm.state
    val map = target.campaign
    val places = Campaign.of(map)
    Box(Modifier.fillMaxSize()) {
        Mist(top = 170.dp, bottom = 0.dp)
        Box(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 12.dp, start = 16.dp, end = 16.dp)) {
            BackButton(onBack, Modifier.align(Alignment.TopStart).padding(top = 8.dp))
            // Kept clear of the back button; the star count sits under the title line, so a long map name fits.
            Column(Modifier.align(Alignment.TopCenter).padding(horizontal = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                BasicText(
                    mapName(map), style = Kw.type.display.copy(fontSize = Kw.type.display.fontSize * 0.66f, color = Color(0xFFFFF3D6), shadow = KwTextShadow.Embossed),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val takenCount = places.count { Campaign.taken(s, it) }
                // Godot's cloud is white where this line sits, so it gets the dark panel the star count has.
                BasicText(
                    "Campaign $map · $takenCount ${if (takenCount == 1) "place" else "places"} taken",
                    Modifier.padding(top = 2.dp)
                        .kwFrame(Corners(12.dp), KwBrush.vertical(KwColors.GlassDeep, KwColors.GlassDeep), rings = listOf(Ring(1.5.dp, KwColors.GlassRingStrong)))
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    style = Kw.type.label.copy(color = Color(0xFFE3CFA5), shadow = KwTextShadow.OnDark),
                )
                // Once a second map opens, a line under the title crosses to the other one.
                val other = Campaign.CAMPAIGNS.keys.firstOrNull { it != map && Campaign.opened(s, it) }
                if (other != null) {
                    BasicText(
                        "To ${mapName(other)} ›",
                        Modifier.padding(top = 6.dp).clickable(role = Role.Button) { onPick((nextGoal(s, other) ?: Campaign.of(other).first()).id) }
                            .kwFrame(Corners(12.dp), KwBrush.vertical(KwColors.GlassDeep, KwColors.GlassDeep), rings = listOf(Ring(1.5.dp, KwColors.GlassRingStrong)))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        style = Kw.type.titleSmall.copy(color = KwColors.GoldHi),
                    )
                }
            }
            val stars = places.sumOf { s.stars[it.id] ?: 0 }
            Row(
                Modifier.align(Alignment.TopEnd).padding(top = 64.dp)
                    .kwFrame(Corners(14.dp), KwBrush.vertical(KwColors.GlassDeep, KwColors.GlassDeep), rings = listOf(Ring(1.5.dp, KwColors.GlassRingStrong)))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                KwIconImage(KwIcon.Star, 20.dp)
                BasicText("$stars/${places.size * 3}", style = Kw.type.number.copy(color = KwColors.LightCream))
            }
        }
        PlaceCard(vm, target, onArmy, Modifier.align(Alignment.BottomCenter))
    }
}

/** The target to suggest first: the first open one not yet taken, on campaign [map] or on any. */
fun nextGoal(s: GameState, map: Int? = null): Target? {
    val ts = if (map == null) Campaign.TARGETS else Campaign.of(map)
    return ts.firstOrNull { Campaign.open(s, it) && !Campaign.taken(s, it) && !it.repeatable }
        ?: ts.firstOrNull { it.repeatable && Campaign.open(s, it) }
}

/** The card for the picked place: what holds it, what it pays, and the attack. */
@Composable
private fun PlaceCard(vm: GameUi, t: Target, onArmy: () -> Unit, modifier: Modifier) {
    val s = vm.state
    val taken = Campaign.taken(s, t)
    val stars = s.stars[t.id] ?: 0
    val next = nextGoal(s)?.id == t.id
    Column(
        modifier.fillMaxWidth()
            .kwFrame(Corners.top(20.dp), KwBrush.Parchment, rings = KwShadow.SheetRings, shadows = listOf(BoxShadow(y = (-10).dp, blur = 30.dp, color = Color.Black.copy(alpha = 0.45f))))
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.size(72.dp).kwFrame(Corners.Circle, KwBrush.disc(KwColors.BrassHi, KwColors.Brass, KwColors.BrassLo), rings = listOf(Ring(3.dp, KwColors.Bronze), Ring(4.5.dp, KwColors.Outline))),
                contentAlignment = Alignment.Center,
            ) { KwIconImage(KwIcon.Campaign, 48.dp) }
            Column(Modifier.weight(1f)) {
                BasicText(t.name, style = Kw.type.displaySmall.copy(fontFamily = Kw.type.title.fontFamily, fontSize = Kw.type.displaySmall.fontSize * 0.8f, color = KwColors.Ink))
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (next) Chip(if (t.repeatable && stars > 0) "Again" else "Next")
                    if (taken) Chip("Yours", crimson = false)
                    StarRating(stars, size = 20.dp)
                }
            }
        }
        BasicText(t.blurb, Modifier.padding(top = 8.dp), style = Kw.type.bodyLarge.copy(fontStyle = FontStyle.Italic, color = KwColors.InkSoft))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val pays = if (t.repeatable && stars > 0) t.again else t.spoils
            PayBox(if (taken) "Taken" else "Spoils", Modifier.weight(1f)) {
                if (taken) Note(if (t.id in s.outposts) "Yours, built up as an outpost. Double tribute." else "Yours.", color = KwColors.InkSoft) else CostRow(pays, null, iconSize = 20.dp)
            }
            if (!t.tribute.isEmpty) PayBox(if (taken) "Each day" else "Then each day", Modifier.weight(1f)) { CostRow(t.tribute, null, iconSize = 20.dp) }
        }
        Row(Modifier.padding(top = 10.dp, start = 4.dp), verticalAlignment = Alignment.Top) {
            RowText("Held by", defenders(t), Modifier.weight(1f), titleColor = KwColors.Label)
            Column(horizontalAlignment = Alignment.End) {
                BasicText("Level", style = Kw.type.label.copy(color = KwColors.Label))
                BasicText("${t.age}", style = Kw.type.title.copy(color = KwColors.Ink))
            }
        }
        if (t.advice.isNotEmpty() && !taken) Note("Scouts: ${t.advice}", Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp), small = true, color = KwColors.InkSoft)
        ArmyLine(vm, onArmy, Modifier.padding(top = 8.dp))
        if (taken && !t.tribute.isEmpty && Village.hearth(s) >= Outposts.HEARTH) {
            if (vm.outpostRaid == t) {
                ActButton("Drive off the raiders", { vm.defendOutpost() }, Modifier.padding(top = 12.dp).fillMaxWidth(), icon = KwIcon.Battle)
                Note("Optional. Drive them off for iron, or let them leave at midnight.", Modifier.padding(top = 6.dp).fillMaxWidth(), color = KwColors.InkMuted)
            } else if (t.id !in s.outposts) {
                val why = Outposts.blocked(s, t)
                ActButton(
                    "Build up an outpost", { vm.buildOutpost(t.id) }, Modifier.padding(top = 12.dp).fillMaxWidth(),
                    tone = ButtonTone.Blue, enabled = why == null, icon = KwIcon.Build,
                )
                Note(why ?: "Doubles its tribute. Costs ${Outposts.cost(t).describe()}", Modifier.padding(top = 6.dp).fillMaxWidth(), color = KwColors.InkMuted)
            }
        }
        if (!taken) {
            Spacer(Modifier.height(12.dp))
            val ready = Troop.entries.sumOf { Village.ready(s, it) }
            val gate = Gates.blocked(s, t, vm.today)
            ActButton(
                if (ready == 0) "Nobody is ready" else if (gate != null) "Not yet" else "Attack", { vm.attack(t) }, Modifier.fillMaxWidth().coachTarget("attack"),
                enabled = ready > 0 && gate == null, size = ButtonSize.Large, icon = KwIcon.Battle,
            )
            (gate ?: if (ready == 0) "Train troops in the army first." else null)?.let { Note(it, Modifier.padding(top = 6.dp).fillMaxWidth(), color = KwColors.InkMuted) }
        }
    }
}

@Composable
private fun PayBox(label: String, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.rowCard().padding(horizontal = 12.dp, vertical = 8.dp)) {
        BasicText(label, style = Kw.type.label.copy(color = KwColors.Label))
        Spacer(Modifier.height(4.dp))
        content()
    }
}

/** A small enamel tag, such as Next on the place to take next. */
@Composable
fun Chip(text: String, crimson: Boolean = true) {
    BasicText(
        text,
        Modifier.kwFrame(
            Corners(8.dp),
            if (crimson) KwBrush.vertical(Color(0xFFC9473E), Color(0xFF7A1C1E)) else KwBrush.vertical(Color(0xFFA7D65A), Color(0xFF5B8D23)),
            rings = listOf(Ring(1.dp, KwColors.BronzeHi)),
        ).padding(horizontal = 8.dp, vertical = 1.dp),
        style = Kw.type.caption.copy(fontSize = Kw.type.caption.fontSize * 1.1f, color = Color.White),
    )
}

/** The troops in camp as tiles with counts, and the way to the army. */
@Composable
fun ArmyLine(vm: GameUi, onArmy: () -> Unit, modifier: Modifier = Modifier) {
    val s = vm.state
    Column(modifier) {
        SectionLabel("Your army · ${Village.used(s)} of ${Village.space(s)}")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val have = Troop.entries.filter { Village.ready(s, it) > 0 }
            for (t in have) UnitTile(t.icon, Village.ready(s, t))
            if (have.isNotEmpty()) Column(Modifier.padding(start = 4.dp)) {
                for (t in have) {
                    val n = Village.ready(s, t)
                    BasicText("$n ${if (n == 1) t.label else t.plural}", style = Kw.type.bodySmall.copy(color = KwColors.InkMuted))
                }
            } else Note("Nobody in camp.")
            Spacer(Modifier.weight(1f))
            BasicText(
                "Edit",
                Modifier.clickable(role = Role.Button, onClickLabel = "Open the army", onClick = onArmy).padding(8.dp),
                style = Kw.type.section.copy(color = KwColors.Crimson, textAlign = TextAlign.End),
            )
        }
    }
}

fun defenders(t: Target): String {
    val counts = t.posts.groupingBy { it.kind }.eachCount()
    // A boss is named, not counted.
    val units = counts.entries.sortedByDescending { it.key.boss }.joinToString(", ") { (k, n) ->
        if (k.boss) k.label else "$n " + if (n == 1) k.label.lowercase() else k.plural
    }
    val towers = t.sites.count { it.damage > 0 }
    return if (towers == 0) units else "$units and ${if (towers == 1) "a tower" else "$towers towers"}"
}

// The plaques.

/** The name plaques over the open places. Hidden places get none. */
@Composable
private fun Plaques(s: GameState, places: List<Target>, place: (String) -> Offset, onPick: (String) -> Unit) {
    val goal = nextGoal(s, places.firstOrNull()?.campaign)?.id
    val open = places.filter { Campaign.open(s, it) }
    val gap = with(LocalDensity.current) { 20.dp.toPx() }
    val edge = with(LocalDensity.current) { 8.dp.toPx() }
    val states = open.map { t ->
        val won = (s.stars[t.id] ?: 0) > 0
        when {
            t.id == goal -> PlaceState.Next
            t.repeatable && won -> PlaceState.Again
            else -> PlaceState.Taken
        }
    }
    Layout(
        {
            for ((t, state) in open.zip(states)) {
                PlaceMarker(t.name, state, Modifier.clickable(role = Role.Button, onClickLabel = "Show ${t.name}") { onPick(t.id) }, stars = s.stars[t.id] ?: 0)
            }
        },
        Modifier.fillMaxSize(),
    ) { ms, c ->
        val ps = ms.map { it.measure(c.copy(minWidth = 0, minHeight = 0)) }
        layout(c.maxWidth, c.maxHeight) {
            // Every place's marker is kept clear, then each plaque takes the first free spot.
            val dot = 16.dp.toPx()
            val taken = open.map { Rect(place(it.id), dot) }.toMutableList()
            fun clampX(x: Float, w: Int) = x.coerceIn(edge, (c.maxWidth - w - edge).coerceAtLeast(edge))
            // The Next plaque points at its place from the right, so it goes first; the others sit
            // above their place, or below or beside it when that spot is already taken.
            val order = ps.indices.sortedBy { if (states[it] == PlaceState.Next) 0 else 1 }
            for (i in order) {
                val pl = ps[i]
                val p = place(open[i].id)
                val size = Size(pl.width.toFloat(), pl.height.toFloat())
                val r = if (states[i] == PlaceState.Next) {
                    Rect(Offset(clampX(p.x + gap, pl.width), p.y - pl.height / 2f), size)
                } else {
                    val x = clampX(p.x - pl.width / 2f, pl.width)
                    val spots = listOf(
                        Offset(x, p.y - gap - pl.height),
                        Offset(x, p.y + gap),
                        Offset(clampX(p.x - gap - pl.width, pl.width), p.y - pl.height / 2f),
                        Offset(clampX(p.x + gap, pl.width), p.y - pl.height / 2f),
                    ).map { Rect(it, size) }
                    spots.firstOrNull { spot -> taken.none { it.overlaps(spot) } } ?: spots.first()
                }
                taken += r
                pl.place(r.left.roundToInt(), r.top.roundToInt())
            }
        }
    }
}
