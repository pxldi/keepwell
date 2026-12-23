package app.keepwell.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import app.keepwell.core.Coast
import app.keepwell.core.Ground
import app.keepwell.core.IsoView
import app.keepwell.stage.Feed
import app.keepwell.stage.Fx
import app.keepwell.stage.Marks
import app.keepwell.stage.Poses
import app.keepwell.stage.Scene
import app.keepwell.ui.kit.kwReducedMotion
import kotlin.math.floor
import kotlin.math.hypot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Where the camera looks and how far it is zoomed; the stage owns it while the finger pans. */
class IsoCam(view: IsoView, val minHalf: Float, val maxHalf: Float, var bounds: ClosedFloatingPointRange<Float>) {
    var view by mutableStateOf(view)

    /** Past its edges the camera gives a little and springs back. Off for reduced motion, where it stops at them. */
    var springy = true

    /** What moves the camera by itself now: a glide to a place, or the coast after a throw. */
    private var drive: Job? = null
    private var coasting = false

    /** The view with the screen's aspect, as the touch layer and the overlays need it. */
    fun fitted(size: IntSize): IsoView = if (size.height == 0) view else view.copy(aspect = size.width.toFloat() / size.height)

    fun ground(p: Offset, size: IntSize): Ground {
        val u = p.x / size.width * 2f - 1f
        val v = 1f - p.y / size.height * 2f
        return fitted(size).groundAt(u, v)
    }

    /** Screen position in pixels of the world point (x, y, z). */
    fun screen(x: Float, y: Float, z: Float, size: IntSize): Offset {
        val (u, v) = fitted(size).screenOf(x, y, z)
        return Offset((u + 1f) / 2f * size.width, (1f - v) / 2f * size.height)
    }

    /**
     * How far past its bounds the target can be pulled, in tiles: about the same on screen at every
     * zoom, but never so far that the woods end in view (godot/forest.gd REACH).
     */
    private val room get() = (view.halfHeight * 0.25f).coerceAtMost(2.8f)

    /** How far past its closest or its widest a pinch can stretch a view of half height [half]. */
    private fun stretch(half: Float) = if (half < minHalf) minHalf * 0.15f else maxHalf * 0.06f

    private fun moved(tx: Float, tz: Float, v: IsoView = view): IsoView {
        val lo = bounds.start
        val hi = bounds.endInclusive
        return if (springy) v.copy(targetX = Coast.drag(view.targetX, tx - view.targetX, lo, hi, room), targetZ = Coast.drag(view.targetZ, tz - view.targetZ, lo, hi, room))
        else v.copy(targetX = tx.coerceIn(bounds), targetZ = tz.coerceIn(bounds))
    }

    fun pan(from: Offset, to: Offset, size: IntSize) {
        val a = ground(from, size)
        val b = ground(to, size)
        view = moved(view.targetX + a.x - b.x, view.targetZ + a.z - b.z)
    }

    /** Zooms by [by] and keeps the ground under [centroid] where it is. */
    fun zoom(by: Float, centroid: Offset, size: IntSize) {
        val now = view.halfHeight
        val half = if (springy) Coast.pulled(now, minHalf, maxHalf, stretch(now)).let { it / by }.let { Coast.show(it, minHalf, maxHalf, stretch(it)) }
        else (now / by).coerceIn(minHalf, maxHalf)
        val zoomed = view.copy(halfHeight = half)
        if (size.width == 0 || size.height == 0) {
            view = zoomed
            return
        }
        val before = ground(centroid, size)
        val u = centroid.x / size.width * 2f - 1f
        val v = 1f - centroid.y / size.height * 2f
        val after = zoomed.copy(aspect = size.width.toFloat() / size.height).groundAt(u, v)
        view = moved(zoomed.targetX + before.x - after.x, zoomed.targetZ + before.z - after.z, zoomed)
    }

    /** Runs [block], which moves the camera, until it ends, a finger drags the camera or another drive starts. */
    suspend fun drive(block: suspend CoroutineScope.() -> Unit) = coroutineScope {
        drive?.cancel()
        coasting = false
        drive = launch(block = block)
    }

    /** A finger landed: a coasting camera stops under it. True when it did. A glide goes on until the finger drags. */
    fun catch(): Boolean = coasting.also { if (it) stop() }

    /** Stops whatever moves the camera, for the finger that drags it now. */
    fun stop() {
        drive?.cancel()
        drive = null
        coasting = false
    }

