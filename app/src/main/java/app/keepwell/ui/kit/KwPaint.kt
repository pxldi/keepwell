package app.keepwell.ui.kit

import androidx.compose.runtime.Immutable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** Per-corner radii. The frame rings need the radii themselves, which a Shape does not expose. */
@Immutable
data class Corners(val topStart: Dp, val topEnd: Dp, val bottomEnd: Dp, val bottomStart: Dp) {
    constructor(all: Dp) : this(all, all, all, all)

    val shape: Shape get() = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)

    companion object {
        fun top(r: Dp) = Corners(r, r, 0.dp, 0.dp)
        val Circle = Corners(999.dp)
    }
}

/** A solid ring outside the box, <outset> wide. */
@Immutable
data class Ring(val outset: Dp, val color: Color)

/** A blurred shadow. Inset shadows paint inside the shape. */
@Immutable
data class BoxShadow(
    val y: Dp,
    val blur: Dp,
    val color: Color,
    val x: Dp = 0.dp,
    val spread: Dp = 0.dp,
    val inset: Boolean = false,
)

/**
 * Paints a surface: drop shadows, then rings drawn outward from the edge (largest first), then the
 * fill, then inset shadows.
 * Rings draw outside the layout bounds, so give the component room for them.
 */
fun Modifier.kwFrame(
    corners: Corners,
    fill: Brush,
    rings: List<Ring> = emptyList(),
    shadows: List<BoxShadow> = emptyList(),
): Modifier {
    val shape = corners.shape
    var m = this
    for (s in shadows) if (!s.inset) {
        m = m.dropShadow(shape, Shadow(radius = s.blur, color = s.color, offset = DpOffset(s.x, s.y), spread = s.spread))
    }
    if (rings.isNotEmpty()) m = m.drawBehind {
        for (ring in rings.sortedByDescending { it.outset }) {
            val o = ring.outset.toPx()
            val path = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = -o, top = -o, right = size.width + o, bottom = size.height + o,
                        topLeftCornerRadius = corner(corners.topStart.toPx(), o, size),
                        topRightCornerRadius = corner(corners.topEnd.toPx(), o, size),
                        bottomRightCornerRadius = corner(corners.bottomEnd.toPx(), o, size),
                        bottomLeftCornerRadius = corner(corners.bottomStart.toPx(), o, size),
                    )
                )
            }
            drawPath(path, ring.color)
        }
    }
    m = m.background(fill, shape)
    for (s in shadows) if (s.inset) {
        m = m.innerShadow(shape, Shadow(radius = s.blur, color = s.color, offset = DpOffset(s.x, s.y), spread = s.spread))
    }
    return m
}

// A ring's corner grows with the ring, so it stays parallel to the edge; a sharp corner stays sharp.
private fun corner(r: Float, outset: Float, size: Size): CornerRadius {
    if (r <= 0f) return CornerRadius.Zero
    val capped = minOf(r, size.minDimension / 2f) + outset
    return CornerRadius(capped, capped)
}

/** Shorthands for the fills the kit repeats. */
object KwBrush {
    fun solid(c: Color): Brush = SolidColor(c)

    fun vertical(top: Color, bottom: Color): Brush = Brush.verticalGradient(listOf(top, bottom))

    val Card: Brush = SolidColor(KwColors.Card)
    val Page: Brush = SolidColor(KwColors.Page)
    val Well: Brush = SolidColor(KwColors.Well)
    val Glass: Brush = SolidColor(KwColors.Glass)
}

/** The shadows of the look: wide, faint and plum, so things float a little and nothing has an edge. */
object KwShadow {
    /** A card on the page. */
    val Row = listOf(BoxShadow(y = 2.dp, blur = 10.dp, color = KwColors.Shade.copy(alpha = 0.06f)))
    /** A pill or a card over the village. */
    val Float = listOf(BoxShadow(y = 4.dp, blur = 16.dp, color = KwColors.Shade.copy(alpha = 0.18f)))
    /** A sheet or a card that takes the whole screen's attention. */
    val Card = listOf(BoxShadow(y = 12.dp, blur = 36.dp, color = KwColors.Shade.copy(alpha = 0.26f)))
}
