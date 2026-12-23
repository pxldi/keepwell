package app.keepwell.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Stable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How long a finger holds a habit until it is kept: long enough that no stray touch keeps one. */
const val HoldMs = 520

/** A finger that lifts sooner than this tapped; one that lifts later gave up on a hold. */
private const val TapMs = 260

/** How far a hold has come, 0 to 1, for the ring drawn round the thing held. */
@Stable
class HoldProgress(private val scope: CoroutineScope) {
    private val fill = Animatable(0f)
    val value: Float get() = fill.value
    private var job: Job? = null

    internal fun fill(haptics: KwHaptics) {
        job?.cancel()
        job = scope.launch {
            // Two light ticks on the way, so the hold is felt as something winding up.
            launch { delay(HoldMs / 3L); haptics.light(); delay(HoldMs / 3L); haptics.light() }
            fill.animateTo(1f, tween((HoldMs * (1f - fill.value)).toInt(), easing = LinearEasing))
        }
    }

    internal fun drain() {
        job?.cancel()
        job = scope.launch { fill.animateTo(0f, KwMotion.move(KwMotion.Base)) }
    }

    internal fun clear() {
        job?.cancel()
        job = scope.launch { fill.snapTo(0f) }
    }
}

@Composable
fun rememberHoldProgress(): HoldProgress {
    val scope = rememberCoroutineScope()
    return remember { HoldProgress(scope) }
}

/**
 * Press and hold: [progress] fills while the finger rests on the thing, and [onHeld] runs once it is
 * full. A finger that lifts early lets it drain, and a quick one is a tap ([onTap]). A finger that
 * slides belongs to the row under it, so a scroll never keeps a habit.
 */
fun Modifier.kwHold(progress: HoldProgress, onTap: () -> Unit, onHeld: () -> Unit): Modifier = composed {
    val haptics = rememberKwHaptics()
    val tap by rememberUpdatedState(onTap)
    val held by rememberUpdatedState(onHeld)
    pointerInput(progress) {
        awaitEachGesture {
            val down = awaitFirstDown()
            progress.fill(haptics)
            val slop = viewConfiguration.touchSlop
            // Null once the hold is full; before that, whether the finger lifted (a tap) or slid away.
            val lifted: Boolean? = withTimeoutOrNull(HoldMs.toLong()) {
                var end: Boolean? = null
                while (end == null) {
                    val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                    end = when {
                        c == null || c.isConsumed || (c.position - down.position).getDistance() > slop -> false
                        !c.pressed -> { c.consume(); c.uptimeMillis - down.uptimeMillis < TapMs }
                        else -> null
                    }
                }
                end
            }
            if (lifted == null) {
                progress.clear()
                haptics.firm()
                held()
                // The finger that kept it does nothing more until it lifts.
                do { val e = awaitPointerEvent(); e.changes.forEach { it.consume() } } while (e.changes.any { it.pressed })
            } else {
                progress.drain()
                if (lifted) tap()
            }
        }
    }
}
