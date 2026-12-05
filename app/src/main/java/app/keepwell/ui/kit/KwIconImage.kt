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
 * The icon behind [KwIcon] as a Painter. A name resolves to a vector drawable (UI glyphs) or a
 * density-bucket WebP (3D renders of things in the world); callers never need to know which.
 */
@Composable
fun KwIcon.painter(): Painter = painterResource(res)

/**
 * One icon at [size]. [dull] greys it out the way the mockups dim an unearned star or a locked
 * item (grayscale, then darker).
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

// CSS grayscale(1) brightness(.55): luminance weights, then scaled down.
private val DullFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        FloatArray(20).also { m ->
            val b = 0.55f
            for (row in 0..2) {
                m[row * 5 + 0] = 0.2126f * b
                m[row * 5 + 1] = 0.7152f * b
                m[row * 5 + 2] = 0.0722f * b
            }
            m[18] = 0.75f
        }
    )
)
