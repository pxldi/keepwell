package app.keepwell.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import app.keepwell.stage.Feed
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * The move between the village, a battle and the campaign map. The camera of the scene on show
 * rises (or sinks) while wisps of cloud stream past and thicken until they hide the window. The
 * app swaps the scene under them, Godot keeps drawing the old one until every model of the new one
 * is loaded, and then the wisps thin out while the new scene's camera carries on the same way into
 * its place. Scenes read [LocalVeil] for the camera's [lift] and draw at [FPS] while [moving].
 */
class Veil {
    /** How much of the window the cloud hides, from 0 to 1. */
    var cover by mutableFloatStateOf(0f)
        private set

    /** Window heights the wisps have streamed since the move began: down the window while rising, up while sinking. */
    var drift by mutableFloatStateOf(0f)
        private set

    /**
     * Where the camera of the scene on show stands against its own place, from -1 (all the way
     * down) to 1 (all the way up). The old scene's camera moves away from 0 and the new one's
     * comes back to it from the other side, so the two read as one climb or one descent.
     */
    var lift by mutableFloatStateOf(0f)
        private set

    /**
     * How much the controls and the labels on the scene show, from 1 to 0 as the cloud comes in:
     * the camera moves under them then.
     */
    val labels: Float get() = 1f - (cover / 0.6f).coerceAtMost(1f)

    /** The camera climbs in this move: towards the map. False while it sinks back to the village. */
    var rising by mutableStateOf(true)
        private set

    /** A move is under way, from the tap until the cloud has gone. */
    var moving by mutableStateOf(false)
        private set

    /**
     * Rises ([up]) or sinks into the cloud, runs [swap], waits until Godot shows the new scene,
     * then comes out of the cloud. A second call during a move is dropped, so a double tap swaps once.
     */
    suspend fun across(reduced: Boolean, up: Boolean, swap: () -> Unit) {
        if (reduced) { swap(); return }
        if (moving) return
        moving = true
        rising = up
        val way = if (up) 1f else -1f
        try {
            coroutineScope {
                val stream = launch {
                    val start = withFrameNanos { it }
                    while (true) withFrameNanos { drift = way * (it - start) / 1e9f * SPEED }
                }
                animate(0f, 1f, animationSpec = tween(COVER, easing = Gather)) { v, _ -> cover = v; lift = way * v }
                val from = Feed.top()
                swap()
                lift = -way
                Feed.awaitSwap(from)
                animate(1f, 0f, animationSpec = tween(UNCOVER, easing = Settle)) { v, _ -> cover = v; lift = -way * v }
                stream.cancel()
            }
        } finally {
            // A move cut short must not leave a scene lifted, hidden or drawing at the move's rate.
            cover = 0f
            lift = 0f
            drift = 0f
            moving = false
        }
    }

    companion object {
        /** The frame rate scenes draw at during a move, as a battle does. */
        const val FPS = 60
        /** How much wider the view of the village or a battle is at the top of a climb. */
        const val ZOOM = 0.5f
        /** How many degrees steeper it looks down at the top of a climb. */
        const val PITCH = 15f
        /** Milliseconds from the tap until the window is hidden, and from the new scene until it is clear. */
        const val COVER = 260
        const val UNCOVER = 360
        /** Window heights a second the wisps stream past. */
        const val SPEED = 1.6f
        // The climb speeds up into the cloud and slows into its place out of it, so the two halves
        // meet at full speed under the cover.
        private val Gather = CubicBezierEasing(0.45f, 0f, 0.9f, 0.6f)
        private val Settle = CubicBezierEasing(0.1f, 0.4f, 0.4f, 1f)
    }
}

/** The app's [Veil], for the scenes whose cameras follow it. Null in previews and tests. */
val LocalVeil = staticCompositionLocalOf<Veil?> { null }

/** The cloud of [veil]. It takes every touch during a move, so nothing is tapped mid-swap. */
@Composable
fun VeilLayer(veil: Veil) {
    if (!veil.moving) return
    VeilCloud(
        veil.cover, veil.drift,
        Modifier.fillMaxSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
    )
}

