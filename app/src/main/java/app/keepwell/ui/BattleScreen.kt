package app.keepwell.ui

import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import app.keepwell.ui.kit.kwClickable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import app.keepwell.core.BattleResult
import app.keepwell.core.DeployStream
import app.keepwell.core.GameState
import app.keepwell.core.Ground
import app.keepwell.core.Piles
import app.keepwell.core.Stock
import app.keepwell.core.Campaign
import app.keepwell.core.Defence
import app.keepwell.core.Incursions
import app.keepwell.audio.Audio
import app.keepwell.audio.Cues
import app.keepwell.audio.Sfx
import app.keepwell.core.BattleEvent
import app.keepwell.core.Fighter
import app.keepwell.core.Terrain
import app.keepwell.core.Models
import app.keepwell.core.Side
import app.keepwell.core.Troop
import app.keepwell.core.Spells
import app.keepwell.core.Spell
import app.keepwell.core.Village
import app.keepwell.stage.Actor
import app.keepwell.stage.Forest
import app.keepwell.stage.Poses
import app.keepwell.stage.Scene
import app.keepwell.stage.SceneBuilder
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Shadow
import app.keepwell.ui.kit.Amount
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.FramedPanel
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.GhostButton
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.KwTextShadow
import app.keepwell.ui.kit.PanelStyle
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.StarRating
import app.keepwell.ui.kit.kwReducedMotion
import app.keepwell.ui.kit.rowCard
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import app.keepwell.ui.kit.BoxShadow
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.CssRadial
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.kwFrame
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import app.keepwell.ui.kit.KwMotion
import app.keepwell.ui.kit.KwRays
import app.keepwell.ui.kit.countUp
import app.keepwell.ui.kit.kwPop
import app.keepwell.ui.kit.kwHold
import app.keepwell.ui.kit.kwStamp
import app.keepwell.ui.kit.rememberKwHaptics

/** An arrow or a blow on screen, born at [at] seconds of battle time. */
private class Flash(val e: BattleEvent, val at: Float)

/** A brief ground ripple where a troop was deployed, born at [at] seconds of wall time. */
private class DeployRipple(val x: Float, val z: Float, val at: Float)

/** Where every fighter stood before the last tick, so frames between ticks can be smoothed. */
private class Track(var px: Float, var pz: Float, var diedAt: Float = -1f)

/**
 * A battle, full screen. In an attack the owner picks a troop and taps the grass to send it in;
 * the fight plays itself. In a defence the raiders come by themselves and the owner watches.
 * [back] names where the result screen returns to: the village or the campaign map.
 */
