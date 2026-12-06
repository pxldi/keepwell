package app.keepwell.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import app.keepwell.ui.kit.KwMotion
import app.keepwell.stage.Feed
import kotlin.math.sqrt

/**
 * Cloud over the whole window while the app moves between the village, a battle and the campaign
 * map. Godot keeps drawing the old scene until every model of the new one is loaded, so the swap
 * happens under the cloud.
 */
class Veil {
    private val cover = Animatable(0f)
    val alpha: Float get() = cover.value
    private var moving = false

    /**
     * Draws the cloud in, runs [swap], waits until Godot shows the new scene, then parts the cloud.
     * A second call while the cloud moves is dropped, so a double tap swaps once.
     */
    suspend fun across(reduced: Boolean, swap: () -> Unit) {
        if (reduced) { swap(); return }
        if (moving) return
        moving = true
        try {
            cover.animateTo(1f, KwMotion.enter(KwMotion.Base))
            val from = Feed.top()
            swap()
            Feed.awaitSwap(from)
            cover.animateTo(0f, KwMotion.move(KwMotion.Flight))
        } finally {
            moving = false
        }
    }
}

/** The cloud of [veil]. It takes every touch while it shows, so nothing is tapped mid-swap. */
@Composable
fun VeilLayer(veil: Veil) {
    if (veil.alpha <= 0f) return
    VeilCloud(
        veil.alpha,
        Modifier.fillMaxSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
    )
}

/**
 * The veil's cloud at [cover], from 0 (gone) to 1 (the window hidden). Two banks of puffs close in
 * from the sides over a pale sky and part the same way, so the scene opens up between them. A flat
 * pale fill read as a blank screen while the map loaded.
 */
@Composable
fun VeilCloud(cover: Float, modifier: Modifier = Modifier) = Box(modifier.fillMaxSize()) {
    // The sky goes under the banks, so the gap between them shows the scene under it.
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFDCE4EC), Color(0xFFB9C9DC))), alpha = cover * cover)
    }
    // The puffs are drawn whole and faded as one, so where they overlap they do not show through each other.
    Canvas(
        Modifier.fillMaxSize().graphicsLayer {
            alpha = sqrt(cover)
            compositingStrategy = CompositingStrategy.Offscreen
        },
    ) {
        val w = size.width
        val h = size.height
        val spread = (1f - cover) * w * 0.85f
        for (p in PUFFS) {
            val x = p.x * w + if (p.x < 0.5f) -spread else spread
            val y = p.y * h
            val r = p.r * w * 0.91f
            // Flat white with a blue underside, in the cel look of the map's own cloud.
            val shade = Brush.verticalGradient(0f to Color.White, 0.6f to Color.White, 1f to Color(0xFFBFCDE0), startY = y - r, endY = y + r)
            drawCircle(shade, radius = r, center = Offset(x, y))
        }
    }
}

/** A puff of the veil: its centre in fractions of the window's width and height, its radius in widths. */
private class Puff(val x: Float, val y: Float, val r: Float)

// Two banks down the window, the left one parting left and the right one right: a big puff at each
// edge and a smaller one towards the middle in every row, drawn top to bottom so each row overlaps
// the underside of the one above.
private val PUFFS = listOf(
    Puff(0.05f, -0.06f, 0.40f), Puff(0.29f, -0.01f, 0.28f), Puff(0.98f, -0.03f, 0.46f), Puff(0.60f, 0.01f, 0.27f),
    Puff(0.04f, 0.05f, 0.37f), Puff(0.43f, 0.13f, 0.32f), Puff(0.96f, 0.06f, 0.39f), Puff(0.67f, 0.13f, 0.33f),
    Puff(0.19f, 0.16f, 0.44f), Puff(0.38f, 0.23f, 0.26f), Puff(0.88f, 0.16f, 0.49f), Puff(0.72f, 0.23f, 0.27f),
    Puff(0.20f, 0.29f, 0.48f), Puff(0.41f, 0.34f, 0.28f), Puff(0.91f, 0.29f, 0.37f), Puff(0.61f, 0.35f, 0.24f),
    Puff(0.01f, 0.41f, 0.38f), Puff(0.36f, 0.45f, 0.27f), Puff(1.00f, 0.39f, 0.41f), Puff(0.60f, 0.46f, 0.27f),
    Puff(0.08f, 0.52f, 0.39f), Puff(0.36f, 0.58f, 0.25f), Puff(0.79f, 0.50f, 0.46f), Puff(0.67f, 0.55f, 0.27f),
    Puff(0.04f, 0.62f, 0.35f), Puff(0.39f, 0.69f, 0.34f), Puff(0.94f, 0.64f, 0.34f), Puff(0.61f, 0.69f, 0.32f),
    Puff(0.09f, 0.75f, 0.44f), Puff(0.41f, 0.77f, 0.26f), Puff(0.88f, 0.72f, 0.40f), Puff(0.73f, 0.77f, 0.24f),
    Puff(0.01f, 0.83f, 0.47f), Puff(0.33f, 0.88f, 0.25f), Puff(1.00f, 0.84f, 0.37f), Puff(0.57f, 0.87f, 0.26f),
    Puff(0.15f, 0.94f, 0.35f), Puff(0.35f, 0.99f, 0.34f), Puff(0.81f, 0.95f, 0.46f), Puff(0.63f, 1.02f, 0.29f),
    Puff(0.05f, 1.06f, 0.35f), Puff(0.34f, 1.10f, 0.33f), Puff(0.96f, 1.06f, 0.35f), Puff(0.61f, 1.10f, 0.26f),
).sortedByDescending { it.y }
