package app.keepwell.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.chrisbanes.haze.hazeSource

/**
 * The world layer behind a screen's glass: the ground gradient and whatever [content] draws, full
 * bleed. Every pane samples this layer, so it is the only Haze source. With [see], the layer is
 * clear and the 3D scene Godot draws under the window shows through; Godot draws the gradient.
 */
@Composable
fun World(modifier: Modifier = Modifier, see: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val haze = LocalHaze.current
    Box(
        modifier.fillMaxSize().then(if (haze != null) Modifier.hazeSource(haze) else Modifier).then(if (see) Modifier else Modifier.background(GroundGradient)),
        content = content,
    )
}