@Composable
fun BattleScreen(vm: GameUi, f: Fight, back: String = "Back to the village") {
    val haptics = LocalHapticFeedback.current
    val kw = rememberKwHaptics()
    val b = f.battle
    val defence = f.target == null
    val cam = rememberIsoCam(centre = b.field / 2f, half = if (defence) 15f else 11f, minHalf = 6f, maxHalf = 24f, reach = b.field / 2f - b.ring + 1f)
    val tracks = remember { HashMap<Int, Track>() }
    val flashes = remember { ArrayList<Flash>() }
    val ripples = remember { ArrayList<DeployRipple>() }
    val wallTime = remember { floatArrayOf(0f) }
    val blockedFlashAt = remember { floatArrayOf(-1f) }
    val razed = remember { mutableStateMapOf<Int, Boolean>() }
    // Traps that went off, drawn sprung from then on.
    val sprung = remember { mutableStateMapOf<Int, Boolean>() }
    var count by remember { mutableIntStateOf(b.fighters.size) }
    var tick by remember { mutableIntStateOf(0) }
    var pick by remember { mutableStateOf(Troop.entries.firstOrNull { (b.reserve[it] ?: 0) > 0 }) }
    // A spell picked for the next tap; picking a troop clears it.
    var spell by remember { mutableStateOf<Spell?>(null) }
    // Stars already chimed, so each one rings once as it is won.
    val chimed = remember { intArrayOf(0) }
    var fast by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(defence) }
    var hint by remember { mutableStateOf<String?>(null) }
    val clock = remember { FloatArray(2) } // last frame time, time owed to the sim
    // Frame time elapsed since the battle ended, so final collapse effects and chimes land before ResultCard.
    val endWait = remember { floatArrayOf(0f) }
    val reduced = kwReducedMotion()
    val fx = remember { BattleFx(b, motion = !reduced) }
    // A finger held on the field streams troops to where it is ([DeployStream]).
    val stream = remember { DeployStream() }
    val holdAt = remember { arrayOfNulls<Ground>(1) }
    // Asking whether to end the attack while troops are still on the field; the fight waits meanwhile.
    var ending by remember { mutableStateOf(false) }
    // A troop or spell dragged out of the tray, and the finger's place in this screen's coordinates.
    var carry by remember { mutableStateOf<Any?>(null) }
    var carryAt by remember { mutableStateOf<Offset?>(null) }
    val screen = remember { arrayOfNulls<LayoutCoordinates>(1) }
    var trayTop by remember { mutableFloatStateOf(Float.MAX_VALUE) }

    // Troops sent in never come back, so ending with some still fighting asks first.
    fun end() {
        stream.stop()
        if (onField(b) > 0) ending = true else b.retreat()
    }

    BackHandler { if (f.result != null) vm.closeFight() else if (ending) ending = false else if (started) end() else vm.closeFight() }

    fun alpha() = (clock[1] / Battle.DT).coerceIn(0f, 1f)

    /**
     * Casts the picked spell or sends one of the picked troop at [g], from a tap or from a held
     * finger's stream. False when a stream should stop: the troop ran out or nothing can be sent.
     */
    fun send(g: Ground, streaming: Boolean): Boolean {
        val t = pick
        val sp = spell
        when {
            defence || b.ended || ending -> return false
            sp != null -> {
                fx.before()
                if (b.cast(sp, g.x, g.z)) {
                    kw.firm()
                    fx.after(b.events)
                    spell = null
                    hint = null
                    started = true
                    // A cast acts between ticks, so what it did is shown here rather than in the frame loop.
                    for (e in b.events) when (e) {
                        is BattleEvent.Cast -> { Cues.battle(e)?.let { Audio.play(it) }; flashes += Flash(e, b.time) }
                        is BattleEvent.Razed -> { razed[e.id] = true; Audio.play(Sfx.Collapse) }
                        is BattleEvent.Fell -> { tracks[e.id]?.diedAt = fx.fallsAt(e.id); b.fighters.firstOrNull { it.id == e.id }?.let { Audio.play(Cues.fell(it.kind, e.side)) } }
                        else -> {}
                    }
                    b.events.clear()
                } else hint = "No ${sp.label.lowercase()} left"
                return false
            }
            t == null -> { hint = "Everyone is on the field"; return false }
            // A stream goes on, since the finger may move off the building.
            !b.canDeploy(g.x, g.z) -> { blockedFlashAt[0] = wallTime[0]; hint = "Too close to a building. Send them in from the open grass."; return streaming }
            b.deploy(t, g.x, g.z) -> {
                if (!started) Audio.play(Cues.ATTACK_HORN)
                if (!streaming) kw.light()
                Audio.play(Sfx.TroopDeployed, if (streaming) 0.6f else 1f)
                // A stream sends a troop every few frames; its call on each would be a din.
                if (!streaming || b.fighters.size % 4 == 0) Audio.playLater(Cues.troop(t), 90)
                started = true
                hint = null
                val fi = b.fighters.last()
                tracks[fi.id] = Track(fi.x, fi.z)
                ripples += DeployRipple(fi.x, fi.z, wallTime[0])
                count = b.fighters.size
                if ((b.reserve[t] ?: 0) == 0) {
                    pick = Troop.entries.firstOrNull { (b.reserve[it] ?: 0) > 0 }
                    return false
                }
                return true
            }
            else -> return false
        }
    }

    /** The ground under [at], a point in this screen's coordinates, or null over the tray. */
    fun fieldAt(at: Offset): Ground? {
        val c = screen[0] ?: return null
        return if (at.y >= trayTop) null else cam.ground(at, c.size)
    }

    /** A finger dragging [item] out of the tray: it follows the finger and lands where it lifts, unless that is the tray. */
    fun carried(item: Any, root: Offset?, lifted: Boolean) {
        val at = root?.let { r -> screen[0]?.let { it.windowToLocal(r) } }
        if (!lifted) {
            if (carry == null) kw.light()
            carry = item
            carryAt = at
            return
        }
        carry = null
        carryAt = null
        val g = at?.let(::fieldAt) ?: return
        when (item) {
            is Troop -> { pick = item; spell = null; send(g, streaming = false) }
            is Spell -> { spell = item; send(g, streaming = false) }
        }
    }

    // The structures, as they stand, and every fighter that has been on the field.
    val razedNow = razed.toMap()
    val sprungNow = sprung.toMap()
    val scene = remember(razedNow, sprungNow, count) { battleScene(b, razedNow, sprungNow, count, defence, (f.target ?: f.outpost)?.ground) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { screen[0] = it }) {
        IsoStage(
            cam, scene, Modifier.fillMaxSize(),
            onFrame = { nanos, poses ->
                val t = nanos / 1e9f
                val dt = if (clock[0] == 0f) 0f else (t - clock[0]).coerceAtMost(0.1f)
                clock[0] = t
                wallTime[0] += dt
                if (stream.on && !ending) {
                    var due = stream.due(dt)
                    while (due-- > 0 && stream.on) {
                        val g = holdAt[0]
                        if (g == null || !send(g, streaming = true)) stream.stop()
                    }
                }
                if (started && !b.ended && !ending) {
                    // A hit stop: the fight holds for a moment when the main building falls.
                    if (fx.hold > 0f) fx.hold -= dt else clock[1] += dt * (if (fast) 2f else 1f)
                    while (clock[1] >= Battle.DT && !b.ended && fx.hold <= 0f) {
                        clock[1] -= Battle.DT
                        for (fi in b.fighters) tracks.getOrPut(fi.id) { Track(fi.x, fi.z) }.let { it.px = fi.x; it.pz = fi.z }
                        fx.before()
                        b.step()
                        fx.after(b.events)
                        for (e in b.events) {
                            // A broken wall tile drops stones; a building comes down with a crash.
                            if (e is BattleEvent.Razed && b.structures[e.id].site.wall) Audio.play(Sfx.Stone, 0.6f)
                            else if (e is BattleEvent.Fell) b.fighters.firstOrNull { it.id == e.id }?.let { Audio.play(Cues.fell(it.kind, e.side)) }
                            else Cues.battle(e)?.let {
                                Audio.play(it)
                                if (it == Sfx.ArrowShot) Audio.playLater(Sfx.ArrowHit, 320)
                            }
                            if (e is BattleEvent.Razed && b.structures[e.id].site.main) kw.firm()
                            if (e is BattleEvent.Razed && !defence) {
                                val stars = b.result().stars
                                if (stars > chimed[0]) { chimed[0] = stars; Audio.playLater(Cues.star(stars), 250); haptics.performHapticFeedback(HapticFeedbackType.Confirm) }
                            }
                            when (e) {
                                is BattleEvent.Razed -> razed[e.id] = true
                                is BattleEvent.Fell -> tracks[e.id]?.diedAt = fx.fallsAt(e.id)
                                is BattleEvent.Sprung -> { sprung[e.index] = true; flashes += Flash(e, b.time) }
                                else -> flashes += Flash(e, b.time)
                            }
                        }
                        if (b.fighters.size != count) count = b.fighters.size
                    }
                }
                // Also after a retreat, which ends the battle between ticks.
                if (started && b.ended && f.result == null) {
                    if (b.retreated) vm.settleFight()
                    else {
                        endWait[0] += dt
                        if (endWait[0] >= 0.9f) vm.settleFight()
                    }
                }
                val a = if (b.ended) 1f else alpha()
                val simTime = b.time + endWait[0]
                fx.frame(simTime + a * Battle.DT)
                for (i in 0 until minOf(count, b.fighters.size)) b.fighters[i].let { place(poses, it, tracks[it.id], a, simTime, t) }
                flashes.removeAll { simTime - it.at > 0.6f }
                ripples.removeAll { wallTime[0] - it.at > 0.45f }
                tick++
            },
            onTap = { _, _, g -> send(g, streaming = false) },
            onHold = if (defence) null else { g ->
                val was = holdAt[0]
                holdAt[0] = g
                when {
                    g == null -> stream.stop()
                    was != null || b.ended || ending -> {}
                    // A spell is cast once, however long the finger stays.
                    spell != null -> send(g, streaming = false)
                    else -> {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        stream.start()
                    }
                }
            },
            fx = fx.out,
            overlay = { size -> Overlay(b, cam, size, tracks, flashes, ripples, holdAt[0] ?: carryAt?.let(::fieldAt), wallTime[0], blockedFlashAt[0], tick, started, ::alpha) },
        )

        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            TopBar(f, b, tick, defence)
            Spacer(Modifier.weight(1f))
            hint?.let {
                Tip(it, Modifier.padding(16.dp))
                LaunchedEffect(it) { kotlinx.coroutines.delay(2500); hint = null }
            }
            if (f.result == null) {
                if (defence) DefenceBar(b, tick, fast, onFast = { fast = !fast }, onLeave = { b.retreat() })
                else if (ending) EndConfirm(b, onKeep = { ending = false }, onEnd = { ending = false; b.retreat() })
                else Box(Modifier.onGloballyPositioned { c -> screen[0]?.let { trayTop = it.localPositionOf(c, Offset.Zero).y } }) {
                    DeployBar(
                        b, tick, pick, started, fast, onPick = { pick = it; spell = null }, onFast = { fast = !fast },
                        onEnd = { if (started) end() else vm.closeFight() },
                        spell = spell, onSpell = { spell = if (spell == it) null else it; if (spell != null) hint = "Tap the field to cast the ${it.label.lowercase()}" },
                        onCarry = ::carried,
                    )
                }
            }
        }
        // What is dragged rides a little above the finger, so the finger does not hide it.
        val dragged = carry
        val at = carryAt
        if (dragged != null && at != null) {
            val icon = (dragged as? Troop)?.icon ?: (dragged as? Spell)?.icon
            if (icon != null) KwIconImage(
                icon, 52.dp,
                Modifier.offset { IntOffset((at.x - 26.dp.toPx()).roundToInt(), (at.y - 96.dp.toPx()).roundToInt()) }
                    .graphicsLayer { alpha = if (fieldAt(at) == null) 0.5f else 1f },
            )
        }
        AnimatedVisibility(f.result != null, enter = fadeIn(tween(400)) + scaleIn(initialScale = 0.92f), exit = fadeOut()) {
            ResultCard(vm, f, back)
        }
    }
}

