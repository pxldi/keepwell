package app.keepwell.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.keepwell.core.Battle
import app.keepwell.core.BattleEvent
import app.keepwell.core.Fighter
import app.keepwell.core.Models
import app.keepwell.core.Side
import app.keepwell.core.Troop
import app.keepwell.core.Village
import app.keepwell.stage.Actor
import app.keepwell.stage.Fog
import app.keepwell.stage.Poses
import app.keepwell.stage.Scene
import app.keepwell.stage.SceneBuilder
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** An arrow or a blow on screen, born at [at] seconds of battle time. */
private class Flash(val e: BattleEvent, val at: Float)

/** Where every fighter stood before the last tick, so frames between ticks can be smoothed. */
private class Track(var px: Float, var pz: Float, var diedAt: Float = -1f)

/**
 * A battle, full screen. In an attack the owner picks a troop and taps the grass to send it in;
 * the fight plays itself. In a defence the raiders come by themselves and the owner watches.
 */
@Composable
fun BattleScreen(vm: GameViewModel, f: Fight) {
    val b = f.battle
    val defence = f.target == null
    val cam = rememberIsoCam(centre = b.field / 2f, half = if (defence) 15f else 11f, minHalf = 6f, maxHalf = 24f, reach = b.field / 2f - b.ring + 1f)
    val tracks = remember { HashMap<Int, Track>() }
    val flashes = remember { ArrayList<Flash>() }
    val razed = remember { mutableStateMapOf<Int, Boolean>() }
    var count by remember { mutableIntStateOf(b.fighters.size) }
    var tick by remember { mutableIntStateOf(0) }
    var pick by remember { mutableStateOf(Troop.entries.firstOrNull { (b.reserve[it] ?: 0) > 0 }) }
    var fast by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(defence) }
    var hint by remember { mutableStateOf<String?>(null) }
    val clock = remember { FloatArray(2) } // last frame time, time owed to the sim

    BackHandler { if (f.result != null) vm.closeFight() else if (started) b.retreat() else vm.closeFight() }

    fun alpha() = (clock[1] / Battle.DT).coerceIn(0f, 1f)

    // The structures, as they stand, and every fighter that has been on the field.
    val razedNow = razed.toMap()
    val scene = remember(razedNow, count) { battleScene(b, razedNow, count, defence) }
    Box(Modifier.fillMaxSize()) {
        IsoStage(
            cam, scene, Modifier.fillMaxSize(),
            onFrame = { nanos, poses ->
                val t = nanos / 1e9f
                val dt = if (clock[0] == 0f) 0f else (t - clock[0]).coerceAtMost(0.1f)
                clock[0] = t
                if (started && !b.ended) {
                    clock[1] += dt * (if (fast) 2f else 1f)
                    while (clock[1] >= Battle.DT && !b.ended) {
                        clock[1] -= Battle.DT
                        for (fi in b.fighters) tracks.getOrPut(fi.id) { Track(fi.x, fi.z) }.let { it.px = fi.x; it.pz = fi.z }
                        b.step()
                        for (e in b.events) {
                            when (e) {
                                is BattleEvent.Razed -> razed[e.id] = true
                                is BattleEvent.Fell -> tracks[e.id]?.diedAt = b.time
                                else -> flashes += Flash(e, b.time)
                            }
                        }
                        if (b.fighters.size != count) count = b.fighters.size
                    }
                }
                // Also after a retreat, which ends the battle between ticks.
                if (started && b.ended && f.result == null) vm.settleFight()
                val a = if (b.ended) 1f else alpha()
                for (i in 0 until minOf(count, b.fighters.size)) b.fighters[i].let { place(poses, it, tracks[it.id], a, b.time, t) }
                flashes.removeAll { b.time - it.at > 0.6f }
                tick++
            },
            onTap = { _, _, g ->
                val t = pick
                when {
                    defence || b.ended -> {}
                    t == null -> hint = "Everyone is on the field"
                    !b.canDeploy(g.x, g.z) -> hint = "Too close to a building. Send them in from the open grass."
                    b.deploy(t, g.x, g.z) -> {
                        started = true
                        hint = null
                        val fi = b.fighters.last()
                        tracks[fi.id] = Track(fi.x, fi.z)
                        count = b.fighters.size
                        if ((b.reserve[t] ?: 0) == 0) pick = Troop.entries.firstOrNull { (b.reserve[it] ?: 0) > 0 }
                    }
                }
            },
            overlay = { size -> Overlay(b, cam, size, tracks, flashes, tick, started, ::alpha) },
        )

        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            TopBar(f, b, tick, defence)
            Spacer(Modifier.weight(1f))
            hint?.let {
                Text(
                    it, style = MaterialTheme.typography.bodyMedium, color = Glass.Ink,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(16.dp).pane(RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 10.dp),
                )
                LaunchedEffect(it) { kotlinx.coroutines.delay(2500); hint = null }
            }
            if (f.result == null) {
                if (defence) DefenceBar(b, tick, fast, onFast = { fast = !fast }, onLeave = { b.retreat() })
                else DeployBar(b, tick, pick, started, fast, onPick = { pick = it }, onFast = { fast = !fast }, onEnd = { if (started) b.retreat() else vm.closeFight() })
            }
        }
        AnimatedVisibility(f.result != null, enter = fadeIn(tween(400)) + scaleIn(initialScale = 0.92f), exit = fadeOut()) {
            Box(Modifier.fillMaxSize().background(Glass.Deep.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                ResultCard(vm, f)
            }
        }
    }
}

