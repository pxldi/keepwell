package app.keepwell.ui.kit

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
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

    operator fun get(key: String): Rect? = rects[key]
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
 * A step of a guided tour on dark oak: a small-caps [kicker] such as "First keep · 3 of 6", a
 * [title], one or two sentences of [body], then quiet actions on the left and one [action] on the right.
 */
@Composable
fun CoachMark(
    kicker: String,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
    quiet: List<Pair<String, () -> Unit>> = emptyList(),
) {
    FramedPanel(modifier.fillMaxWidth(), style = PanelStyle.Wood, contentPadding = 12.dp) {
        BasicText(kicker, style = Kw.type.label.copy(color = KwColors.BronzeHi))
        BasicText(title, Modifier.padding(top = 2.dp), style = Kw.type.titleLarge.copy(color = KwColors.LightCream, shadow = KwTextShadow.OnDark))
        BasicText(body, Modifier.padding(top = 4.dp), style = Kw.type.body.copy(color = KwColors.Light))
        if (action != null || quiet.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                for ((label, act) in quiet) GhostButton(label, act, Modifier.offset(x = (-8).dp))
                Spacer(Modifier.weight(1f))
                if (action != null) KwButton(action, onAction, tone = ButtonTone.Ember, size = ButtonSize.Small)
            }
        }
    }
}

/**
 * Rings the control at [target] in ember and points a bobbing gold arrow at it, from above when it
 * sits in the lower half of the screen and from below otherwise. [target] is in root coordinates.
 * It takes no touches, so the control under the ring still works.
 */
@Composable
fun CoachPointer(target: Rect, modifier: Modifier = Modifier, corner: Dp = 14.dp, arrow: Dp = 40.dp) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    var height by remember { mutableStateOf(0f) }
    val bob by rememberInfiniteTransition(label = "pointer").animateFloat(
        0f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "bob",
    )
    val density = LocalDensity.current
    Box(
        modifier.fillMaxSize().onGloballyPositioned {
            origin = it.positionInRoot()
            height = it.size.height.toFloat()
        },
    ) {
        val r = target.translate(-origin)
        val pad = with(density) { 4.dp.toPx() }
        val ring = r.inflate(pad)
        // A ring, not a surface: kwFrame's rings are filled shapes and would hide the control.
        Canvas(Modifier.fillMaxSize()) {
            val radius = CornerRadius(corner.toPx() + pad)
            val tl = Offset(ring.left, ring.top)
            val sz = Size(ring.width, ring.height)
            drawRoundRect(KwColors.EmberPillHi.copy(alpha = 0.35f), tl, sz, radius, style = Stroke(10.dp.toPx()))
            drawRoundRect(KwColors.Outline, tl, sz, radius, style = Stroke(4.5.dp.toPx()))
            drawRoundRect(KwColors.EmberHi, tl, sz, radius, style = Stroke(2.5.dp.toPx()))
        }
        val below = r.center.y < height * 0.5f
        val size = with(density) { arrow.toPx() }
        val gap = with(density) { (10.dp + 8.dp * bob).toPx() }
        val x = r.center.x - size / 2
        val y = if (below) ring.bottom + gap else ring.top - gap - size
        Box(Modifier.offset { IntOffset(x.roundToInt(), y.roundToInt()) }) {
            KwIconImage(KwIcon.Forward, arrow, Modifier.width(arrow).rotate(if (below) -90f else 90f))
        }
    }
}

/** Dots for the steps of a tour, the current one lit. */
@Composable
fun StepDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 0 until count) {
            val on = i == current
            Box(
                Modifier.size(9.dp).kwFrame(
                    Corners.Circle, androidx.compose.ui.graphics.SolidColor(if (on) KwColors.BronzeHi else KwColors.BronzeHi.copy(alpha = 0.35f)),
                    shadows = if (on) listOf(BoxShadow(y = 0.dp, blur = 6.dp, color = KwColors.BronzeHi.copy(alpha = 0.8f))) else emptyList(),
                ),
            )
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
            KwButton("Build", {}, Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).coachTarget("build"), tone = ButtonTone.Gold)
            targets["build"]?.let { CoachPointer(it) }
        }
    }
}
