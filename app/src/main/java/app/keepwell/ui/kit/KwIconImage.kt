package app.keepwell.ui.kit

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp

/**
 * The icon behind [KwIcon] as a Painter: a vector, or for things that stand in the world a render of
 * their own model. Callers never need to know which.
 */
@Composable
fun KwIcon.painter(): Painter = painterResource(res)

/**
 * One icon at [size]. [dull] turns it into a pale grey shape, for an unearned star or a locked item.
 */
@Composable
fun KwIconImage(icon: KwIcon, size: Dp, modifier: Modifier = Modifier, dull: Boolean = false) =
    KwIconImage(icon.painter(), size, modifier, dull)

/** Any painter drawn as a kit icon, for art that is not in [KwIcon] yet. */
@Composable
fun KwIconImage(painter: Painter, size: Dp, modifier: Modifier = Modifier, dull: Boolean = false) {
    Image(
        painter = painter,
        contentDescription = null,
        modifier = modifier.size(size),
        colorFilter = if (dull) DullFilter else null,
    )
}

// Grey by luminance, then lifted most of the way to the page, so a dull icon reads as an empty place.
private val DullFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        FloatArray(20).also { m ->
            for (row in 0..2) {
                m[row * 5 + 0] = 0.2126f * 0.28f
                m[row * 5 + 1] = 0.7152f * 0.28f
                m[row * 5 + 2] = 0.0722f * 0.28f
                m[row * 5 + 4] = 150f
            }
            m[18] = 1f
        },
    ),
)
