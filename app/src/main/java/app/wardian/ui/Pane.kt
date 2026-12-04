package app.wardian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

/** The blur source every pane samples: the 3D scene and its background. */
val LocalHaze = staticCompositionLocalOf<HazeState?> { null }

/** The ground behind every vessel: lit at the centre, where the jar stands. */
val GroundGradient = Brush.radialGradient(listOf(Glass.Air, Glass.Ground, Glass.Deep), radius = 1500f)

/**
 * Pane glass: the vessel's own glass, as controls. Android 13 and later refract and blur what is
 * behind it; 12 blurs it; older versions draw [fallbackColor] instead.
 */
private val PaneGlass = GlassStyle.regular.then {
    // Darkened toward Deep so Muted text stays readable over the bright moss behind it.
    tint(Glass.Deep.copy(alpha = 0.45f))
    fallbackColor(Glass.Ground.copy(alpha = 0.94f))
}

/**
 * Draws a glass pane behind the content and clips the content (and its ripple) to [shape].
 * [interaction] lets the glass answer a press the way the clickable sees it.
 */
@Composable
fun Modifier.pane(
    shape: RoundedCornerShape,
    tint: Color? = null,
    interaction: MutableInteractionSource? = null,
): Modifier {
    val state = LocalHaze.current ?: return clip(shape).background(Glass.Ground)
    val style = remember(shape, tint) { PaneGlass.then { shape(shape); if (tint != null) tint(tint) } }
    return hazeGlass(HazeInput.Backdrop(state), style, interactionSource = interaction).clip(shape)
}
