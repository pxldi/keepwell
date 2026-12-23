package app.keepwell.ui.kit

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Where the controls a coach mark can point at sit on screen, by name. A screen tags a control
 * with [coachTarget]; [CoachPointer] reads the rectangle back. Without a provider the tags do nothing.
 */
@Stable
class CoachTargets {
    internal val rects = mutableStateMapOf<String, Rect>()
    internal val extents = mutableStateMapOf<String, Rect>()

    operator fun get(key: String): Rect? {
        val r = rects[key] ?: return null
        val e = extents[key] ?: return r
        return Rect(minOf(r.left, e.left), minOf(r.top, e.top), maxOf(r.right, e.right), maxOf(r.bottom, e.bottom))
    }
}

val LocalCoachTargets = staticCompositionLocalOf<CoachTargets?> { null }

@Composable
fun ProvideCoachTargets(targets: CoachTargets, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalCoachTargets provides targets, content = content)

/** Records this control's bounds under [key] while it is on screen, for [CoachPointer]. */
fun Modifier.coachTarget(key: String): Modifier = composed {
    val targets = LocalCoachTargets.current ?: return@composed this
    DisposableEffect(key) { onDispose { targets.rects.remove(key) } }
    onGloballyPositioned { targets.rects[key] = it.boundsInRoot() }
}

/**
 * Widens the ring of [key] to take in this part too, such as a tag that sticks out past a tile's
 * edge. The ring is drawn above the screen, so a part left outside it would be cut by its stroke.
 */
fun Modifier.coachExtent(key: String): Modifier = composed {
    val targets = LocalCoachTargets.current ?: return@composed this
    DisposableEffect(key) { onDispose { targets.extents.remove(key) } }
    onGloballyPositioned { targets.extents[key] = it.boundsInRoot() }
}

/**
 * A step of a guided tour on a white card: a small [kicker] such as "First keep · 3 of 6", a
 * [title], one or two sentences of [body], then quiet actions on the left and one [action] on the right.
 * A first-time moment outside the tour has no step to count, so its [kicker] is null.
 */
@Composable
fun CoachMark(
    kicker: String?,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
    quiet: List<Pair<String, () -> Unit>> = emptyList(),
) {
    FramedPanel(modifier.fillMaxWidth(), contentPadding = 16.dp) {
        if (kicker != null) BasicText(kicker, style = Kw.type.label.copy(color = KwColors.CoralDeep))
        BasicText(title, Modifier.padding(top = if (kicker != null) 2.dp else 0.dp), style = Kw.type.titleLarge.copy(color = KwColors.Ink))
        BasicText(body, Modifier.padding(top = 4.dp), style = Kw.type.body.copy(color = KwColors.InkMuted))
        if (action != null || quiet.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                for ((label, act) in quiet) GhostButton(label, act, Modifier.offset(x = (-10).dp))
                Spacer(Modifier.weight(1f))
                if (action != null) KwButton(action, onAction, size = ButtonSize.Small)
            }
        }
    }
}

/**
 * Rings the control at [target] in coral and points a bobbing arrow at it. The arrow comes in
 * at a slant from the corner that faces the middle of the screen, so it stays off the rows and
 * columns the control sits in; a target near the middle gets it straight from above or below. A target wider than most of the screen, or [pointed] false, gets the
 * ring alone. [target] is in root coordinates. It takes no touches, so the control under the ring
 * still works.
 */
