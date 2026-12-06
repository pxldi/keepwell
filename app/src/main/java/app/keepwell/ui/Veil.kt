package app.keepwell.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import app.keepwell.ui.kit.KwMotion
import app.keepwell.stage.Feed

/**
 * Cloud over the whole window while the app moves between the village and the campaign map.
 * Godot keeps drawing the old scene until every model of the new one is loaded, so the swap
 * happens under the cloud.
 */
class Veil {
    private val cover = Animatable(0f)
    val alpha: Float get() = cover.value

    /** Draws the cloud in, runs [swap], waits until Godot shows the new scene, then lifts the cloud. */
    suspend fun across(reduced: Boolean, swap: () -> Unit) {
        if (reduced) { swap(); return }
        cover.animateTo(1f, KwMotion.enter(KwMotion.Base))
        val from = Feed.top()
        swap()
        Feed.awaitSwap(from)
        cover.animateTo(0f, KwMotion.move(KwMotion.Slow))
    }
}

/** The cloud of [veil]. It takes every touch while it shows, so nothing is tapped mid-swap. */
@Composable
fun VeilLayer(veil: Veil) {
    if (veil.alpha <= 0f) return
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = veil.alpha }
            .background(Brush.verticalGradient(listOf(Color(0xFFF4F1EA), Color(0xFFDCE4EC), Color(0xFFC6D6E6))))
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
    )
}
