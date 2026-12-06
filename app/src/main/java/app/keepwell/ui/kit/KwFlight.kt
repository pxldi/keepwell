package app.keepwell.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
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
 * Resource icons flying to their storage bar when something is earned. They start where the owner
 * last tapped, since earning nearly always follows a tap, or at the bottom of the screen when the
 * tap was a while ago (a day turning over, a focus session ending, a sheet just closed).
 */
class Flights {
    internal class Flight(val id: Long, val icon: KwIcon, val from: Offset, val to: Offset, val delay: Int)

    internal val items = mutableStateListOf<Flight>()
    private var ids = 0L
    private var tap: Offset? = null
    private var tapAt = 0L
    internal var origin = Offset.Zero
    internal var size = Offset.Zero

    internal fun tapped(at: Offset) {
        tap = at
        tapAt = System.nanoTime()
    }

    /** Sends [count] of [icon] to [to], a point in root coordinates. */
    fun launch(icon: KwIcon, to: Offset, count: Int = 3) {
        val recent = tap?.takeIf { System.nanoTime() - tapAt < 900_000_000L }
        val from = recent ?: Offset(size.x / 2f, size.y * 0.8f)
        repeat(count) { i -> items += Flight(ids++, icon, from, to - origin, i * 70) }
    }
}

val LocalFlights = staticCompositionLocalOf<Flights?> { null }

/**
 * The layer flights are drawn on. It sits over the whole app and watches taps without taking them.
 * Without it, storage bars still count but nothing flies.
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
        for (f in flights.items) key(f.id) { FlyingIcon(f) { flights.items.remove(f) } }
    }
}

/** One icon on its way: up in an arc, then down into the bar, shrinking as it lands. */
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
                alpha = if (p == 0f) 0f else minOf(1f, p * 6f)
                val s = 1.15f - 0.45f * p
                scaleX = s
                scaleY = s
            },
    )
}