/** The field, its structures (rubble where they fell) and the first [count] fighters as actors. */
private fun battleScene(b: Battle, razed: Map<Int, Boolean>, count: Int, defence: Boolean): Scene {
    val g = SceneBuilder()
    g.model("ground", if (defence && b.field == Village.SIZE) "ground" else "field", 0f, 0f, 0f)
    for (s in b.structures) if (!s.site.wall) {
        val down = razed[s.id] == true
        val name = if (down) "rubble_${s.site.size}" else Models.look(s.site.model, s.id)
        g.model("s:${s.id}", name, s.x, 0f, s.z, fire = if (down) 0 else Models.fire(name))
    }
    // A broken wall tile is gone, and so are its links.
    val posts = b.structures.filter { it.site.wall && razed[it.id] != true }
        .associate { (kotlin.math.floor(it.x).toInt() to kotlin.math.floor(it.z).toInt()) to it.site.model }
    wallPieces(g, "wall", posts)
    val actors = b.fighters.take(count).map { Actor(it.id, Models.unit(it.kind)) }
    val fog = if (b.ring > 0) Fog(b.field - 2 * b.ring, b.field) else null
    return Scene(g.items, actors, fog)
}

/** Moves a fighter between ticks: walking, fighting or standing; a fall tips it over and sinks it. */
private fun place(poses: Poses, f: Fighter, tr: Track?, a: Float, time: Float, wall: Float) {
    val x = if (tr == null) f.x else tr.px + (f.x - tr.px) * a
    val z = if (tr == null) f.z else tr.pz + (f.z - tr.pz) * a
    val yaw = Math.toDegrees(f.facing.toDouble()).toFloat()
    if (!f.alive) {
        val since = time - (tr?.diedAt ?: time)
        poses.add(f.id, x, -minOf(maxOf(since - 1.2f, 0f) * 0.4f, 0.5f), z, yaw, tilt = -minOf(since * 300f, 85f), visible = since < 3f)
        return
    }
    // Fighting while the cooldown runs; walking while moving; otherwise standing.
    when {
        f.moving -> poses.add(f.id, x, 0f, z, yaw, clip = Poses.WALK, time = wall * f.kind.speed / 1.3f + f.id * 0.37f)
        f.target != null -> poses.add(f.id, x, 0f, z, yaw, clip = Poses.ATTACK, time = ((f.kind.cooldown - f.timer) / f.kind.cooldown + STRIKE) % 1f)
        else -> poses.add(f.id, x, 0f, z, yaw, clip = Poses.IDLE, time = wall + f.id * 0.61f)
    }
}

