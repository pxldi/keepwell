package app.keepwell.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.keepwell.stage.Feed
import app.keepwell.stage.Pin
import app.keepwell.stage.Stage
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext

/** A point in the world, y up. */
data class Spot3(val x: Float, val y: Float, val z: Float)

/** The layer of [Feed] the scene round this UI draws on, for the pins in it. Null outside a scene. */
val LocalStageLayer = staticCompositionLocalOf<Any?> { null }

/**
 * A piece of UI that belongs to a spot in the world, such as the chip over a building site. Compose
 * lays it out there and keeps its taps and its words for TalkBack, but Godot draws it, from a
 * picture taken each time it is drawn anew. Drawn by Compose it slid over the village as the camera
 * moved, because the two draw their frames at different times. Where no engine runs, as in previews
 * and tests, Compose draws it after all.
 */
class WorldPin internal constructor(private val owner: Any?, internal val layer: GraphicsLayer?, private val scale: () -> Float, private val alpha: () -> Float) {
    internal val id = ids.incrementAndGet()

    /**
     * It stands with its top left corner [offset] pixels from where [world] shows, or from a point
     * world.y over [actor]. Call it while placing, so it runs again as its place changes.
     */
    fun stand(world: Spot3, offset: Offset, size: IntSize, actor: Int = -1) {
        if (owner == null || layer == null) return
        Feed.pin(owner, id, Pin(world.x, world.y, world.z, offset.x + size.width / 2f, offset.y + size.height / 2f, scale(), alpha(), actor))
    }

    /** Says that the thing was drawn anew and wants a new picture. Two in a row are one. */
    private val drawn = Channel<Unit>(Channel.CONFLATED)

    /**
     * Goes round the look, inside the layout and outside the background: it hides the thing and
     * records it for Godot. The empty layer keeps a move or a neighbour's change from drawing it anew.
     */
    val look: Modifier = if (layer == null) Modifier.graphicsLayer { val s = scale(); scaleX = s; scaleY = s; this.alpha = alpha() }
    else Modifier.graphicsLayer().drawWithContent {
        val m = MARGIN.roundToPx()
        layer.record(IntSize(this.size.width.roundToInt() + 2 * m, this.size.height.roundToInt() + 2 * m)) {
            translate(m.toFloat(), m.toFloat()) { this@drawWithContent.drawContent() }
        }
        drawn.trySend(Unit)
    }

    /** Takes a picture each time the thing is drawn anew and hands it to Godot. */
    internal suspend fun send() {
        val l = layer ?: return
        val o = owner ?: return
        for (again in drawn) send(o, l)
    }

    private suspend fun send(o: Any, l: GraphicsLayer) {
        val shot = l.toImageBitmap().asAndroidBitmap()
        val w = shot.width
        val h = shot.height
        val pixels = withContext(Dispatchers.Default) {
            val soft = if (shot.config == Bitmap.Config.ARGB_8888) shot else shot.copy(Bitmap.Config.ARGB_8888, false)
            ByteArray(w * h * 4).also { soft.copyPixelsToBuffer(ByteBuffer.wrap(it)) }
        }
        Feed.picture(o, id, w, h, pixels)
    }

    private companion object {
        val ids = AtomicInteger()

        /** Room round the picture for the shadow under a plaque. */
        val MARGIN = 14.dp
    }
}

/**
 * A [WorldPin] that keeps its picture up to date by itself. [scale] and [alpha] can move every frame
 * without a new picture, so a press or a pop goes there. An animated graphicsLayer inside the thing
 * does not draw it anew, and Godot would keep showing its first frame.
 */
@Composable
fun rememberWorldPin(scale: () -> Float = { 1f }, alpha: () -> Float = { 1f }): WorldPin {
    val owner = LocalStageLayer.current.takeIf { Stage.started }
    val layer = if (owner == null) null else rememberGraphicsLayer()
    val scaleNow by rememberUpdatedState(scale)
    val alphaNow by rememberUpdatedState(alpha)
    val pin = remember(owner, layer) { WorldPin(owner, layer, { scaleNow() }, { alphaNow() }) }
    if (owner != null) {
        DisposableEffect(pin) { onDispose { Feed.unpin(owner, pin.id) } }
        LaunchedEffect(pin) { pin.send() }
    }
    return pin
}

/**
 * Lays the thing out at [world] on a scene seen through [cam] and lets Godot draw it there ([WorldPin]).
 * [offset] is where its top left corner sits from that point, for its own size.
 */
fun Modifier.pinned(
    pin: WorldPin, cam: IsoCam, view: IntSize, world: () -> Spot3,
    fit: Density.(Constraints) -> Constraints = { it },
    actor: Int = -1,
    /** Where the thing stands for Compose when it follows an [actor], whose place [world] does not tell. */
    follow: (() -> Spot3)? = null,
    offset: Density.(IntSize) -> Offset,
): Modifier = layout { m, c ->
    val p = m.measure(fit(c.copy(minWidth = 0, minHeight = 0)))
    layout(p.width, p.height) {
        val by = offset(IntSize(p.width, p.height))
        pin.stand(world(), by, IntSize(p.width, p.height), actor)
        val at = (follow ?: world)().let { cam.screen(it.x, it.y, it.z, view) } + by
        p.place(at.x.roundToInt(), at.y.roundToInt())
    }
}.then(pin.look)