    /** The finger let go at [speed] pixels a second: the camera coasts on, and comes back inside its edges. */
    fun release(speed: Offset, size: IntSize, scope: CoroutineScope) {
        if (!springy || size.width == 0 || size.height == 0) return
        val a = ground(Offset.Zero, size)
        val b = ground(speed, size)
        val top = view.halfHeight * TOP_SPEED
        val far = hypot(a.x - b.x, a.z - b.z)
        val k = if (far > top) top / far else 1f
        val still = view.halfHeight * 0.002f
        val x = Coast(view.targetX, (a.x - b.x) * k, bounds.start, bounds.endInclusive, still)
        val z = Coast(view.targetZ, (a.z - b.z) * k, bounds.start, bounds.endInclusive, still)
        val half = Coast(view.halfHeight, 0f, minHalf, maxHalf, still)
        stop()
        coasting = true
        // Undispatched, so a finger that lands before the next frame finds this drive and no older one.
        drive = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            var last = withFrameNanos { it }
            var going = true
            while (going) withFrameNanos { now ->
                val dt = ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                // Every axis takes its step: `or` does not stop at the first that still moves.
                going = x.step(dt) or z.step(dt) or half.step(dt)
                view = view.copy(targetX = x.at, targetZ = z.at, halfHeight = half.at)
            }
            coasting = false
        }
    }

    private companion object {
        /** The fastest throw, in half view heights a second. */
        const val TOP_SPEED = 6f
    }
}

@Composable
fun rememberIsoCam(centre: Float = 8f, half: Float = 11f, minHalf: Float = 6f, maxHalf: Float = 22f, reach: Float = 9f): IsoCam {
    val nextBounds = (centre - reach)..(centre + reach)
    val cam = remember { IsoCam(IsoView(targetX = centre, targetZ = centre, halfHeight = half), minHalf, maxHalf, nextBounds) }
    SideEffect { cam.bounds = nextBounds }
    return cam
}

/**
 * An isometric view of [scene] through a fixed-angle orthographic camera. Godot draws it behind
 * the Compose UI (stage/Feed.kt), so this box is transparent: it tells Godot the scene, the camera
 * and where on the window the view sits, and owns the touches. One finger pans, two pinch, and a
 * tap reports the tile under it, worked out from the same [IsoView] Godot's camera is set from.
 * [onFrame] runs once a frame and poses the scene's actors. [overlay] draws over the scene in
 * screen space and gets the size; a [WorldPin] in it is drawn by Godot. Effects added to [fx] and the
 * shapes [onFrame] puts in [marks] go to Godot after each frame's poses.
 * With [onHold], a finger held still for a long press stops panning and reports the ground under
 * it as it moves, then null as it lifts; a quick tap still goes to [onTap]. [onGrab], when given, is
 * asked first: as the finger goes down (held false), where true takes the finger at once without a
 * long press, and again at the long press (held true), where false leaves the finger to pan and tap.
 */