/**
 * The field in the colours of [ground], its structures (rubble where they fell) and the first
 * [count] fighters as actors.
 */
internal fun battleScene(b: Battle, razed: Map<Int, Boolean>, sprung: Map<Int, Boolean>, count: Int, defence: Boolean, ground: Terrain?): Scene {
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
    // The owner sees the traps; the raiders walk on as if they were not there.
    for ((i, t) in b.traps.withIndex()) g.model("trap:$i", if (sprung[i] == true) t.kind.sprungModel else t.kind.model, t.x + 0.5f, 0f, t.z + 0.5f)
    val actors = b.fighters.take(count).map { Actor(it.id, Models.unit(it.kind)) }
    val woods = if (b.ring > 0) Forest(b.field - 2 * b.ring, b.field) else null
    return Scene(g.items, actors, woods, ground = ground?.key, fps = Scene.BATTLE_FPS)
}

/** Moves a fighter between ticks: walking, fighting or standing; a fall tips it over and sinks it. */
private fun place(poses: Poses, f: Fighter, tr: Track?, a: Float, time: Float, wall: Float) {
    val x = if (tr == null) f.x else tr.px + (f.x - tr.px) * a
    val z = if (tr == null) f.z else tr.pz + (f.z - tr.pz) * a
    val yaw = Math.toDegrees(f.facing.toDouble()).toFloat()
    if (!f.alive) {
        // A fighter killed by an arrow falls when the arrow lands, a moment after the tick.
        val since = maxOf(time - (tr?.diedAt ?: time), 0f)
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
    ripples: List<DeployRipple>,
    holdAt: Ground?,
    now: Float,
    blockedFlashAt: Float,
    tick: Int,
    started: Boolean,
    alpha: () -> Float,
) {
    Canvas(Modifier.fillMaxSize()) {
        @Suppress("UNUSED_EXPRESSION") tick
        val a = if (b.ended) 1f else alpha()
        fun at(x: Float, y: Float, z: Float) = cam.screen(x, y, z, size)
        fun groundRing(cx: Float, cz: Float, r: Float, y: Float = 0.04f, segs: Int = 24): Path {
            val path = Path()
            for (i in 0..segs) {
                val ang = i.toFloat() / segs * 2f * Math.PI.toFloat()
                val p = at(cx + cos(ang) * r, y, cz + sin(ang) * r)
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            return path
        }
        // Where troops may not land, until the owner has sent some in.
        if (!b.isDefence && !b.ended) {
            val baseAlpha = if (started) 0.05f else 0.13f
            val blockedAge = now - blockedFlashAt
            val blockedBoost = if (blockedFlashAt >= 0f && blockedAge in 0f..0.45f) 1f - blockedAge / 0.45f else 0f
            val clearanceAlpha = baseAlpha + (0.22f - baseAlpha) * blockedBoost
            for (s in b.structures) if (s.alive && !s.site.wall) {
                drawPath(groundRing(s.x, s.z, s.radius + Battle.DEPLOY_CLEARANCE, y = 0f), KwColors.CloseHi.copy(alpha = clearanceAlpha))
            }
        }
        val unit = size.height / (cam.view.halfHeight * 2f)
        // Brief expanding ground ripples where troops deploy.
        for (rp in ripples) {
            val k = ((now - rp.at) / 0.45f).coerceIn(0f, 1f)
            val ring = groundRing(rp.x, rp.z, 0.25f + k * 0.75f)
            drawPath(ring, KwColors.GoldHi.copy(alpha = 0.18f * (1f - k)))
            drawPath(ring, KwColors.GoldHi.copy(alpha = 0.75f * (1f - k)), style = Stroke(unit * 0.055f))
        }
        // Subtle pulsing ground ring under a held finger while streaming troops.
        if (!b.isDefence && !b.ended && holdAt != null) {
            val pulse = 0.5f + 0.5f * sin(now * 8f)
            val tint = if (b.canDeploy(holdAt.x, holdAt.z)) KwColors.GoldHi else KwColors.CloseHi
            val ring = groundRing(holdAt.x, holdAt.z, 0.45f + 0.12f * pulse)
            drawPath(ring, tint.copy(alpha = 0.12f + 0.08f * pulse))
            drawPath(ring, tint.copy(alpha = 0.55f + 0.25f * pulse), style = Stroke(unit * 0.06f))
        }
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
            bar(at(s.x, if (s.site.wall) 0.9f else 2.1f, s.z), unit * s.site.size * 0.7f, s.hp.toFloat() / s.site.hp, KwColors.CloseHi)
        }
        for (f in b.fighters) if (f.alive && f.hp < f.maxHp) {
            val tr = tracks[f.id]
            val x = if (tr == null) f.x else tr.px + (f.x - tr.px) * a
            val z = if (tr == null) f.z else tr.pz + (f.z - tr.pz) * a
            bar(at(x, Models.height(f.kind) + 0.3f, z), unit * 0.5f, f.hp.toFloat() / f.maxHp, if (f.side == Side.Attack) Color(0xFFA7D65A) else KwColors.CloseHi)
        }
        for (fl in flashes) {
            val age = b.time + a * Battle.DT - fl.at
            when (val e = fl.e) {
                is BattleEvent.Shot -> {
                    val u = (age / 0.35f).coerceIn(0f, 1f)
                    if (e.mortar) {
                        if (u < 1f) {
                            val x = e.fromX + (e.toX - e.fromX) * u
                            val z = e.fromZ + (e.toZ - e.fromZ) * u
                            val y = e.fromY + (0.2f - e.fromY) * u + sin(u * Math.PI.toFloat()) * 1.5f
                            val head = at(x, y, z)
                            val u2 = (u - 0.12f).coerceAtLeast(0f)
                            val tail = at(e.fromX + (e.toX - e.fromX) * u2, e.fromY + (0.2f - e.fromY) * u2 + sin(u2 * Math.PI.toFloat()) * 1.5f, e.fromZ + (e.toZ - e.fromZ) * u2)
                            drawLine(Color(0xFFFF8A3D).copy(alpha = 0.7f), tail, head, strokeWidth = unit * 0.08f)
                            drawCircle(Color(0xFFFF7A29).copy(alpha = 0.4f), unit * 0.24f, head)
                            drawCircle(Color(0xFFFF8A3D), unit * 0.14f, head)
                            drawCircle(Color(0xFFFFE58A), unit * 0.075f, head)
                        }
                        if (u > 0.75f) {
                            val su = ((age - 0.35f * 0.75f) / (0.6f - 0.35f * 0.75f)).coerceIn(0f, 1f)
                            val land = at(e.toX, 0.1f, e.toZ)
                            drawCircle(Color(0xFFFF8A3D).copy(alpha = 0.35f * (1f - su)), unit * (0.25f + 1.15f * su), land)
                            drawCircle(Color(0xFFFFD27A).copy(alpha = 0.85f * (1f - su)), unit * (0.3f + 1.25f * su), land, style = Stroke(unit * 0.07f))
                        }
                    } else if (u < 1f) {
                        val x = e.fromX + (e.toX - e.fromX) * u
                        val z = e.fromZ + (e.toZ - e.fromZ) * u
                        val y = e.fromY + (0.5f - e.fromY) * u + sin(u * Math.PI.toFloat()) * 0.6f
                        val head = at(x, y, z)
                        val u2 = (u - 0.12f).coerceAtLeast(0f)
                        val tail = at(e.fromX + (e.toX - e.fromX) * u2, e.fromY + (0.5f - e.fromY) * u2 + sin(u2 * Math.PI.toFloat()) * 0.6f, e.fromZ + (e.toZ - e.fromZ) * u2)
                        val tint = if ((e.by?.web ?: 0f) > 0f) Color(0xFFC4A0F8) else KwColors.BronzeHi
                        drawLine(tint, tail, head, strokeWidth = unit * 0.06f)
                    }
                }
                // A Lantern Wisp mends nearby allies in a rising teal-gold halo.
                is BattleEvent.Heal -> {
                    val k = (age / 0.6f).coerceIn(0f, 1f)
                    val p = at(e.x, 0.25f + k * 0.85f, e.z)
                    val r = unit * (0.35f + k * 0.75f)
                    drawCircle(Color(0xFF5EEAD4).copy(alpha = 0.32f * (1f - k)), r * 0.85f, p)
                    drawCircle(Color(0xFF7CE8C8).copy(alpha = 0.85f * (1f - k)), r, p, style = Stroke(unit * 0.07f))
                    drawCircle(Color(0xFFFFDF85).copy(alpha = 0.75f * (1f - k)), r * 0.65f, p, style = Stroke(unit * 0.045f))
                }
                is BattleEvent.Blow -> if (age < 0.18f) {
                    val p = at(e.x, 0.5f, e.z)
                    drawCircle(Color.White.copy(alpha = 0.85f * (1 - age / 0.18f)), unit * (0.08f + age), p, style = Stroke(unit * 0.05f))
                }
                // A rally rings out gold round the Keeper.
                is BattleEvent.Rallied -> {
                    val k = (age / 0.6f).coerceIn(0f, 1f)
                    drawCircle(KwColors.BronzeHi.copy(alpha = 0.8f * (1 - k)), unit * (0.4f + k * 2.6f), at(e.x, 0.1f, e.z), style = Stroke(unit * 0.08f))
                }
                is BattleEvent.Cast -> {
                    val k = (age / 0.6f).coerceIn(0f, 1f)
                    val p = at(e.x, 0.1f, e.z)
                    when (e.spell) {
                        Spell.Burst -> {
                            drawCircle(Color(0xFFFF8A3D).copy(alpha = 0.55f * (1 - k)), unit * Spells.BURST_RADIUS * (0.4f + 0.6f * k), p)
                            drawCircle(Color(0xFFFFD27A).copy(alpha = 0.9f * (1 - k)), unit * Spells.BURST_RADIUS, p, style = Stroke(unit * 0.08f))
                        }
                        Spell.Rally -> drawCircle(KwColors.BronzeHi.copy(alpha = 0.7f * (1 - k)), unit * (1f + k * 6f), p, style = Stroke(unit * 0.1f))
                        Spell.Lift -> drawCircle(Color(0xFFDDEBFF).copy(alpha = 0.6f * (1 - k)), unit * (1f + k * 8f), p, style = Stroke(unit * 0.14f))
                    }
                }
                // A spike pit snaps shut in a ring of splinters; a fire jar bursts in flame.
                is BattleEvent.Sprung -> {
                    val k = (age / 0.5f).coerceIn(0f, 1f)
                    val p = at(e.x, 0.1f, e.z)
                    if (e.kind.radius > 0f) {
                        drawCircle(Color(0xFFFF8A3D).copy(alpha = 0.6f * (1 - k)), unit * e.kind.radius * (0.3f + 0.7f * k), p)
                        drawCircle(Color(0xFFFFD27A).copy(alpha = 0.9f * (1 - k)), unit * e.kind.radius, p, style = Stroke(unit * 0.07f))
                    } else drawCircle(KwColors.BronzeHi.copy(alpha = 0.9f * (1 - k)), unit * (0.2f + 0.5f * k), p, style = Stroke(unit * 0.08f))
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
internal fun TopBar(f: Fight, b: Battle, tick: Int, defence: Boolean) {
    @Suppress("UNUSED_EXPRESSION") tick
    val r = b.result()
    FramedPanel(Modifier.padding(16.dp).fillMaxWidth(), style = PanelStyle.Wood, contentPadding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(f.target?.name ?: f.outpost?.let { "Defence · ${it.name}" } ?: "Defence", style = Kw.type.title.copy(color = KwColors.LightWarm), maxLines = 1)
                val left = (b.limit - b.time).toInt().coerceAtLeast(0)
                val clock = "${left / 60}:${(left % 60).toString().padStart(2, '0')}"
                BasicText(
                    if (defence) (if (f.outpost != null) "Hold the outpost" else "Hold the Hearth") + " · $clock" else "${(r.destroyed * 100).toInt()}% destroyed · $clock",
                    style = Kw.type.bodySmall.copy(color = KwColors.Soft),
                )
            }
            if (!defence) StarRating(r.stars, size = 24.dp)
        }
    }
}

/** A line of help over the scene, on dark wood so it reads over grass and cloud. */
@Composable
private fun Tip(text: String, modifier: Modifier = Modifier) {
    FramedPanel(modifier.fillMaxWidth(), style = PanelStyle.Wood, contentPadding = 10.dp) {
        BasicText(text, style = Kw.type.body.copy(color = KwColors.LightCream))
    }
}

/**
 * The attack's bar: one small square tile per troop and spell on one row, so most of the field
 * stays in view. Tiles stay big enough to hit mid-battle ([MIN_TILE]); when they do not all fit,
 * the row scrolls, fades out at the edge that has more, and brings the picked tile into view. The
 * picked one is raised in a gold ring and its name shows above the bar for a moment, so a new
 * player learns the icons.
 */
@Composable
internal fun DeployBar(
    b: Battle,
    tick: Int,
    pick: Troop?,
    started: Boolean,
    fast: Boolean,
    onPick: (Troop) -> Unit,
    onFast: () -> Unit,
    onEnd: () -> Unit,
    spell: Spell? = null,
    onSpell: (Spell) -> Unit = {},
    /** A troop or spell dragged out of the bar: where the finger is in window coordinates, then its lift. */
    onCarry: ((Any, Offset?, Boolean) -> Unit)? = null,
) {
    @Suppress("UNUSED_EXPRESSION") tick
    val troops = Troop.entries.filter { (b.reserve[it] ?: 0) > 0 || b.fighters.any { f -> f.troop == it } }
    // A spell stays as an empty tile once cast, as a troop does once all are sent in.
    val spells = Spell.entries.filter { it in b.spells }
    val name = spell?.label ?: pick?.let { "${it.plural.capitalised()} · ${b.reserve[it] ?: 0} left" }
    var named by remember { mutableStateOf(true) }
    LaunchedEffect(pick, spell) {
        named = true
        kotlinx.coroutines.delay(1800)
        named = false
    }
    Column(Modifier.padding(horizontal = 6.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (!started) Tip("Pick a troop and tap the grass, or drag it onto the grass, to send one in. Hold your finger down to keep them coming.", Modifier.padding(bottom = 8.dp))
        AnimatedVisibility(named && name != null, enter = fadeIn(tween(150)), exit = fadeOut(tween(400))) {
            FramedPanel(Modifier.padding(bottom = 6.dp), style = PanelStyle.Wood, contentPadding = 6.dp) {
                BasicText(name.orEmpty(), Modifier.padding(horizontal = 6.dp), style = Kw.type.bodySmall.copy(color = KwColors.LightCream))
            }
        }
        FramedPanel(Modifier.fillMaxWidth(), contentPadding = 6.dp) {
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val n = (troops.size + spells.size).coerceAtLeast(1)
                val split = troops.isNotEmpty() && spells.isNotEmpty()
                // The gaps, the divider and the row's own edge, which leaves room for the picked tile's ring.
                val room = maxWidth - TILE_GAP * (n - 1 + if (split) 2 else 0) - (if (split) 2.dp else 0.dp) - EDGE * 2
                val tile = (room / n).coerceIn(MIN_TILE, MAX_TILE)
                val scroll = rememberScrollState()
                Row(
                    Modifier.fadedEdges(scroll).horizontalScroll(scroll).padding(horizontal = EDGE),
                    horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (t in troops) {
                        val left = b.reserve[t] ?: 0
                        PickTile(
                            t.icon, left, pick == t, tile, t.plural.capitalised(), "Send ${t.plural}", if (left > 0) Sfx.Tab else Sfx.Error,
                            onCarry = if (left > 0 && onCarry != null) { at, lifted -> onCarry(t, at, lifted) } else null,
                        ) {
                            if (left > 0) onPick(t)
                        }
                    }
                    if (split) Box(Modifier.width(2.dp).height(tile * 0.7f).background(KwColors.RowLine, RoundedCornerShape(1.dp)))
                    for (sp in spells) {
                        val left = b.spells[sp] ?: 0
                        PickTile(
                            sp.icon, left, spell == sp, tile, sp.label, "Cast ${sp.label.lowercase()}", if (left > 0) Sfx.Tab else Sfx.Error,
                            onCarry = if (left > 0 && onCarry != null) { at, lifted -> onCarry(sp, at, lifted) } else null,
                        ) {
                            if (left > 0) onSpell(sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KwButton(if (started) "End attack" else "Leave", onEnd, Modifier.weight(1f), tone = ButtonTone.Gold, size = ButtonSize.Small)
                KwButton(speedLabel(fast), onFast, Modifier.weight(1f), tone = ButtonTone.Gold, size = ButtonSize.Small)
            }
        }
    }
}

/**
 * The speed button toggles between normal and double speed. It names the speed in words: the
 * button font has no "×", and the one Android drew in its place sat small and low.
 */
internal fun speedLabel(fast: Boolean) = if (fast) "Speed: double" else "Speed: normal"

/** The attacking troops still alive on the field. */
internal fun onField(b: Battle): Int = b.fighters.count { it.alive && it.side == Side.Attack && it.troop != null }

/**
 * Asks before an attack ends with troops still fighting: troops sent in never come back
 * ([BattleResult.spent]), so ending now gives up the ones on the field. Those still in camp stay.
 */
@Composable
internal fun EndConfirm(b: Battle, onKeep: () -> Unit, onEnd: () -> Unit) {
    val out = onField(b)
    val home = b.reserve.values.sum()
    Column(Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
        FramedPanel(Modifier.fillMaxWidth(), contentPadding = 12.dp) {
            BasicText("End the attack?", Modifier.fillMaxWidth(), style = Kw.type.title.copy(color = KwColors.Ink, textAlign = TextAlign.Center))
            Note(
                (if (out == 1) "The troop on the field will not come back." else "The $out troops on the field will not come back.") +
                    if (home > 0) " The $home you have not sent stay in camp." else "",
                Modifier.padding(top = 6.dp).fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Ending gives up the troops on the field, so it is the quiet word and fighting on is the button.
                GhostButton("End it", onEnd, color = KwColors.InkMuted)
                KwButton("Keep fighting", onKeep, Modifier.weight(1f), size = ButtonSize.Small)
            }
        }
    }
}

/** Tiles grow to fill the bar up to this size. */
private val MAX_TILE = 48.dp

/** Tiles shrink to fit every troop and spell on one row down to this size, which a thumb still hits mid-battle; past it the row scrolls. */
private val MIN_TILE = 44.dp
private val TILE_GAP = 4.dp
private val EDGE = 4.dp
private val FADE = 28.dp

/** Fades a scrolling row out at each edge that has more to show, so a cut-off tile reads as more. */
private fun Modifier.fadedEdges(scroll: ScrollState): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val f = FADE.toPx()
            if (scroll.value > 0) {
                drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), 0f, f), size = Size(f, size.height), blendMode = BlendMode.DstIn)
            }
            if (scroll.value < scroll.maxValue) {
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), size.width - f, size.width),
                    topLeft = Offset(size.width - f, 0f), size = Size(f, size.height), blendMode = BlendMode.DstIn,
                )
            }
        }

/**
 * One square tile of the attack's bar: [icon] with how many are [left] on a badge. A picked tile
 * sits raised in a gold ring; an empty one is greyed. [label] is what a screen reader says.
 */
@Composable
private fun PickTile(
    icon: KwIcon,
    left: Int,
    on: Boolean,
    size: Dp,
    label: String,
    action: String,
    sound: Sfx,
    onCarry: ((Offset?, Boolean) -> Unit)? = null,
    onClick: () -> Unit,
) {
    val lift = if (on) 4.dp else 0.dp
    val view = remember { BringIntoViewRequester() }
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val carryNow by rememberUpdatedState(onCarry)
    // The picked tile scrolls into view, as after a troop runs out and the next one is picked.
    if (on) LaunchedEffect(Unit) {
        withFrameNanos { }
        view.bringIntoView()
    }
    Box(
        Modifier.size(size, size + 6.dp)
            .bringIntoViewRequester(view)
            .semantics(mergeDescendants = true) {
                contentDescription = "$label, $left left"
                selected = on
            }
            .kwClickable(role = Role.RadioButton, onClickLabel = action, depth = 0.92f, sound = sound, onClick = onClick)
            .onGloballyPositioned { coords[0] = it }
            .pointerInput(onCarry != null) {
                if (onCarry == null) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    // The bar's row scrolls sideways, so only a finger that leaves upward drags the tile out.
                    while (true) {
                        val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                        if (!c.pressed || c.isConsumed) return@awaitEachGesture
                        val d = c.position - down.position
                        if (-d.y > viewConfiguration.touchSlop && -d.y > abs(d.x)) { c.consume(); break }
                        if (d.getDistance() > viewConfiguration.touchSlop) return@awaitEachGesture
                    }
                    fun window(p: Offset) = coords[0]?.localToWindow(p)
                    while (true) {
                        val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                        if (c == null) { carryNow?.invoke(null, true); return@awaitEachGesture }
                        c.consume()
                        carryNow?.invoke(window(c.position), !c.pressed)
                        if (!c.pressed) return@awaitEachGesture
                    }
                }
            },
    ) {
        Box(
            Modifier.align(Alignment.BottomStart).padding(bottom = 2.dp).offset(y = -lift).size(size)
                .kwFrame(
                    Corners(10.dp),
                    if (on) KwBrush.Selected else CssRadial(0.5f, 0.35f, false, listOf(0f to KwColors.RowFill, 1f to Color(0xFFE8CF9C))),
                    rings = if (on) listOf(Ring(2.5.dp, KwColors.GoldHi), Ring(1.dp, KwColors.GoldLo)) else listOf(Ring(1.dp, KwColors.RowLine)),
                    shadows = if (on) listOf(BoxShadow(y = 4.dp, blur = 6.dp, color = Color(0x553A240C))) else emptyList(),
                ),
            contentAlignment = Alignment.Center,
        ) { KwIconImage(icon, size * 0.78f, dull = left == 0) }
        Box(
            Modifier.align(Alignment.BottomEnd).offset(x = 3.dp, y = -lift)
                .kwFrame(
                    Corners(9.dp),
                    if (left > 0) KwBrush.vertical(KwColors.WoodHi, KwColors.Wood) else KwBrush.vertical(KwColors.InkFaint, KwColors.InkFaint),
                    rings = listOf(Ring(1.5.dp, KwColors.BronzeHi)),
                )
                .padding(horizontal = 4.dp),
        ) { BasicText("$left", style = Kw.type.number.copy(fontSize = Kw.type.number.fontSize * 0.72f, color = Color.White)) }
    }
}

