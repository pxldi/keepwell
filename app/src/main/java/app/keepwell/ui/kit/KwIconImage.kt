package app.keepwell.ui.kit

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp

/**
 * One icon at [size]. [dull] greys it out the way the mockups dim an unearned star or a locked
 * item (grayscale, then darker).
 */
@Composable
fun KwIconImage(icon: KwIcon, size: Dp, modifier: Modifier = Modifier, dull: Boolean = false) {
    Image(
        painter = painterResource(icon.res),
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