@Composable
fun IsoStage(
    cam: IsoCam,
    scene: Scene,
    modifier: Modifier = Modifier,
    onFrame: ((nanos: Long, poses: Poses) -> Unit)? = null,
    onTap: ((tileX: Int, tileZ: Int, ground: Ground) -> Unit)? = null,
    onHold: ((ground: Ground?) -> Unit)? = null,
    onGrab: ((ground: Ground, held: Boolean) -> Boolean)? = null,
    fx: Fx? = null,
    marks: Marks? = null,
    overlay: @Composable BoxScope.(IntSize) -> Unit = {},
) {
    val owner = remember { Any() }
    DisposableEffect(owner) {
        Feed.open(owner)
        onDispose { Feed.close(owner) }
    }
    // During a move between scenes (Veil) the camera climbs, so the scene draws at the move's rate.
    val veil = LocalVeil.current
    val fast = veil?.moving == true && (scene.fps ?: 0) < Veil.FPS
    val json = remember(scene, fast) { (if (fast) scene.copy(fps = Veil.FPS) else scene).json() }
    SideEffect { Feed.scene(owner, json) }

    val scope = rememberCoroutineScope()
    val springy = !kwReducedMotion()
    SideEffect { cam.springy = springy }
    var size by remember { mutableStateOf(IntSize.Zero) }
    // Left, top, width and height of this box in fractions of the window.
    var rect by remember { mutableStateOf(floatArrayOf(0f, 0f, 1f, 1f)) }
    LaunchedEffect(owner, cam) {
        // The veil's lift widens the view and steepens it for Godot only: the touches and the
        // overlays keep the owner's own view, and the overlays are faded out meanwhile.
        // The widening stops at the stage's own widest view, so a view already zoomed out only
        // steepens and Godot draws no more of the plot than the owner can see by pinching.
        snapshotFlow { Triple(cam.view, rect, veil?.lift ?: 0f) }.collect { (v, r, l) ->
            val half = (v.halfHeight * (1f + Veil.ZOOM * l)).coerceAtMost(maxOf(v.halfHeight, cam.maxHalf))
            Feed.camera(
                owner,
                floatArrayOf(v.targetX, v.targetZ, v.yawDeg, v.pitchDeg + Veil.PITCH * l, half, v.distance, r[0], r[1], r[2], r[3]),
            )
        }
    }
    LaunchedEffect(owner) { snapshotFlow { veil?.labels ?: 1f }.collect { Feed.shade(owner, it) } }
    val frame by rememberUpdatedState(onFrame)
    // The handlers are read when a touch comes rather than keyed, so a screen that recomposes every
    // frame, as a battle does, does not restart a gesture under the finger.
    val tapNow by rememberUpdatedState(onTap)
    val holdNow by rememberUpdatedState(onHold)
    val grabNow by rememberUpdatedState(onGrab)
    if (onFrame != null) LaunchedEffect(owner) {
        val poses = Poses()
        while (true) {
            withFrameNanos { nanos ->
                poses.clear()
                marks?.clear()
                frame?.invoke(nanos, poses)
                Feed.poses(owner, poses.toArray())
                if (marks != null) Feed.marks(owner, marks.toArray())
                if (fx != null) Feed.fx(owner, fx.drain())
            }
        }
    }

    Box(
        modifier.fillMaxSize()
            .onGloballyPositioned { c ->
                size = c.size
                val root = c.findRootCoordinates().size
                if (root.width > 0 && root.height > 0) {
                    val b = c.boundsInRoot()
                    val r = floatArrayOf(b.left / root.width, b.top / root.height, b.width / root.width, b.height / root.height)
                    if (!r.contentEquals(rect)) rect = r
                }
            }
            .pointerInput(cam) {
                var caught = false
                detectCamera(
                    onDown = { caught = cam.catch() },
                    onMove = { centroid, pan, zoom ->
                        cam.stop()
                        val sz = IntSize(this.size.width, this.size.height)
                        if (pan != Offset.Zero) cam.pan(centroid - pan, centroid, sz)
                        if (zoom != 1f) cam.zoom(zoom, centroid, sz)
                    },
                    // A coast caught past the edge still has to come back.
                    onUp = { speed, moved -> if (moved || caught) cam.release(speed, IntSize(this.size.width, this.size.height), scope) },
                )
            }
            .pointerInput(cam, onTap != null, onHold != null, onGrab != null) {
                if (onTap == null) return@pointerInput
                fun ground(p: Offset) = cam.ground(p, IntSize(this.size.width, this.size.height))
                fun tap(p: Offset) = ground(p).let { g -> tapNow?.invoke(floor(g.x).toInt(), floor(g.z).toInt(), g) }
                fun hold(g: Ground?) = holdNow?.invoke(g)
                if (onHold == null) {
                    detectTapGestures { tap(it) }
                    return@pointerInput
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (grabNow?.invoke(ground(down.position), false) != true) {
                        // Up before the long press is a tap; a pan or a pinch cancels it.
                        var up: PointerInputChange? = null
                        val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { up = waitForUpOrCancellation(); true }
                        if (early != null) {
                            up?.let { tap(it.position) }
                            return@awaitEachGesture
                        }
                        // Turned down, the finger stays the camera's, and a lift that did not pan still taps.
                        if (grabNow?.invoke(ground(down.position), true) == false) {
                            waitForUpOrCancellation()?.let { tap(it.position) }
                            return@awaitEachGesture
                        }
                    }
                    // This handler sees each move before the pan does, and consumes it so the camera stays.
                    var at = down.position
                    hold(ground(at))
                    while (true) {
                        val event = awaitPointerEvent()
                        val c = event.changes.firstOrNull { it.id == down.id } ?: break
                        event.changes.forEach { it.consume() }
                        if (!c.pressed) break
                        if (c.position != at) {
                            at = c.position
                            hold(ground(at))
                        }
                    }
                    hold(null)
                }
            },
    ) {
        CompositionLocalProvider(LocalStageLayer provides owner) { overlay(size) }
    }
}