@Composable
fun CoachPointer(target: Rect, modifier: Modifier = Modifier, corner: Dp = 20.dp, arrow: Dp = 40.dp, pointed: Boolean = true) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    val bob by rememberInfiniteTransition(label = "pointer").animateFloat(
        0f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "bob",
    )
    val density = LocalDensity.current
    // The size comes from the constraints, so the first frame already knows which way to point.
    BoxWithConstraints(modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val r = target.translate(-origin)
        val pad = with(density) { 4.dp.toPx() }
        val ring = r.inflate(pad)
        // A ring, not a surface: kwFrame's rings are filled shapes and would hide the control.
        Canvas(Modifier.fillMaxSize()) {
            val radius = CornerRadius(corner.toPx() + pad)
            val tl = Offset(ring.left, ring.top)
            val sz = Size(ring.width, ring.height)
            drawRoundRect(KwColors.Coral.copy(alpha = 0.25f + 0.2f * bob), tl, sz, radius, style = Stroke(10.dp.toPx()))
            drawRoundRect(KwColors.Coral, tl, sz, radius, style = Stroke(3.dp.toPx()))
        }
        // An empty box where the ring is, so a test can find the ring and check what it surrounds.
        Box(
            Modifier.offset { IntOffset(ring.left.roundToInt(), ring.top.roundToInt()) }
                .size(with(density) { ring.width.toDp() }, with(density) { ring.height.toDp() })
                .testTag(COACH_RING),
        )
        if (!pointed || r.width > width * 0.6f) return@BoxWithConstraints
        // +1 puts the arrow right of or below the ring, toward the middle of the screen. A target near
        // the middle gets a straight arrow, since a slanted one would reach the controls beside it.
        val sx = when {
            kotlin.math.abs(r.center.x - width * 0.5f) < width * 0.12f -> 0f
            r.center.x < width * 0.5f -> 1f
            else -> -1f
        }
        val sy = if (r.center.y < height * 0.5f) 1f else -1f
        val size = with(density) { arrow.toPx() }
        val reach = with(density) { (4.dp + 6.dp * bob).toPx() } + size * 0.5f
        val cx = when {
            sx > 0 -> ring.right + reach
            sx < 0 -> ring.left - reach
            else -> ring.center.x
        }
        val cy = (if (sy > 0) ring.bottom else ring.top) + sy * reach
        // The arrow is drawn pointing right; turned to point back at the ring's corner.
        val angle = Math.toDegrees(kotlin.math.atan2(-sy.toDouble(), -sx.toDouble())).toFloat()
        Box(Modifier.offset { IntOffset((cx - size / 2).roundToInt(), (cy - size / 2).roundToInt()) }) {
            Canvas(Modifier.size(arrow).rotate(angle)) { pointer() }
        }
    }
}

/** A round-cornered coral arrow with a white edge, pointing right. */
private fun DrawScope.pointer() {
    val u = size.width / 40f
    val p = Path().apply {
        moveTo(6f * u, 20f * u); lineTo(24f * u, 20f * u)
        moveTo(20f * u, 9f * u); lineTo(32f * u, 20f * u); lineTo(20f * u, 31f * u)
    }
    drawPath(p, KwColors.Card, style = Stroke(12f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(p, KwColors.Coral, style = Stroke(7f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** The test tag on the box [CoachPointer] puts where its ring is. */
const val COACH_RING = "coach_ring"

/** Dots for the steps of a tour, the current one lit. */
@Composable
fun StepDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 0 until count) {
            val on = i == current
            Box(Modifier.size(if (on) 22.dp else 8.dp, 8.dp).kwFrame(Corners.Circle, KwBrush.solid(if (on) KwColors.Coral else KwColors.Edge)))
        }
    }
}

/** The kit's sample of a coach mark pointing at a button, for the previews and the screenshot test. */
@Composable
internal fun CoachSample() {
    val targets = remember { CoachTargets() }
    ProvideCoachTargets(targets) {
        Box(Modifier.fillMaxWidth().height(300.dp)) {
            Column(Modifier.padding(12.dp)) {
                CoachMark(
                    "First build · 4 of 6", "Build a workshop", "It wakes the troops for your first fight.",
                    quiet = listOf("Skip step" to {}, "End tour" to {}),
                )
                StepDots(6, 3, Modifier.padding(top = 12.dp).align(Alignment.CenterHorizontally))
            }
            KwButton("Build", {}, Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).coachTarget("build"), tone = ButtonTone.Sun)
            targets["build"]?.let { CoachPointer(it) }
        }
    }
}
