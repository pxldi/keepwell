package app.keepwell.ui.kit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// The kit for rewarding moments: sparks off a kept habit, a stamp that lands and settles, a number
// counting up, a group of rows glowing once, rays behind a won battle's banner and the full-screen
// fanfare for a new Hearth level or a festival. docs/UI.md, under Rewards, has the rules.

/** The colours rewards are drawn in: confetti in the four accents, not only gold. */
object CheerColors {
    val Gold = listOf(KwColors.Sun, Color(0xFFFFE08A), KwColors.Coral)
    val Embers = listOf(KwColors.Coral, KwColors.Sun, Color(0xFFFF9A6B), Color(0xFFFFE08A))
    val Party = listOf(KwColors.Coral, KwColors.Sun, KwColors.Leaf, KwColors.Sky, Color(0xFFB79AF0))
    val Dust = listOf(Color(0xFFF7F1E6), Color(0xFFE6DCCB), KwColors.Card)

    /** A resource's sparks: its bar's two colours and a pale sun. */
    fun of(fill: KwFill) = listOf(fill.top, fill.bottom, KwColors.Sun)
}

/**
 * Counts the times [level] rose while this was composed: 0 until it first does. Every reward
 * modifier here takes such a count as its key, so a thing already earned when it first shows
 * stays still, and each new rise plays once.
 */
@Composable
fun rememberCheer(level: Int): Int {
    // Counted while composing, so the frame that first shows the new level already plays it: a
    // seal never shows at rest for a frame before it stamps.
    val seen = remember { intArrayOf(level, 0) }
    if (level > seen[0]) seen[1]++
    seen[0] = level
    return seen[1]
}

/** [rememberCheer] for something that turns true, such as a habit being kept. */
@Composable
fun rememberCheer(on: Boolean): Int = rememberCheer(if (on) 1 else 0)

/**
 * Haptics in three strengths. They go through the view's haptic feedback, so the system's touch
 * feedback setting turns them off. Reduced motion leaves them on: they are not motion.
 */
class KwHaptics internal constructor(private val h: HapticFeedback) {
    /** A habit kept, a star landing. */
    fun light() = h.performHapticFeedback(HapticFeedbackType.ContextClick)
    /** A building done, a festival starting. */
    fun firm() = h.performHapticFeedback(HapticFeedbackType.Confirm)
    /** An action turned down: a blocked button, a notice that says why. */
    fun reject() = h.performHapticFeedback(HapticFeedbackType.Reject)
    /** The day or a whole routine kept: a heavy knock, then a confirm. */
    suspend fun strong() {
        h.performHapticFeedback(HapticFeedbackType.LongPress)
        delay(140)
        h.performHapticFeedback(HapticFeedbackType.Confirm)
    }
}

@Composable
fun rememberKwHaptics(): KwHaptics {
    val h = LocalHapticFeedback.current
    return remember(h) { KwHaptics(h) }
}

/** How the motes of a burst look and move. */
enum class BurstStyle {
    /** Round sparks with a soft halo that fly out and drop a little. */
    Sparks,
    /** Oval petals that turn as they drift down. */
    Petals,
    /** A thin ring and a few dots, for a resource arriving at its bar. */
    Sparkle,
    /** Pale puffs that spread flat over the ground and swell as they fade. */
    Dust,
    /** Embers that rise in a narrow cone. */
    Flame,
}

private class Mote(val dx: Float, val dy: Float, val size: Float, val color: Color, val spin: Float, val delay: Float)

private fun motes(seed: Int, count: Int, colors: List<Color>, style: BurstStyle): List<Mote> {
    val r = Random(seed)
    return List(count) { i ->
        val a = when (style) {
            BurstStyle.Flame -> -PI / 2 + (r.nextDouble() - 0.5) * 1.3
            else -> (i + r.nextDouble() * 0.7) / count * 2 * PI
        }
        val v = 0.55f + 0.45f * r.nextFloat()
        // Dust spreads over the ground, which the village camera sees at a slant.
        val flat = if (style == BurstStyle.Dust) 0.5f else 1f
        Mote(cos(a).toFloat() * v, sin(a).toFloat() * v * flat, 0.7f + 0.6f * r.nextFloat(), colors[i % colors.size], r.nextFloat() - 0.5f, r.nextFloat() * 0.18f)
    }
}