/** Where in the Attack clip the weapon lands, as a fraction of its length. */
private const val STRIKE = 0.55f

@Composable
private fun Overlay(
    b: Battle,
    cam: IsoCam,
    size: IntSize,
    tracks: Map<Int, Track>,
    flashes: List<Flash>,
    tick: Int,
    started: Boolean,
    alpha: () -> Float,
) {
    Canvas(Modifier.fillMaxSize()) {
        @Suppress("UNUSED_EXPRESSION") tick
        val a = if (b.ended) 1f else alpha()
        fun at(x: Float, y: Float, z: Float) = cam.screen(x, y, z, size)
        // Where troops may not land, until the owner has sent some in.
        if (!b.isDefence && !b.ended) {
            for (s in b.structures) if (s.alive && !s.site.wall) {
                val r = s.radius + Battle.DEPLOY_CLEARANCE
                val path = Path()
                for (i in 0..24) {
                    val ang = i / 24f * 2 * Math.PI.toFloat()
                    val p = at(s.x + cos(ang) * r, 0f, s.z + sin(ang) * r)
                    if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                }
                drawPath(path, Glass.Cap.copy(alpha = if (started) 0.05f else 0.13f))
            }
        }
        val unit = size.height / (cam.view.halfHeight * 2f)
        // The fog round a raider with an aura, such as the Blight King: troops inside it are slowed.
        for (f in b.fighters) if (f.alive && f.kind.aura > 0f) {
            val tr = tracks[f.id]
            val cx = if (tr == null) f.x else tr.px + (f.x - tr.px) * a
            val cz = if (tr == null) f.z else tr.pz + (f.z - tr.pz) * a
            val fog = Path()
            for (i in 0..32) {
                val ang = i / 32f * 2 * Math.PI.toFloat()
                // A slow wobble on the rim, so it reads as cloud rather than a ring.
                val r = f.kind.aura * (1f + 0.05f * sin(ang * 5f + b.time * 0.8f))
                val p = at(cx + cos(ang) * r, 0.05f, cz + sin(ang) * r)
                if (i == 0) fog.moveTo(p.x, p.y) else fog.lineTo(p.x, p.y)
            }
            drawPath(fog, FogTint.copy(alpha = 0.26f))
            drawPath(fog, FogTint.copy(alpha = 0.5f), style = Stroke(unit * 0.05f))
        }
        for (s in b.structures) if (s.alive && s.hp < s.site.hp) {
            bar(at(s.x, if (s.site.wall) 0.9f else 2.1f, s.z), unit * s.site.size * 0.7f, s.hp.toFloat() / s.site.hp, Glass.Cap)
        }
        for (f in b.fighters) if (f.alive && f.hp < f.maxHp) {
            val tr = tracks[f.id]
            val x = if (tr == null) f.x else tr.px + (f.x - tr.px) * a
            val z = if (tr == null) f.z else tr.pz + (f.z - tr.pz) * a
            bar(at(x, Models.height(f.kind) + 0.3f, z), unit * 0.5f, f.hp.toFloat() / f.maxHp, if (f.side == Side.Attack) Glass.Moss else Glass.Cap)
        }
        for (fl in flashes) {
            val age = b.time + a * Battle.DT - fl.at
            when (val e = fl.e) {
                is BattleEvent.Shot -> {
                    val k = (age / 0.35f).coerceIn(0f, 1f)
                    if (k < 1f) {
                        val x = e.fromX + (e.toX - e.fromX) * k
                        val z = e.fromZ + (e.toZ - e.fromZ) * k
                        val y = e.fromY + (0.5f - e.fromY) * k + sin(k * Math.PI.toFloat()) * 0.6f
                        val head = at(x, y, z)
                        val k2 = (k - 0.12f).coerceAtLeast(0f)
                        val tail = at(e.fromX + (e.toX - e.fromX) * k2, e.fromY + (0.5f - e.fromY) * k2 + sin(k2 * Math.PI.toFloat()) * 0.6f, e.fromZ + (e.toZ - e.fromZ) * k2)
                        drawLine(Glass.Label, tail, head, strokeWidth = unit * 0.06f)
                    }
                }
                is BattleEvent.Blow -> if (age < 0.18f) {
                    val p = at(e.x, 0.5f, e.z)
                    drawCircle(Color.White.copy(alpha = 0.85f * (1 - age / 0.18f)), unit * (0.08f + age), p, style = Stroke(unit * 0.05f))
                }
                else -> {}
            }
        }
    }
}

