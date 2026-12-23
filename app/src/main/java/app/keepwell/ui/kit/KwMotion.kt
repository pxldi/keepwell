package app.keepwell.ui.kit

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import app.keepwell.audio.Audio
import app.keepwell.audio.Sfx
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * The kit's timings and curves. Every animation in the UI takes its duration and easing from here,
 * so the whole app moves at one pace. The rules are in docs/UI.md under Motion.
 */
object KwMotion {
    /** A button sinking under the finger. */
    const val Press = 90
    /** Small changes: a tab, a toggle, a seal, a panel leaving. */
    const val Fast = 150
    /** Rows and panels arriving, bars filling, content swapping. */
    const val Base = 220
    /** Sheets and screens opening. */
    const val Slow = 300
    /** A number counting to its new value. Longer than the rest, so the count can be followed. */
    const val Count = 420
    /** A resource flying from where it was earned to its bar. */
    const val Flight = 480
    /** The campaign camera pulling back from the village to the place it shows, once the veil has parted. */
    const val Travel = 500
    /** The gap between rows, or stars, arriving one after another. */
    const val Stagger = 35
    /** Rows after this many arrive together, so a long list never waits. */
    const val StaggerCap = 8

    // Rewards (KwCelebrate.kt). Each stays under about 1.2 s; only the fanfare is longer.
    /** A seal, star or badge dropping onto the page. The squash and settle after it is a spring. */
    const val Stamp = 160
    /** Sparks flying out from something earned, and fading. */
    const val Burst = 700
    /** The gap between stars stamping in on a result screen. */
    const val StarGap = 220
    /** A group of rows glowing once when the day or a whole routine is kept. */
    const val Glow = 1100
    /** Rays turning behind a won battle's banner. */
    const val Rays = 1200
    /** A one-line toast on a row: long enough to read. */
    const val Toast = 1600
    /** The full-screen moment for a new Hearth level or a festival. */
    const val Fanfare = 2500

    /** Things arriving: fast out of the gate, settling gently. */
    val Enter: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    /** Things leaving: a gentle start, then gone. */
    val Exit: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    /** Things changing in place: a fill, a slide between tabs. */
    val Move: Easing = FastOutSlowInEasing

    fun <T> enter(ms: Int = Base, delay: Int = 0): FiniteAnimationSpec<T> = tween(ms, delay, Enter)
    fun <T> exit(ms: Int = Fast): FiniteAnimationSpec<T> = tween(ms, 0, Exit)
    fun <T> move(ms: Int = Base, delay: Int = 0): FiniteAnimationSpec<T> = tween(ms, delay, Move)
    /** The spring a pressed thing comes back up on: one small overshoot. */
    fun <T> release(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.45f, stiffness = 900f)
}

/**
 * True when the owner turned animations off (Settings, Accessibility, Remove animations sets the
 * animator duration scale to 0), and in previews. Compose already finishes timed animations at
 * once then; the kit also skips what is only decoration: rows arriving, flights, stars popping.
 */
@Composable
fun kwReducedMotion(): Boolean {
    if (LocalInspectionMode.current) return true
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/**
 * A press that sinks the thing to [depth] of its size and springs it back on release. A quick tap
 * still shows the whole press, because the release waits for the press to finish.
 */
fun Modifier.kwPress(source: MutableInteractionSource, depth: Float = 0.94f): Modifier = composed {
    val scale by kwPressScale(source, depth)
    graphicsLayer { scaleX = scale; scaleY = scale }
}

/** The size [kwPress] gives a thing, for one that something else draws (ui/WorldPin.kt). */
@Composable
fun kwPressScale(source: MutableInteractionSource, depth: Float = 0.94f): State<Float> {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(source) {
        var down: Job? = null
        source.interactions.collect { i: Interaction ->
            when (i) {
                is PressInteraction.Press -> down = launch { scale.animateTo(depth, tween(KwMotion.Press, easing = KwMotion.Move)) }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    val pressing = down
                    launch { pressing?.join(); scale.animateTo(1f, KwMotion.release()) }
                }
            }
        }
    }
    return scale.asState()
}

/**
 * The kit's click: [kwPress] instead of a ripple, since a rectangular ripple does not fit painted
 * rounded frames, and [sound] after it. Every tappable kit component goes through it, so every
 * press sounds the same way. Pass null for a press whose result already makes a sound.
 */
fun Modifier.kwClickable(
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    depth: Float = 0.94f,
    sound: Sfx? = Sfx.Tap,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    // The sound follows the click, so a press that changes the effects volume is heard at the new one.
    kwPress(source, depth).clickable(source, null, enabled, onClickLabel, role) {
        onClick()
        sound?.let(Audio::play)
    }
}

/**
 * Hands out the places in which things arriving together come in. A sheet provides one, so its
 * rows arrive one after another. Calls more than a frame apart start again from the first place,
 * so a row added later to an open sheet does not wait its turn.
 */
class AppearOrder {
    private var next = 0
    private var last = 0L

    fun take(): Int {
        val now = System.nanoTime()
        if (now - last > 50_000_000L) next = 0
        last = now
        return next++.coerceAtMost(KwMotion.StaggerCap)
    }
}

val LocalAppearOrder = staticCompositionLocalOf<AppearOrder?> { null }

/** Where a thing arriving comes in from. */
enum class AppearFrom { Below, Start }

/**
 * Fades the thing in and slides it a few dp into place the first time it is composed. Inside a
 * provider of [LocalAppearOrder] things arriving together come in one after another.
 */
fun Modifier.kwAppear(from: AppearFrom = AppearFrom.Below): Modifier = composed {
    if (kwReducedMotion()) return@composed this
    val order = LocalAppearOrder.current
    val place = remember { order?.take() ?: 0 }
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, KwMotion.enter(KwMotion.Base, place * KwMotion.Stagger)) }
    graphicsLayer {
        alpha = p.value
        val shift = (1f - p.value) * 10.dp.toPx()
        if (from == AppearFrom.Below) translationY = shift else translationX = -shift
    }
}

/**
 * A fill fraction that grows from empty the first time it shows and then follows [target], for
 * progress bars and the green on a busy card.
 */
@Composable
fun animatedFill(target: Float): Float {
    val to = target.coerceIn(0f, 1f)
    val reduced = kwReducedMotion()
    val f = remember { Animatable(if (reduced) to else 0f) }
    LaunchedEffect(to) { f.animateTo(to, KwMotion.move(KwMotion.Slow, if (f.value == 0f) KwMotion.Fast else 0)) }
    return f.value
}