/** Draws [motes] at [p] (0 to 1 over the burst) round [centre], flying up to [reach] px, [dot] px across. */
private fun DrawScope.drawMotes(motes: List<Mote>, style: BurstStyle, p: Float, centre: Offset, reach: Float, dot: Float) {
    if (style == BurstStyle.Sparkle) {
        val out = 1f - (1f - p) * (1f - p)
        drawCircle(KwColors.Sun.copy(alpha = 0.7f * (1f - p)), reach * 0.75f * out, centre, style = Stroke(dot * 0.45f))
    }
    for (m in motes) {
        val q = ((p - m.delay) / (1f - m.delay)).coerceIn(0f, 1f)
        if (q <= 0f || q >= 1f) continue
        val out = 1f - (1f - q) * (1f - q) * (1f - q)
        val drift = when (style) {
            BurstStyle.Sparks -> 0.35f
            BurstStyle.Petals -> 0.6f
            BurstStyle.Flame -> -0.45f
            BurstStyle.Dust -> -0.12f
            BurstStyle.Sparkle -> 0f
        } * q * q * reach
        val at = Offset(centre.x + m.dx * reach * out, centre.y + m.dy * reach * out + drift)
        val fade = if (q < 0.5f) 1f else 1f - (q - 0.5f) / 0.5f
        val s = dot * m.size * when (style) {
            BurstStyle.Dust -> 1.6f + 2.2f * q
            BurstStyle.Petals -> 1f
            else -> 1f - 0.5f * q
        }
        when (style) {
            BurstStyle.Petals -> rotate(m.spin * 300f * q + m.dx * 60f, at) {
                drawOval(m.color.copy(alpha = fade), Offset(at.x - s * 1.4f, at.y - s * 0.75f), Size(s * 2.8f, s * 1.5f))
            }
            BurstStyle.Dust -> drawCircle(m.color.copy(alpha = 0.5f * fade), s, at)
            else -> {
                drawCircle(m.color.copy(alpha = 0.28f * fade), s * 2.3f, at)
                drawCircle(m.color.copy(alpha = fade), s, at)
            }
        }
    }
}

/**
 * A small burst of [count] motes from the middle of the thing each time [key] rises above 0
 * (see [rememberCheer]). The motes fly past the thing's edges, so nothing between it and the
 * screen should clip.
 */
fun Modifier.kwBurst(
    key: Int,
    colors: List<Color>,
    style: BurstStyle = BurstStyle.Sparks,
    count: Int = 9,
    reach: Dp = 34.dp,
    delay: Int = 0,
    ms: Int = KwMotion.Burst,
): Modifier = composed {
    if (kwReducedMotion()) return@composed this
    val p = remember { Animatable(1f) }
    val shape = remember(key, count, style) { motes(key * 7919 + count, count, colors, style) }
    LaunchedEffect(key) {
        if (key == 0) return@LaunchedEffect
        p.snapTo(0f)
        p.animateTo(1f, tween(ms, delay, LinearEasing))
    }
    drawWithContent {
        drawContent()
        // Before its delay the burst sits at 0, where no mote has left yet.
        if (p.value < 1f) drawMotes(shape, style, p.value, center, reach.toPx(), 3.dp.toPx() * (reach / 34.dp).coerceIn(0.6f, 1.4f))
    }
}

/**
 * A burst that plays once where [at] says, in the coordinates of the box it is drawn in, then
 * calls [onDone]. For bursts that belong to no single component: dust round a building, a sparkle
 * where a flight lands. [at] is read every frame, so it can follow a moving camera.
 */