/** The grey-lavender of the blight fog (docs/CONTENT.md, the fog edge). */
private val FogTint = Color(0xFFB3A6C4)

private fun DrawScope.bar(centre: Offset, width: Float, share: Float, colour: Color) {
    val h = width * 0.16f
    val tl = Offset(centre.x - width / 2, centre.y - h / 2)
    drawRect(Color.Black.copy(alpha = 0.6f), tl, Size(width, h))
    drawRect(colour, tl, Size(width * share.coerceIn(0f, 1f), h))
}

@Composable
private fun TopBar(f: Fight, b: Battle, tick: Int, defence: Boolean) {
    @Suppress("UNUSED_EXPRESSION") tick
    val r = b.result()
    Row(
        Modifier.padding(16.dp).fillMaxWidth().pane(RoundedCornerShape(20.dp)).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(f.target?.name ?: "Defend the village", style = MaterialTheme.typography.titleMedium, color = Glass.Ink, maxLines = 1)
            val left = (b.limit - b.time).toInt().coerceAtLeast(0)
            val clock = "${left / 60}:${(left % 60).toString().padStart(2, '0')}"
            Text(
                if (defence) "Hold the hall · $clock" else "${(r.destroyed * 100).toInt()}% destroyed · $clock",
                style = MaterialTheme.typography.bodySmall, color = Glass.Muted,
            )
        }
        if (!defence) Stars(r.stars, 22)
    }
}

@Composable
fun Stars(n: Int, size: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 0 until 3) Glyph(if (i < n) GlyphKind.Star else GlyphKind.StarEmpty, if (i < n) Color(0xFFF0C840) else Glass.Muted, size = size.dp)
    }
}

