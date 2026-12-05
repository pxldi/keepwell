package app.keepwell.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.keepwell.core.Campaign
import app.keepwell.core.GameState
import app.keepwell.core.Gates
import app.keepwell.core.Outposts
import app.keepwell.core.describe
import app.keepwell.core.Target
import app.keepwell.core.Troop
import app.keepwell.core.Village
import kotlin.math.hypot
import kotlin.random.Random

/**
 * The map of the lands around the village. Roads run from home to each target in the order they
 * open; targets not yet reachable sit under fog. Tapping a marker shows what holds it and what it pays.
 */
@Composable
fun CampaignScreen(vm: GameViewModel, insets: PaddingValues) {
    val s = vm.state
    // Taking a place moves the selection on to the next goal.
    var picked by remember(s.taken) { mutableStateOf(nextGoal(s)?.id ?: Campaign.TARGETS.first().id) }
    val target = Campaign.target(picked) ?: Campaign.TARGETS.first()
    // The map shown is the picked place's campaign; the header switches between opened campaigns.
    val map = target.campaign
    val places = Campaign.of(map)
    val density = LocalDensity.current
    val top = with(density) { (insets.calculateTopPadding() + 96.dp).toPx() }
    // A fixed reserve for the card, so the map does not shift when the card grows or shrinks.
    val bottom = with(density) { (insets.calculateBottomPadding() + 300.dp).toPx() }

    Box(Modifier.fillMaxSize()) {
        World {
            Canvas(
                Modifier.fillMaxSize().pointerInput(s) {
                    detectTapGestures { p ->
                        val area = mapArea(size.width.toFloat(), size.height.toFloat(), top, bottom)
                        places.minByOrNull { hypot(at(it, area).x - p.x, at(it, area).y - p.y) }
                            ?.takeIf { hypot(at(it, area).x - p.x, at(it, area).y - p.y) < 48.dp.toPx() }
                            ?.let { picked = it.id }
                    }
                },
            ) { drawMap(s, mapArea(size.width, size.height, top, bottom), picked, map) }
        }
        Scrims(top = 160.dp, bottom = 0.dp)
        Column(Modifier.fillMaxSize().padding(top = insets.calculateTopPadding(), bottom = insets.calculateBottomPadding())) {
            Column(Modifier.padding(start = 24.dp, top = 10.dp, end = 24.dp)) {
                Text(Campaign.CAMPAIGNS[map] ?: "Campaign", style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
                val takenCount = places.count { Campaign.taken(s, it) }
                Text(
                    "$takenCount of ${places.count { !it.repeatable }} places taken. Iron and relics only come from war.",
                    style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
                )
                // Once a second map opens, a line under the title crosses to the other one.
                val other = Campaign.CAMPAIGNS.keys.firstOrNull { it != map && Campaign.opened(s, it) }
                if (other != null) {
                    Text(
                        "To ${Campaign.CAMPAIGNS[other]} ›",
                        style = MaterialTheme.typography.titleSmall, color = Glass.Moss,
                        modifier = Modifier.padding(top = 6.dp).clickable(role = Role.Button) {
                            picked = (nextGoal(s, other) ?: Campaign.of(other).first()).id
                        },
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            TargetCard(vm, target)
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** The target to suggest first: the first open one not yet taken, on campaign [map] or on any. */
private fun nextGoal(s: GameState, map: Int? = null): Target? {
    val ts = if (map == null) Campaign.TARGETS else Campaign.of(map)
    return ts.firstOrNull { Campaign.open(s, it) && !Campaign.taken(s, it) && !it.repeatable }
        ?: ts.firstOrNull { it.repeatable && Campaign.open(s, it) }
}

@Composable
private fun TargetCard(vm: GameViewModel, t: Target) {
    val s = vm.state
    val open = Campaign.open(s, t)
    val taken = Campaign.taken(s, t)
    val stars = s.stars[t.id] ?: 0
    val ready = Troop.entries.sumOf { Village.ready(s, it) }
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().pane(RoundedCornerShape(24.dp)).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (open) t.name else "Beyond the fog", style = MaterialTheme.typography.titleLarge, color = Glass.Ink)
                Text("Level ${t.age}", style = MaterialTheme.typography.labelMedium, color = Glass.Label)
            }
            if (open) Stars(stars, 20)
        }
        Spacer(Modifier.height(6.dp))
        if (!open) {
            val before = Campaign.target(t.after ?: "")
            Text("Take ${before?.name ?: "the places before it"} to see what lies here.", style = MaterialTheme.typography.bodyMedium, color = Glass.Muted)
            return@Column
        }
        Text(t.blurb, style = MaterialTheme.typography.bodyMedium, color = Glass.Muted)
        Spacer(Modifier.height(10.dp))
        Text("Held by ${defenders(t)}", style = MaterialTheme.typography.bodySmall, color = Glass.Ink.copy(alpha = 0.85f))
        if (t.advice.isNotEmpty() && !taken) {
            Spacer(Modifier.height(4.dp))
            Text("Scouts: ${t.advice}", style = MaterialTheme.typography.bodySmall, color = Glass.Label)
        }
        Spacer(Modifier.height(10.dp))
        when {
            taken -> Text(
                when {
                    t.id in s.outposts -> "Yours, and built up as an outpost. It sends double tribute every active day."
                    t.tribute.parts.isEmpty() -> "Yours."
                    else -> "Yours. It sends tribute every active day."
                },
                style = MaterialTheme.typography.bodyMedium, color = Glass.Moss,
            )
            else -> {
                val pays = if (t.repeatable && stars > 0) t.again else t.spoils
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Spoils", style = MaterialTheme.typography.labelMedium, color = Glass.Muted, modifier = Modifier.width(64.dp))
                    CostLine(pays, null)
                }
            }
        }
        if (t.tribute.parts.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tribute", style = MaterialTheme.typography.labelMedium, color = Glass.Muted, modifier = Modifier.width(64.dp))
                CostLine(t.tribute, null)
                Spacer(Modifier.width(6.dp))
                Text("a day", style = MaterialTheme.typography.labelMedium, color = Glass.Muted)
            }
        }
        if (taken && !t.tribute.isEmpty && Village.hearth(s) >= Outposts.HEARTH) {
            Spacer(Modifier.height(14.dp))
            if (vm.outpostRaid == t) {
                Pill("Raiders at the outpost", GlyphKind.Shield, Modifier.fillMaxWidth(), solid = false, sub = "Optional. Drive them off for iron, or let them leave at midnight.") { vm.defendOutpost() }
            } else if (t.id !in s.outposts) {
                val why = Outposts.blocked(s, t)
                Pill(
                    "Build up an outpost", GlyphKind.Hammer, Modifier.fillMaxWidth(), solid = false, enabled = why == null,
                    sub = why ?: "Doubles its tribute. Costs ${Outposts.cost(t).describe()}",
                ) { vm.buildOutpost(t.id) }
            }
        }
        if (!taken) {
            Spacer(Modifier.height(14.dp))
            val gate = Gates.blocked(s, t, vm.today)
            Pill(
                if (ready == 0) "Nobody is ready" else if (gate != null) "Not yet" else "Attack",
                GlyphKind.Army,
                Modifier.fillMaxWidth(),
                enabled = ready > 0 && gate == null,
                sub = gate ?: if (ready == 0) "Train troops in the Army tab" else if (ready == 1) "1 troop ready" else "$ready troops ready",
            ) { vm.attack(t) }
        }
    }
}

private fun defenders(t: Target): String {
    val counts = t.posts.groupingBy { it.kind }.eachCount()
    // A boss is named, not counted.
    val units = counts.entries.sortedByDescending { it.key.boss }.joinToString(", ") { (k, n) ->
        if (k.boss) k.label else "$n " + if (n == 1) k.label.lowercase() else k.plural
    }
    val towers = t.sites.count { it.damage > 0 }
    return if (towers == 0) units else "$units and ${if (towers == 1) "a tower" else "$towers towers"}"
}

// The map.

private fun mapArea(w: Float, h: Float, top: Float, bottom: Float) = Rect(w * 0.08f, top, w * 0.92f, (h - bottom).coerceAtLeast(top + 100f))

private fun at(t: Target, r: Rect) = Offset(r.left + t.mapX * r.width, r.top + t.mapY * r.height)

private val Home = Offset(0.08f, 0.9f)

private val Land = Color(0xFF3F7A2E)
private val LandDark = Color(0xFF346826)
private val Water = Color(0xFF4F8FB0)
private val Road = Color(0xFFC9A46A)
private val Pine = Color(0xFF1F5A2A)
private val Rock = Color(0xFF8A8F86)
private val Fog = Color(0xFFD9E2DC)

private val Marsh = Color(0xFF4B6B3A)
private val MarshDark = Color(0xFF3C5A30)

private fun DrawScope.drawMap(s: GameState, r: Rect, picked: String, map: Int) {
    val places = Campaign.of(map)
    // Sizes below are in dp, so the map reads the same on every screen.
    val u = density
    val marsh = map == 2
    drawRect(if (marsh) Marsh else Land)
    val rnd = Random(7 + map)
    // Meadow patches give the land some texture; in the marsh they are pools.
    repeat(60) {
        drawCircle(if (marsh && it % 3 == 0) Water.copy(alpha = 0.7f) else if (marsh) MarshDark else LandDark, radius = size.minDimension * (0.02f + rnd.nextFloat() * 0.04f), center = Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height))
    }
    // A river runs from the top left down to the bottom right, past the mill and the ford.
    val river = Path().apply {
        moveTo(r.left - 80f, r.top + r.height * 0.05f)
        cubicTo(r.left + r.width * 0.45f, r.top + r.height * 0.3f, r.left + r.width * 0.25f, r.top + r.height * 0.7f, r.left + r.width * 0.55f, r.top + r.height * 0.72f)
        cubicTo(r.left + r.width * 0.8f, r.top + r.height * 0.74f, r.left + r.width * 0.9f, r.top + r.height * 0.95f, size.width + 40f, size.height)
    }
    drawPath(river, Water, style = Stroke(width = 9f * u, cap = StrokeCap.Round))
    // Hills behind the fort.
    for ((hx, hy) in if (marsh) emptyList() else listOf(0.78f to 0.42f, 0.86f to 0.5f, 0.64f to 0.44f)) {
        val c = Offset(r.left + hx * r.width, r.top + hy * r.height)
        val p = Path().apply { moveTo(c.x - 16f * u, c.y + 10f * u); lineTo(c.x, c.y - 12f * u); lineTo(c.x + 16f * u, c.y + 10f * u); close() }
        drawPath(p, Rock)
    }
    // Pines, kept off the river and the markers.
    repeat(90) {
        val c = Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height)
        val clear = places.all { t -> (at(t, r) - c).getDistance() > 30f * u } && (point(Home, r) - c).getDistance() > 30f * u
        if (clear) {
            val h = (7f + rnd.nextFloat() * 5f) * u
            val p = Path().apply { moveTo(c.x - h * 0.45f, c.y); lineTo(c.x, c.y - h); lineTo(c.x + h * 0.45f, c.y); close() }
            drawPath(p, Pine)
        }
    }
    // Roads: home to the first target, then each target to the ones it opens.
    val dash = PathEffect.dashPathEffect(floatArrayOf(7f * u, 5f * u))
    for (t in places) {
        // The first place of a later campaign is reached from home.
        val from = Campaign.target(t.after ?: "")?.takeIf { it.campaign == map }?.let { at(it, r) } ?: point(Home, r)
        val lit = Campaign.open(s, t)
        drawLine(
            Road.copy(alpha = if (lit) 1f else 0.35f), from, at(t, r), strokeWidth = 3f * u,
            pathEffect = if (lit) null else dash, cap = StrokeCap.Round,
        )
    }
    // Home.
    val home = point(Home, r)
    drawCircle(Glass.Deep, 17f * u, home)
    drawCircle(Glass.Moss, 14f * u, home)
    val roof = Path().apply { moveTo(home.x - 8f * u, home.y); lineTo(home.x, home.y - 8f * u); lineTo(home.x + 8f * u, home.y); close() }
    drawPath(roof, Glass.OnMoss)
    drawRect(Glass.OnMoss, Offset(home.x - 5.5f * u, home.y), androidx.compose.ui.geometry.Size(11f * u, 6.5f * u))
    // Markers.
    for (t in places) {
        val c = at(t, r)
        val open = Campaign.open(s, t)
        val taken = Campaign.taken(s, t)
        val won = (s.stars[t.id] ?: 0) > 0
        if (t.id == picked) drawCircle(Glass.Ink, 20f * u, c, style = Stroke(2.5f * u))
        drawCircle(Glass.Deep, 16f * u, c)
        drawCircle(
            when {
                taken -> Glass.Moss
                !open -> Rock
                t.repeatable && won -> Glass.Label
                else -> Glass.Cap
            },
            13f * u, c,
        )
        // A flag on what is ours, crossed blades on what is still to fight.
        if (taken) {
            drawLine(Glass.OnMoss, Offset(c.x - 3f * u, c.y + 7f * u), Offset(c.x - 3f * u, c.y - 7f * u), 2f * u)
            val flag = Path().apply { moveTo(c.x - 3f * u, c.y - 7f * u); lineTo(c.x + 7f * u, c.y - 3.5f * u); lineTo(c.x - 3f * u, c.y); close() }
            drawPath(flag, Glass.OnMoss)
        } else if (open) {
            drawLine(Glass.Deep, Offset(c.x - 6f * u, c.y + 6f * u), Offset(c.x + 6f * u, c.y - 6f * u), 2.5f * u, cap = StrokeCap.Round)
            drawLine(Glass.Deep, Offset(c.x + 6f * u, c.y + 6f * u), Offset(c.x - 6f * u, c.y - 6f * u), 2.5f * u, cap = StrokeCap.Round)
        }
    }
    // Fog over every place not yet reachable: a few soft puffs around each.
    for (t in places) {
        if (Campaign.open(s, t)) continue
        val c = at(t, r)
        val fr = Random(t.id.hashCode())
        repeat(9) {
            val o = Offset((fr.nextFloat() - 0.5f) * 70f * u, (fr.nextFloat() - 0.5f) * 44f * u)
            drawCircle(Fog.copy(alpha = 0.5f), (16f + fr.nextFloat() * 12f) * u, c + o)
        }
        drawCircle(Fog.copy(alpha = 0.85f), 20f * u, c)
    }
}

private fun point(p: Offset, r: Rect) = Offset(r.left + p.x * r.width, r.top + p.y * r.height)