@Composable
fun BurstAt(
    seed: Int,
    colors: List<Color>,
    style: BurstStyle,
    modifier: Modifier = Modifier,
    count: Int = 8,
    reach: Dp = 34.dp,
    ms: Int = KwMotion.Burst,
    onDone: () -> Unit = {},
    at: DrawScope.() -> Offset,
) {
    val p = remember { Animatable(0f) }
    val shape = remember(seed) { motes(seed, count, colors, style) }
    LaunchedEffect(Unit) {
        p.animateTo(1f, tween(ms, easing = LinearEasing))
        onDone()
    }
    Canvas(modifier.fillMaxSize()) {
        if (p.value < 1f) drawMotes(shape, style, p.value, at(), reach.toPx(), 3.dp.toPx() * (reach / 34.dp).coerceIn(0.6f, 1.4f))
    }
}

/**
 * A stamp: each time [key] rises the thing drops onto the page from [from] times its size,
 * squashes as it lands and settles on a spring with one small rebound. [onLand] runs as it
 * lands, for a haptic. With [key] above 0 on the first composition the thing starts hidden and
 * stamps in after [delay], as stars on a result screen do.
 */
fun Modifier.kwStamp(key: Int, from: Float = 1.7f, delay: Int = 0, onLand: (() -> Unit)? = null): Modifier = composed {
    val reduced = kwReducedMotion()
    val drop = remember { Animatable(1f) }
    val squash = remember { Animatable(0f) }
    val seen = remember { Animatable(if (key > 0 && !reduced) 0f else 1f) }
    // The key the effect last took up. Until it takes up a new one the thing stays hidden, so the
    // frame the key rises on does not show it at rest.
    val taken = remember { intArrayOf(if (key > 0) -1 else key) }
    LaunchedEffect(key) {
        if (key == 0) return@LaunchedEffect
        if (reduced) {
            delay(delay.toLong())
            onLand?.invoke()
            return@LaunchedEffect
        }
        seen.snapTo(0f)
        drop.snapTo(from)
        taken[0] = key
        delay(delay.toLong())
        launch { seen.animateTo(1f, tween(KwMotion.Stamp / 2)) }
        // It falls faster as it nears the page.
        drop.animateTo(1f, tween(KwMotion.Stamp, easing = KwMotion.Exit))
        onLand?.invoke()
        squash.snapTo(1f)
        squash.animateTo(0f, spring(dampingRatio = 0.38f, stiffness = 700f))
    }
    if (reduced) this else graphicsLayer {
        scaleX = drop.value * (1f + 0.16f * squash.value)
        scaleY = drop.value * (1f - 0.16f * squash.value)
        val a = seen.value
        alpha = if (taken[0] == key) a else 0f
    }
}

/**
 * A bump: the thing swells by [by] and springs back, after [delay]. For a counter landing, a
 * pile taking a gain, an icon arriving. With [key] above 0 on the first composition and
 * [growIn], the thing starts small and pops in; without [growIn] it shows at once and bumps.
 */
fun Modifier.kwPop(key: Int, delay: Int = 0, by: Float = 0.22f, growIn: Boolean = true): Modifier = composed {
    if (kwReducedMotion()) return@composed this
    val s by kwPopScale(key, delay, by, growIn)
    graphicsLayer { scaleX = s; scaleY = s }
}

/** The size [kwPop] gives a thing, for one that something else draws (ui/WorldPin.kt). Reduced motion does not skip it. */
@Composable
fun kwPopScale(key: Int, delay: Int = 0, by: Float = 0.22f, growIn: Boolean = true): State<Float> {
    val s = remember { Animatable(if (key > 0 && growIn) 0f else 1f) }
    LaunchedEffect(key) {
        if (key == 0) return@LaunchedEffect
        if (s.value == 0f) {
            delay(delay.toLong())
            s.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f))
            return@LaunchedEffect
        }
        delay(delay.toLong())
        s.animateTo(1f + by, tween(KwMotion.Fast, easing = KwMotion.Enter))
        s.animateTo(1f, KwMotion.release())
    }
    return s.asState()
}

/**
 * Keeps the thing invisible for [delay] ms each time [key] rises, as a number waiting for its
 * count to begin. With [key] above 0 on the first composition it starts invisible.
 */