@Composable
private fun DeployBar(
    b: Battle,
    tick: Int,
    pick: Troop?,
    started: Boolean,
    fast: Boolean,
    onPick: (Troop) -> Unit,
    onFast: () -> Unit,
    onEnd: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION") tick
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        if (!started) {
            Text(
                "Pick a troop, then tap the grass to send it in. Each tap sends one.",
                style = MaterialTheme.typography.bodyMedium, color = Glass.Ink,
                modifier = Modifier.padding(bottom = 10.dp).pane(RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (t in Troop.entries) {
                val left = b.reserve[t] ?: 0
                if (left == 0 && !b.fighters.any { it.troop == t }) continue
                val on = pick == t
                Column(
                    Modifier.width(88.dp).height(72.dp)
                        .then(if (on) Modifier.clip(RoundedCornerShape(18.dp)).background(Glass.Moss) else Modifier.pane(RoundedCornerShape(18.dp)))
                        .clickable(enabled = left > 0, role = Role.RadioButton) { onPick(t) }
                        .padding(10.dp),
                ) {
                    Text(t.plural.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleSmall, color = if (on) Glass.OnMoss else Glass.Ink)
                    Spacer(Modifier.weight(1f))
                    Text("$left left", style = MaterialTheme.typography.bodySmall, color = if (on) Glass.OnMoss else Glass.Muted)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(if (started) "Call them back" else "Leave", null, Modifier.weight(1f), solid = false, onClick = onEnd)
            Pill(if (fast) "Speed 2×" else "Speed 1×", null, Modifier.weight(1f), solid = false, onClick = onFast)
        }
    }
}

@Composable
private fun DefenceBar(b: Battle, tick: Int, fast: Boolean, onFast: () -> Unit, onLeave: () -> Unit) {
    @Suppress("UNUSED_EXPRESSION") tick
    val raiders = b.fighters.count { it.side == Side.Attack && it.alive }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            if (b.time < 3f) app.keepwell.core.Campaign.scoutLine(b.waves) + " Your troops and towers hold the hall. Nothing here stays broken."
            else if (raiders == 1) "1 raider on the field" else "$raiders raiders on the field",
            style = MaterialTheme.typography.bodyMedium, color = Glass.Ink,
            modifier = Modifier.padding(bottom = 10.dp).fillMaxWidth().pane(RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 10.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Stop", null, Modifier.weight(1f), solid = false, onClick = onLeave)
            Pill(if (fast) "Speed 2×" else "Speed 1×", null, Modifier.weight(1f), solid = false, onClick = onFast)
        }
    }
}

@Composable
private fun ResultCard(vm: GameViewModel, f: Fight) {
    val r = f.result ?: return
    val t = f.target
    Column(
        Modifier.padding(24.dp).fillMaxWidth().pane(RoundedCornerShape(28.dp)).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (t != null) {
            Stars(r.stars, 40)
            Spacer(Modifier.height(10.dp))
            Text(
                when {
                    r.stars == 3 -> "${t.name} is yours"
                    r.stars > 0 && t.repeatable -> "The camp is raided"
                    r.stars > 0 -> "${t.name} is yours"
                    else -> "Driven back"
                },
                style = MaterialTheme.typography.headlineMedium, color = Glass.Ink,
            )
            Text("${(r.destroyed * 100).toInt()}% destroyed in ${r.seconds} s", style = MaterialTheme.typography.bodyMedium, color = Glass.Muted)
            if (r.stars > 0 && !t.repeatable && !t.tribute.isEmpty) {
                Spacer(Modifier.height(6.dp))
                Text("From now on it pays you every day you show up.", style = MaterialTheme.typography.bodyMedium, color = Glass.Muted)
            }
        } else {
            Glyph(GlyphKind.Shield, if (f.held) Glass.Moss else if (f.stopped) Glass.Muted else Glass.Cap, size = 44.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    f.outpost != null -> if (f.held) "The outpost held" else if (f.stopped) "You called it off" else "The raiders hold on"
                    f.held -> "The hall held"
                    f.stopped -> "You called it off"
                    else -> "The hall fell"
                },
                style = MaterialTheme.typography.headlineMedium, color = Glass.Ink,
            )
            Text(
                when {
                    f.outpost != null && f.held -> "${f.outpost.name} is safe. The more of it stood, the more they left behind."
                    f.outpost != null -> "${f.outpost.name} is still yours. Try again today, or let them leave at midnight."
                    f.nudge && f.held -> "The raiders are gone. The more of the village stood, the more iron they left."
                    f.nudge -> "They are still at the fog edge. Try again, or let them leave at midnight. Everything is repaired."
                    f.stopped -> "Everything is repaired. Hold the hall to the end for today's reward."
                    !f.held -> "Train more troops or build towers, then try again. Everything is already repaired."
                    f.firstToday -> "Everything is repaired. You earned today's reward and a banner."
                    else -> "Everything is repaired. Today's reward was already paid; come back tomorrow."
                },
                style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
            )
        }
        if (!f.paid.isEmpty) {
            Spacer(Modifier.height(16.dp))
            Text("Brought home", style = MaterialTheme.typography.titleSmall, color = Glass.Ink)
            Spacer(Modifier.height(6.dp))
            CostLine(f.paid, null)
        }
        val spent = r.spent.filterValues { it > 0 }
        if (t != null && spent.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(
                "Spent: " + spent.entries.joinToString(", ") { (k, n) -> "$n ${if (n == 1) k.label else k.plural}" } +
                    ". Train more in the Army tab.",
                style = MaterialTheme.typography.bodySmall, color = Glass.Muted,
            )
        }
        Spacer(Modifier.height(20.dp))
        Pill("Back to the village", null, Modifier.fillMaxWidth(), onClick = vm::closeFight)
    }
}
