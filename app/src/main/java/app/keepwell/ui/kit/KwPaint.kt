package app.keepwell.ui.kit

import android.graphics.Matrix
import android.graphics.RadialGradient
import androidx.compose.runtime.Immutable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sqrt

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

/** A solid ring outside the box, as CSS `box-shadow: 0 0 0 <outset> <color>`. */
@Immutable
data class Ring(val outset: Dp, val color: Color)

/** A blurred shadow, as one CSS box-shadow entry. Inset shadows paint inside the shape. */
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
 * Paints a framed surface the way the mockups' CSS does: drop shadows, then rings drawn outward
 * from the edge (largest first), then the fill, then inset shadows.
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

// CSS grows a spread ring's corner radius by the spread, so a sharp corner stays sharp.
private fun corner(r: Float, outset: Float, size: Size): CornerRadius {
    if (r <= 0f) return CornerRadius.Zero
    val capped = minOf(r, size.minDimension / 2f) + outset
    return CornerRadius(capped, capped)
}

/**
 * CSS `radial-gradient(circle|ellipse at <ax> <ay>, ...)` with the default farthest-corner size.
 * [ax] and [ay] are fractions of the box; [stops] pair a position (0..1) with a colour.
 */
@Immutable
class CssRadial(
    private val ax: Float,
    private val ay: Float,
    private val ellipse: Boolean,
    private val stops: List<Pair<Float, Color>>,
) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val cx = size.width * ax
        val cy = size.height * ay
        val dx = max(cx, size.width - cx).coerceAtLeast(1f)
        val dy = max(cy, size.height - cy).coerceAtLeast(1f)
        val colors = stops.map { it.second }
        val pos = stops.map { it.first }
        if (!ellipse) return RadialGradientShader(Offset(cx, cy), hypot(dx, dy), colors, pos)
        // A farthest-corner ellipse keeps the farthest-side aspect and passes through the corner.
        val rx = dx * sqrt(2f)
        val ry = dy * sqrt(2f)
        return RadialGradient(cx, cy, rx, colors.map { it.toArgb() }.toIntArray(), pos.toFloatArray(), android.graphics.Shader.TileMode.CLAMP)
            .apply { setLocalMatrix(Matrix().apply { setScale(1f, ry / rx, cx, cy) }) }
    }

    override fun equals(other: Any?) =
        other is CssRadial && other.ax == ax && other.ay == ay && other.ellipse == ellipse && other.stops == stops

    override fun hashCode() = ((ax.hashCode() * 31 + ay.hashCode()) * 31 + ellipse.hashCode()) * 31 + stops.hashCode()
}

/** Shorthands for the fills the mockups repeat. */
object KwBrush {
    fun vertical(top: Color, bottom: Color): Brush = Brush.verticalGradient(listOf(top, bottom))

    /** Enamel lit from above: buttons, tiles and pills. */
    fun enamel(hi: Color, lo: Color): Brush = CssRadial(0.5f, 0.25f, false, listOf(0f to hi, 0.8f to lo))

    /** A brass or gold disc lit from the upper left. */
    fun disc(hi: Color, mid: Color, lo: Color, midAt: Float = 0.6f): Brush =
        CssRadial(0.4f, 0.3f, false, listOf(0f to hi, midAt to mid, 1f to lo))

    val Parchment: Brush = CssRadial(
        0.5f, 0.1f, true,
        listOf(0f to KwColors.ParchmentHi, 0.7f to KwColors.Parchment, 1f to KwColors.ParchmentLo),
    )
    val Live: Brush = CssRadial(0.3f, 0f, true, listOf(0f to KwColors.LiveHi, 0.8f to KwColors.LiveLo))
    val Selected: Brush = vertical(KwColors.SelectedHi, KwColors.SelectedLo)
    val Hearth: Brush = CssRadial(0.5f, 0.62f, false, listOf(0f to KwColors.HearthHi, 0.72f to KwColors.HearthLo))
    val WaxSeal: Brush = CssRadial(0.38f, 0.32f, false, listOf(0f to KwColors.WaxHi, 0.55f to KwColors.Wax, 1f to KwColors.WaxLo))
}

/** Shadow sets the mockups repeat. */
object KwShadow {
    /** Bronze rim in a dark outline: the frame of sheets and cards. */
    val SheetRings = listOf(Ring(2.dp, KwColors.Bronze), Ring(3.5.dp, KwColors.Outline))
    val ButtonRings = listOf(Ring(2.dp, KwColors.RimGold), Ring(3.5.dp, KwColors.Outline))
    val TileRings = listOf(Ring(2.5.dp, KwColors.RimGold), Ring(4.5.dp, KwColors.Outline))
    val Gloss = listOf(
        BoxShadow(y = 3.dp, blur = 4.dp, color = Color.White.copy(alpha = 0.25f), inset = true),
        BoxShadow(y = (-4).dp, blur = 6.dp, color = Color.Black.copy(alpha = 0.2f), inset = true),
    )
    val Button = listOf(BoxShadow(y = 5.dp, blur = 10.dp, color = Color.Black.copy(alpha = 0.35f))) + Gloss
    val Card = listOf(BoxShadow(y = 10.dp, blur = 24.dp, color = Color.Black.copy(alpha = 0.5f)))
    val Lifted = listOf(BoxShadow(y = 3.dp, blur = 8.dp, color = Color.Black.copy(alpha = 0.45f)))
}