fun Modifier.kwHold(key: Int, delay: Int): Modifier = composed {
    if (kwReducedMotion()) return@composed this
    var shown by remember { mutableStateOf(key == 0) }
    LaunchedEffect(key) {
        if (key == 0) return@LaunchedEffect
        shown = false
        delay(delay.toLong())
        shown = true
    }
    graphicsLayer { alpha = if (shown) 1f else 0f }
}

/**
 * A number that counts from [from] to [target] each time [key] rises, after [delay]. With [key]
 * above 0 on the first composition it starts at [from]. Otherwise, and in reduced motion, it is
 * [target].
 */
@Composable
fun countUp(target: Int, key: Int, from: Int = 0, delay: Int = 0, ms: Int = KwMotion.Count): Int {
    val reduced = kwReducedMotion()
    val v = remember { Animatable(if (key > 0 && !reduced) from.toFloat() else target.toFloat()) }
    var taken by remember { mutableIntStateOf(if (key > 0 && !reduced) -1 else key) }
    LaunchedEffect(key, target) {
        if (key == 0 || reduced) { v.snapTo(target.toFloat()); taken = key; return@LaunchedEffect }
        v.snapTo(from.toFloat())
        taken = key
        v.animateTo(target.toFloat(), tween(ms, delay, KwMotion.Move))
    }
    // On the frame the key rises, before the effect starts, the count already shows where it starts from.
    return if (taken != key) from else v.value.roundToInt()
}

/**
 * A warm glow round a group of rows each time [key] rises: a soft halo behind it and a sun-yellow edge
 * over it that come up quickly and fade over [KwMotion.Glow].
 */
fun Modifier.kwGlow(key: Int, color: Color = KwColors.Sun, corner: Dp = KwRadius.Card): Modifier = composed {
    if (kwReducedMotion()) return@composed this
    val a = remember { Animatable(0f) }
    LaunchedEffect(key) {
        if (key == 0) return@LaunchedEffect
        a.snapTo(0f)
        a.animateTo(1f, tween(KwMotion.Base, easing = KwMotion.Enter))
        a.animateTo(0f, tween(KwMotion.Glow - KwMotion.Base, easing = KwMotion.Move))
    }
    drawWithContent {
        val v = a.value
        val r = corner.toPx()
        if (v > 0f) for (i in 3 downTo 0) {
            val grow = i * 4.dp.toPx()
            drawRoundRect(
                color.copy(alpha = v * (0.07f + 0.04f * (3 - i))),
                Offset(-grow, -grow), Size(size.width + 2 * grow, size.height + 2 * grow), CornerRadius(r + grow),
            )
        }
        drawContent()
        if (v > 0f) drawRoundRect(color.copy(alpha = 0.85f * v), size = size, cornerRadius = CornerRadius(r), style = Stroke(2.dp.toPx()))
    }
}

/**
 * Soft rays turning slowly behind a banner, once, over [KwMotion.Rays]. [centre] places them in
 * this canvas's own coordinates; null draws nothing.
 */
@Composable
fun KwRays(key: Int, centre: Offset?, modifier: Modifier = Modifier, color: Color = KwColors.Sun, rays: Int = 14, radius: Dp = 190.dp) {
    if (kwReducedMotion() || key == 0) return
    val t = remember { Animatable(0f) }
    LaunchedEffect(key) {
        t.snapTo(0f)
        t.animateTo(1f, tween(KwMotion.Rays, easing = LinearEasing))
    }
    Canvas(modifier.fillMaxSize()) {
        val p = t.value
        val c = centre ?: return@Canvas
        if (p <= 0f || p >= 1f) return@Canvas
        val fade = minOf(p / 0.2f, 1f) * if (p > 0.55f) 1f - (p - 0.55f) / 0.45f else 1f
        val r = radius.toPx() * (0.55f + 0.45f * (1f - (1f - p) * (1f - p)))
        val brush = Brush.radialGradient(listOf(color.copy(alpha = 0.5f * fade), color.copy(alpha = 0.18f * fade), Color.Transparent), c, r)
        val half = (PI / rays * 0.42).toFloat()
        rotate(p * 24f, c) {
            for (i in 0 until rays) {
                val a = (i * 2 * PI / rays).toFloat()
                val path = Path().apply {
                    moveTo(c.x, c.y)
                    lineTo(c.x + r * cos(a - half), c.y + r * sin(a - half))
                    lineTo(c.x + r * cos(a + half), c.y + r * sin(a + half))
                    close()
                }
                drawPath(path, brush)
            }
        }
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.35f * fade), Color.Transparent), c, r * 0.5f), r * 0.5f, c)
    }
}