/**
 * The veil's cloud at [cover], from 0 (gone) to 1 (the window hidden), its wisps streamed [drift]
 * window heights. Bands of flat white wisps with a blue underside, in the cel look of the map's own
 * cloud, come in one after another and fatten until they meet; a pale sky fills the last gaps.
 */
@Composable
fun VeilCloud(cover: Float, drift: Float = 0f, modifier: Modifier = Modifier) = Box(modifier.fillMaxSize()) {
    Canvas(Modifier.fillMaxSize()) {
        val sky = ((cover - 0.5f) / 0.5f).coerceIn(0f, 1f)
        if (sky > 0f) drawRect(Brush.verticalGradient(listOf(Color(0xFFDCE4EC), Color(0xFFB9C9DC))), alpha = sky * sky * (3f - 2f * sky))
    }
    // The wisps are drawn whole and faded in as one, so where they overlap they do not show through each other.
    Canvas(
        Modifier.fillMaxSize().graphicsLayer {
            alpha = (cover * 3f).coerceAtMost(1f)
            compositingStrategy = CompositingStrategy.Offscreen
        },
    ) {
        val w = size.width
        val h = size.height
        for (b in BANDS) {
            val grow = ((cover - b.late) / (1f - b.late)).coerceIn(0f, 1f)
            if (grow <= 0f) continue
            // Each band wraps round a strip a little taller than the window, at its own speed.
            val y = ((b.y + drift * b.speed) % SPAN + SPAN) % SPAN - 0.3f
            for (p in b.puffs) {
                val r = p.r * w * (0.5f + 0.5f * grow)
                val cx = p.x * w
                val cy = y * h + p.dy * w
                // One shade across the whole wisp, so its lobes read as one cloud with a blue underside.
                val shade = Brush.verticalGradient(0f to Color.White, 0.6f to Color.White, 1f to Color(0xFFBFCDE0), startY = cy - r * 1.1f, endY = cy + r)
                for (l in LOBES) drawCircle(shade, radius = r * l.r, center = Offset(cx + r * l.x, cy + r * l.y))
            }
        }
    }
}

/** A lobe of a wisp, in its own radii: off its centre across and down, and its radius. */
private class Lobe(val x: Float, val y: Float, val r: Float)

// A big lobe in the middle, smaller ones at the sides sitting a little lower, and one on top.
private val LOBES = listOf(Lobe(-1.15f, 0.3f, 0.68f), Lobe(1.2f, 0.25f, 0.72f), Lobe(0.45f, -0.5f, 0.66f), Lobe(0f, 0f, 1f))

/** A wisp: its centre across the window in widths, its height off its band's line in widths, its size in widths. */
private class Wisp(val x: Float, val dy: Float, val r: Float)

/** A band of wisps: where it starts down its strip in window heights, how fast it streams, and how late in the cover it comes in. */
private class Band(val y: Float, val speed: Float, val late: Float, val puffs: List<Wisp>)

/** The height of the strip the bands wrap round, in window heights. */
private const val SPAN = 1.6f

// Eight bands an eighth of a strip apart, each of two wisps at uneven gaps across the window and
// past it. A band of bigger wisps streams faster, as cloud nearer the camera would. A fixed seed
// keeps the cloud the same every time.
private val BANDS: List<Band> = Random(11).let { rnd ->
    List(8) { i ->
        val start = rnd.nextFloat() * 0.4f - 0.2f
        val big = rnd.nextFloat()
        Band(
            y = i * SPAN / 8f,
            speed = 0.75f + 0.6f * big,
            late = rnd.nextFloat() * 0.3f,
            puffs = List(2) { j -> Wisp(start + j * 0.62f + rnd.nextFloat() * 0.12f, (rnd.nextFloat() - 0.5f) * 0.08f, 0.12f + 0.09f * big + rnd.nextFloat() * 0.03f) },
        )
    }
}