@Composable
internal fun DefenceBar(b: Battle, tick: Int, fast: Boolean, onFast: () -> Unit, onLeave: () -> Unit) {
    @Suppress("UNUSED_EXPRESSION") tick
    val raiders = b.fighters.count { it.side == Side.Attack && it.alive }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Tip(
            if (b.time < 3f) Campaign.scoutLine(b.waves, b.edges.size.coerceAtLeast(1)) +
                // Only the daily defence comes from set sides, and no troop fights in it.
                (if (b.edges.isEmpty()) " Your troops hold the outpost." else " Towers, walls and traps hold the Hearth.") + " Nothing here stays broken."
            else if (raiders == 1) "1 raider on the field" else "$raiders raiders on the field",
            Modifier.padding(bottom = 12.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KwButton("Stop", onLeave, Modifier.weight(1f), tone = ButtonTone.Gold, size = ButtonSize.Small)
            KwButton(speedLabel(fast), onFast, Modifier.weight(1f), tone = ButtonTone.Gold, size = ButtonSize.Small)
        }
    }
}

/** After a lost daily defence: the ladder step it fell back to, if it fell. */
private fun fell(f: Fight): String? =
    if (f.ladder.second < f.ladder.first) "The ladder steps back to ${f.ladder.second} of ${Defence.TOP}. Nothing else is taken." else null