/**
 * A one-line toast on a white pill that rises into view each time [key] rises, stays long enough to
 * read and leaves by itself after [KwMotion.Toast].
 */
@Composable
fun KwToast(text: String, icon: KwIcon, key: Int, modifier: Modifier = Modifier) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(key) {
        if (key == 0) return@LaunchedEffect
        shown = true
        delay(KwMotion.Toast.toLong())
        shown = false
    }
    AnimatedVisibility(
        shown, modifier,
        enter = fadeIn(KwMotion.enter()) + slideInVertically(KwMotion.enter()) { it / 2 },
        exit = fadeOut(KwMotion.exit(KwMotion.Base)) + slideOutVertically(KwMotion.exit(KwMotion.Base)) { -it / 2 },
    ) {
        Row(
            Modifier
                .kwFrame(Corners.Circle, KwBrush.Card, shadows = KwShadow.Float)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(start = 8.dp, end = 13.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            KwIconImage(icon, 18.dp)
            BasicText(text, style = Kw.type.label.copy(color = KwColors.Ink))
        }
    }
}

/**
 * The flame that flares beside a habit on a streak: it pops up, throws a few embers and fades
 * within [KwMotion.Burst] plus a beat. Draws nothing until [key] rises.
 */
@Composable
fun FlameFlare(key: Int, modifier: Modifier = Modifier, size: Dp = 26.dp) {
    if (kwReducedMotion() || key == 0) return
    val t = remember { Animatable(0f) }
    LaunchedEffect(key) {
        t.snapTo(0f)
        t.animateTo(1f, tween(KwMotion.Burst + KwMotion.Base, easing = LinearEasing))
    }
    val p = t.value
    if (p >= 1f) return
    KwIconImage(
        KwIcon.Flame, size,
        modifier
            .kwBurst(key, CheerColors.Embers, BurstStyle.Flame, count = 7, reach = 30.dp, delay = 60)
            .graphicsLayer {
                val grow = minOf(p / 0.25f, 1f)
                val s = 0.4f + 0.75f * grow - 0.15f * maxOf(0f, (p - 0.25f) / 0.75f)
                scaleX = s
                scaleY = s * (1f + 0.08f * sin(p * 18f))
                translationY = -10.dp.toPx() * p
                alpha = if (p < 0.65f) 1f else 1f - (p - 0.65f) / 0.35f
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
            },
    )
}

/** What a [KwFanfare] shows: a small kicker, the title, a line under it, and the badge above. */
class Fanfare(val kicker: String, val title: String, val line: String, val badge: @Composable () -> Unit)

/**
 * The full-screen moment for a new Hearth level or a festival. The screen dims a little, embers
 * rise from the bottom, [f]'s badge lands and pulses twice and its card slides up, then it all
 * leaves by itself within [KwMotion.Fanfare] and calls [onDone]. A tap anywhere skips to the end.
 * In reduced motion the card just shows for as long, without embers.
 */
