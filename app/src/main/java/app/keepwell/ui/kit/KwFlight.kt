package app.keepwell.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Resource icons flying to their storage chip when something is earned. They start where the owner
 * last tapped, since earning nearly always follows a tap, or at the bottom of the screen when the
 * tap was a while ago (a day turning over, a focus session ending, a sheet just closed). The last
 * icon of each flight lands with a small sparkle.
 *
 * A thing that is not a storage chip can take flights too: it names itself with [flightTarget],
 * and [target] tells where it stands.
 */
class Flights {
    internal class Flight(val id: Long, val icon: KwIcon, val from: Offset, val to: Offset, val delay: Int, val last: Boolean, val fade: Boolean)

    internal val items = mutableStateListOf<Flight>()
    internal val sparkles = mutableStateListOf<Pair<Long, Offset>>()
    internal val targets = mutableMapOf<String, Offset>()
    private var ids = 0L
    private var tap: Offset? = null
    private var tapAt = 0L
    internal var origin = Offset.Zero
    internal var size = Offset.Zero

    internal fun tapped(at: Offset) {
        tap = at
        tapAt = System.nanoTime()
    }

    /**
     * Sends [count] of [icon] to [to], a point in root coordinates. With [fade] the icons fade out
     * as they get there and land without a sparkle, for a place the owner cannot see just now.
     */
    fun launch(icon: KwIcon, to: Offset, count: Int = 3, fade: Boolean = false) {
        val recent = tap?.takeIf { System.nanoTime() - tapAt < 900_000_000L }
        val from = recent ?: Offset(size.x / 2f, size.y * 0.8f)
        repeat(count) { i -> items += Flight(ids++, icon, from, to - origin, i * 70, i == count - 1, fade) }
    }

    /** Sends [count] of [icon] straight up from the last tap to [top], in root coordinates, fading as they go. */
    fun launchUp(icon: KwIcon, top: Float, count: Int = 2) {
        val from = tap?.takeIf { System.nanoTime() - tapAt < 900_000_000L } ?: Offset(size.x / 2f, size.y * 0.8f)
        launch(icon, Offset(from.x + origin.x, top), count, fade = true)
    }

    private var refundUntil = 0L

    /**
     * Marks the next second's rise in the store as a refund: what a cancel gives back was spent,
     * not earned, so the storage chips count up without a flight.
     */
    fun refund() {
        refundUntil = System.nanoTime() + 1_000_000_000L
    }

    internal val refunding: Boolean get() = System.nanoTime() < refundUntil

    /** Where the thing named [name] by [flightTarget] last stood, in root coordinates, or null. */
    fun target(name: String): Offset? = targets[name]

    internal fun landed(f: Flight) {
        items.remove(f)
        if (f.last && !f.fade) sparkles += f.id to f.to
    }

    internal val bumps = mutableStateMapOf<String, Int>()
    private val spots = mutableMapOf<String, Offset>()

    /**
     * Bumps the storage chip with [key] once, for a reward that lands on it without a change in the
     * store. StoreBars keys each chip by its resource's name ("Food").
     */
    fun bump(key: String) {
        bumps[key] = (bumps[key] ?: 0) + 1
    }

    /** The centre of the icon of the storage chip with [key], in root coordinates, or null while it is off screen. */
    fun spot(key: String): Offset? = spots[key]

    internal fun place(key: String, at: Offset?) {
        if (at == null) spots.remove(key) else spots[key] = at
    }
}

/** Names this thing as a place flights can land ([Flights.target]), at its centre. */
fun Modifier.flightTarget(name: String): Modifier = composed {
    val flights = LocalFlights.current ?: return@composed this
    DisposableEffect(name) { onDispose { flights.targets.remove(name) } }
    onGloballyPositioned { flights.targets[name] = it.boundsInRoot().center }
}

val LocalFlights = staticCompositionLocalOf<Flights?> { null }

/**
 * The layer flights are drawn on. It sits over the whole app and watches taps without taking them.
 * Without it, storage chips still count but nothing flies.
 */
@Composable
fun FlightLayer(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val flights = remember { Flights() }
    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned {
                flights.origin = it.positionInRoot()
                flights.size = Offset(it.size.width.toFloat(), it.size.height.toFloat())
            }
            .pointerInput(flights) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        e.changes.firstOrNull { it.changedToDown() }?.let { flights.tapped(it.position) }
                    }
                }
            },
    ) {
        CompositionLocalProvider(LocalFlights provides flights) { content() }
        for (f in flights.items) key(f.id) { FlyingIcon(f) { flights.landed(f) } }
        for (sp in flights.sparkles) key(sp.first) {
            BurstAt(sp.first.toInt(), CheerColors.Gold, BurstStyle.Sparkle, count = 6, reach = 22.dp, ms = KwMotion.Burst / 2, onDone = { flights.sparkles.remove(sp) }) { sp.second }
        }
    }
}

/** One icon on its way: up in an arc, then down into the chip, shrinking as it lands. */
@Composable
private fun FlyingIcon(f: Flights.Flight, onLanded: () -> Unit) {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        t.animateTo(1f, KwMotion.move(KwMotion.Flight, f.delay))
        onLanded()
    }
    val half = with(LocalDensity.current) { 13.dp.toPx() }
    val lift = with(LocalDensity.current) { 70.dp.toPx() }
    // A quadratic curve whose control point sits above the midpoint, so the icon is tossed up first.
    val p = t.value
    val c = Offset((f.from.x + f.to.x) / 2f, minOf(f.from.y, f.to.y) - lift)
    val x = (1 - p) * (1 - p) * f.from.x + 2 * (1 - p) * p * c.x + p * p * f.to.x
    val y = (1 - p) * (1 - p) * f.from.y + 2 * (1 - p) * p * c.y + p * p * f.to.y
    KwIconImage(
        f.icon, 26.dp,
        Modifier
            .offset { IntOffset((x - half).roundToInt(), (y - half).roundToInt()) }
            .graphicsLayer {
                alpha = if (p == 0f) 0f else minOf(1f, p * 6f, if (f.fade) (1f - p) * 3f else 1f)
                val s = 1.15f - 0.45f * p
                scaleX = s
                scaleY = s
            },
    )
}