/** A defence leaves no damage behind, which a result that counts what stood should say. */
private const val REPAIRED = "Nothing a defence breaks stays broken: the village is already rebuilt."

/**
 * Under the result's title: one short line, then the details as body text. The short line is
 * small caps, which reads badly over more than a line.
 */
internal fun verdict(f: Fight, r: BattleResult): Pair<String, List<String>> {
    val t = f.target
    if (t != null) {
        val what = when {
            r.stars > 0 && t.repeatable -> "The camp is raided"
            r.stars > 0 && Incursions.isOne(t.id) -> "${t.name} broken until Monday"
            r.stars > 0 -> "${t.name} is yours"
            else -> "${t.name} holds"
        }
        return "$what · ${(r.destroyed * 100).toInt()}% destroyed in ${r.seconds} s" to emptyList()
    }
    // The tour's defence pays nothing and takes nothing, so it has no ladder or reward to name.
    if (f.tour) return when {
        f.held -> "Your tower drove them off" to emptyList()
        f.stopped -> "Nothing was lost" to listOf("Tap Defend to try again.")
        else -> "They got through" to listOf("Nothing was lost. Tap Defend to try again.")
    }
    val o = Defence.outcome(f.battle)
    val stood = "${Math.round(o.standing * 100)}% of the village stood"
    return when {
        f.outpost != null && f.held -> "${f.outpost.name} is safe" to listOf("The more of it stood, the more they left behind.")
        f.outpost != null -> "${f.outpost.name} is still yours" to listOf("Try again today, or let them leave at midnight.")
        f.stopped -> "Nothing was paid" to listOfNotNull("Hold the Hearth to the end for today's spoils.", fell(f), REPAIRED)
        !f.held -> "Raiders came from more than one side" to
            listOfNotNull("Spread towers round the village, set air posts and traps, then try again.", fell(f), REPAIRED)
        f.firstToday -> (stood + if (o.whole) " · the Hearth untouched" else "") to listOf(
            "Today's reward and a banner are yours.",
            if (f.ladder.second > f.ladder.first) "Ladder step ${f.ladder.second} of ${Defence.TOP}: the next raiders are stronger and pay more."
            else "The ladder is at its top step.",
            REPAIRED,
        )
        else -> "Today's reward is already paid" to listOf("Come back tomorrow.", REPAIRED)
    }
}

