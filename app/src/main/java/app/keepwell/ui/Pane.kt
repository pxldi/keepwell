package app.keepwell.ui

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

/** The blur source every pane samples. Godot draws the 3D scene on its own surface, so only Compose content is in it. */
val LocalHaze = staticCompositionLocalOf<HazeState?> { null }

/** The ground behind every screen: lit at the centre. */
val GroundGradient = Brush.radialGradient(listOf(Glass.Air, Glass.Ground, Glass.Deep), radius = 1500f)

/**
 * Pane glass: frosted controls over the scene. It blurs the Compose content behind it.
 * [fallbackColor] only shows if the blur cannot run.
 */
private val PaneGlass = GlassStyle.regular.then {
    // Darkened toward Deep so Muted text stays readable over the bright moss behind it.
    tint(Glass.Deep.copy(alpha = 0.45f))
    fallbackColor(Glass.Ground.copy(alpha = 0.94f))
}

/**
 * Draws a glass pane behind the content and clips the content (and its ripple) to [shape].
 * [fill] is how much Deep lies under the glass. [interaction] lets the glass answer a press the way
 * the clickable sees it.
 */
@Composable
fun Modifier.pane(
    shape: RoundedCornerShape,
    tint: Color? = null,
    fill: Float = 0.6f,
    interaction: MutableInteractionSource? = null,
): Modifier {
    val state = LocalHaze.current ?: return clip(shape).background(Glass.Ground)
    val style = remember(shape, tint) { PaneGlass.then { shape(shape); if (tint != null) tint(tint) } }
    // Haze only sees Compose content, so over the 3D scene the glass is close to clear. The fill keeps
    // text readable over the white cloud bank.
    return background(Glass.Deep.copy(alpha = fill), shape)
        .hazeGlass(HazeInput.Backdrop(state), style, interactionSource = interaction).clip(shape)
}
