package app.keepwell.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** The dark ground behind screens with no scene: warm at the centre, near black at the edge. */
val Backdrop = Brush.radialGradient(listOf(Color(0xFF3A2416), Color(0xFF1A100A), Color(0xFF0C0806)), radius = 1500f)

/**
 * The world layer behind a screen's HUD: the backdrop and whatever [content] draws, full bleed.
 * With [see], the layer is clear and the 3D scene Godot draws under the window shows through.
 */
@Composable
fun World(modifier: Modifier = Modifier, see: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().then(if (see) Modifier else Modifier.background(Backdrop)), content = content)
}