/** "51 food waits at the farm. Tap the pile in the village to collect it." */
internal fun pileNote(s: GameState, piled: Stock): String {
    val parts = piled.parts.map { (r, n) -> "$n ${r.label} at the ${Piles.spot(s, r).label.lowercase()}" }
    val what = if (parts.size == 1) parts[0] else parts.dropLast(1).joinToString(", ") + " and " + parts.last()
    return "Waiting in the piles: $what. Tap a pile in the village to collect it."
}

/**
 * The end of a fight, as the victory and defeat screens: an emblem, the verdict, the stars, then a
 * card with what came home and which troops were spent.
 */
@Composable
fun ResultCard(vm: GameUi, f: Fight, back: String = "Back to the village") {
    val r = f.result ?: return
    val t = f.target
    val won = if (t != null) r.stars > 0 else f.held
    // A win plays once as the screen opens: the emblem stamps down over soft rays, the stars stamp
    // in one by one with a knock each, then the spoils count up from nothing. A loss stays still.
    val cheer = if (won) 1 else 0
    val haptics = rememberKwHaptics()
    val starsAt = KwMotion.Stamp * 2
    // The spoils count up alongside the stars; their icons show from the start.
    val spoilsAt = if (t != null) starsAt else KwMotion.Base
    var raysAt by remember { mutableStateOf(Offset.Zero) }
    var emblemAt by remember { mutableStateOf<Offset?>(null) }
    Box(Modifier.fillMaxSize().background(Backdrop).statusBarsPadding().navigationBarsPadding(), contentAlignment = Alignment.Center) {
        // The rays sit outside the scrolling column, which would clip them.
        KwRays(cheer, emblemAt?.let { it - raysAt }, Modifier.onGloballyPositioned { raysAt = it.positionInRoot() })
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KwIconImage(
                if (t == null) KwIcon.Defend else if (won) KwIcon.Victory else KwIcon.Defeat, 92.dp,
                Modifier.onGloballyPositioned { emblemAt = it.boundsInRoot().center }.kwStamp(cheer, from = 1.35f),
            )
            val title = when {
                t == null -> if (f.held) "Defence held" else if (f.stopped) "Called off" else "Defence lost"
                r.stars > 0 && t.repeatable -> "Raided"
                r.stars > 0 -> "Victory"
                else -> "Driven back"
            }
            BasicText(
                title,
                style = Kw.type.hero.copy(
                    fontSize = Kw.type.hero.fontSize * 0.95f, textAlign = TextAlign.Center,
                    color = if (won) Color(0xFFFFF3D6) else Color(0xFFF0D2C0),
                    shadow = Shadow(if (won) Color(0xFF3A1A0A) else Color(0xFF2A0A0A), Offset(0f, 6f), 0f),
                ),
            )
            val (line, details) = verdict(f, r)
            BasicText(
                line,
                Modifier.padding(top = 4.dp),
                style = Kw.type.section.copy(color = Color(0xFFF2C98A), textAlign = TextAlign.Center),
            )
            for (d in details) BasicText(
                d,
                Modifier.padding(top = 6.dp, start = 8.dp, end = 8.dp),
                style = Kw.type.body.copy(color = KwColors.LightCream, textAlign = TextAlign.Center, shadow = KwTextShadow.OnDark),
            )
            if (t != null) StarRating(
                r.stars, Modifier.padding(top = 8.dp), size = 58.dp, raisedMiddle = true,
                stampAfter = if (won) starsAt else null, onStar = { haptics.firm() },
            )
            val spent = r.spent.filterValues { it > 0 }
            val showCard = !f.paid.isEmpty || (t != null && (spent.isNotEmpty() || r.stars == 0))
            if (showCard) FramedPanel(Modifier.padding(top = 12.dp).fillMaxWidth(), contentPadding = 12.dp) {
                if (!f.paid.isEmpty) {
                    SectionLabel(if (won) "Spoils" else "You keep what you took")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally)) {
                        for ((i, part) in f.paid.parts.withIndex()) {
                            val (res, n) = part
                            val at = spoilsAt + i * KwMotion.Stagger * 3
                            Amount(
                                res.icon, "${countUp(n, cheer, delay = at)}", iconSize = 34.dp, large = true,
                                iconModifier = Modifier.kwPop(cheer, delay = at, growIn = false), textModifier = Modifier.kwHold(cheer, at),
                            )
                        }
                    }
                    if (!f.piled.isEmpty) Note(pileNote(vm.state, f.piled), Modifier.padding(top = 10.dp).fillMaxWidth(), small = true)
                }
                if (t != null && r.stars > 0 && !t.repeatable && !t.tribute.isEmpty) {
                    Spacer(Modifier.height(8.dp))
                    TapRow(null) {
                        KwIconImage(KwIcon.Campaign, 40.dp)
                        RowText("Tribute from now on", "Every day you show up", Modifier.weight(1f))
                        CostRow(t.tribute, null)
                    }
                }
                if (t != null && r.stars == 0) {
                    Spacer(Modifier.height(8.dp))
                    TapRow(null) {
                        KwIconImage(KwIcon.Info, 36.dp)
                        RowText(
                            "What the scouts say",
                            "Held by ${defenders(t)}. " + t.advice.ifEmpty { "Train more troops, or other ones, and try again." },
                            Modifier.weight(1f),
                        )
                    }
                }
                if (t != null && spent.isNotEmpty()) {
                    SectionLabel("Troops spent")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                        for ((k, n) in spent) UnitTile(k.icon, n, size = 60.dp, dark = false)
                    }
                    Note("Train more in the army.", Modifier.padding(top = 8.dp).fillMaxWidth(), small = true)
                }
            }
            KwButton(back, vm::closeFight, Modifier.padding(top = 22.dp).fillMaxWidth(), size = ButtonSize.Large, icon = KwIcon.Flame)
        }
    }
}