@Composable
fun KwFanfare(f: Fanfare, onDone: () -> Unit, onLand: () -> Unit = {}) {
    val reduced = kwReducedMotion()
    val clock = remember { Animatable(0f) }
    var skip by remember { mutableIntStateOf(0) }
    val end = KwMotion.Fanfare.toFloat()
    val leave = end - 450f
    LaunchedEffect(skip) {
        if (skip > 0) {
            clock.stop()
            if (reduced) { onDone(); return@LaunchedEffect }
            clock.snapTo(maxOf(clock.value, leave))
            clock.animateTo(end, tween(((end - clock.value) / 2f).toInt(), easing = LinearEasing))
            onDone()
            return@LaunchedEffect
        }
        if (reduced) {
            clock.snapTo(1000f)
            onLand()
            delay(KwMotion.Fanfare.toLong())
            onDone()
            return@LaunchedEffect
        }
        launch { delay(380); onLand() }
        clock.animateTo(end, tween(KwMotion.Fanfare, easing = LinearEasing))
        onDone()
    }
    val embers = remember { List(22) { Random(it * 131 + 7).let { r -> Ember(r) } } }
    fun phase(t: Float, from: Float, ms: Float) = ((t - from) / ms).coerceIn(0f, 1f)
    Box(
        Modifier
            .fillMaxSize()
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Skip") { skip++ }
            .clearAndSetSemantics { contentDescription = "${f.kicker}. ${f.title}. ${f.line}"; liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val t = clock.value
            val inn = KwMotion.Enter.transform(phase(t, 0f, 300f))
            val out = phase(t, leave, 450f)
            val dim = inn * (1f - out)
            drawRect(Brush.verticalGradient(0f to KwColors.Shade.copy(alpha = 0.3f), 1f to KwColors.Shade.copy(alpha = 0.6f)), alpha = dim)
            if (reduced) return@Canvas
            for (e in embers) {
                val q = phase(t, e.start, e.life)
                if (q <= 0f || q >= 1f) continue
                val x = e.x * size.width + sin(q * 6f + e.phase) * e.sway.dp.toPx()
                val y = size.height + 12.dp.toPx() - q * size.height * e.rise
                val a = minOf(q / 0.15f, 1f) * (if (q > 0.6f) 1f - (q - 0.6f) / 0.4f else 1f) * (1f - out)
                val r = e.size.dp.toPx() * (1f - 0.35f * q)
                val c = CheerColors.Embers[e.colour]
                drawCircle(c.copy(alpha = 0.25f * a), r * 2.6f, Offset(x, y))
                drawCircle(c.copy(alpha = a), r, Offset(x, y))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.graphicsLayer {
                    val t = clock.value
                    val inn = phase(t, 0f, 320f)
                    val out = phase(t, leave, 450f)
                    fun pulse(at: Float) = sin(PI.toFloat() * phase(t, at, 300f))
                    val s = (0.55f + 0.45f * KwMotion.Enter.transform(inn)) * (1f + 0.1f * pulse(560f) + 0.07f * pulse(1120f)) * (1f - 0.15f * out)
                    scaleX = s
                    scaleY = s
                    alpha = minOf(inn * 2f, 1f) * (1f - out)
                },
            ) { f.badge() }
            Box(
                Modifier
                    .padding(top = 18.dp, start = 32.dp, end = 32.dp)
                    .widthIn(max = 320.dp)
                    .graphicsLayer {
                        val t = clock.value
                        val inn = KwMotion.Enter.transform(phase(t, 160f, 360f))
                        val out = KwMotion.Exit.transform(phase(t, leave, 420f))
                        translationY = (1f - inn) * 36.dp.toPx() - out * 24.dp.toPx()
                        alpha = inn * (1f - out)
                    },
            ) {
                FramedPanel(contentPadding = 20.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        BasicText(f.kicker, style = Kw.type.label.copy(color = KwColors.CoralDeep, textAlign = TextAlign.Center))
                        BasicText(f.title, Modifier.padding(top = 3.dp), style = Kw.type.display.copy(color = KwColors.Ink, textAlign = TextAlign.Center))
                        BasicText(f.line, Modifier.padding(top = 6.dp), style = Kw.type.body.copy(color = KwColors.InkMuted, textAlign = TextAlign.Center))
                    }
                }
            }
        }
    }
}

/** One ember of a fanfare: when it starts, how long it rises, where and how far. */
private class Ember(r: Random) {
    val start = r.nextFloat() * 1000f
    val life = 1100f + r.nextFloat() * 500f
    val x = 0.06f + 0.88f * r.nextFloat()
    val rise = 0.35f + 0.35f * r.nextFloat()
    val sway = 8f + 10f * r.nextFloat()
    val phase = r.nextFloat() * 6f
    val size = 2.2f + 2.4f * r.nextFloat()
    val colour = r.nextInt(CheerColors.Embers.size)
}
