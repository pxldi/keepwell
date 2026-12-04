package app.keepwell.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Drawn icons in one 2px stroke on a 24-unit grid, so they share a weight with the stakes. */
enum class GlyphKind { Jar, Focus, Glasshouse, Drop, Plus, Play, Close, Check, Cocoon }

@Composable
fun Glyph(kind: GlyphKind, color: Color, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Canvas(modifier.size(size)) {
        val u = this.size.width / 24f
        val st = Stroke(width = 2f * u, cap = StrokeCap.Round)
        when (kind) {
            GlyphKind.Jar -> {
                drawRoundRect(color, Offset(7 * u, 2 * u), Size(10 * u, 3 * u), CornerRadius(u), style = st)
                drawPath(path(u) { moveTo(6f, 6f); lineTo(18f, 6f); lineTo(18f, 19f); quadraticTo(18f, 22f, 15f, 22f); lineTo(9f, 22f); quadraticTo(6f, 22f, 6f, 19f); close() }, color, style = st)
                drawPath(path(u) { moveTo(6f, 15f); quadraticTo(12f, 12f, 18f, 15f) }, color, style = st)
            }
            GlyphKind.Focus -> {
                drawCircle(color, 8 * u, Offset(12 * u, 13 * u), style = st)
                drawLine(color, Offset(12 * u, 13 * u), Offset(12 * u, 9 * u), 2 * u, StrokeCap.Round)
                drawLine(color, Offset(10 * u, 2 * u), Offset(14 * u, 2 * u), 2 * u, StrokeCap.Round)
            }
            GlyphKind.Glasshouse -> {
                drawPath(path(u) { moveTo(3f, 21f); lineTo(3f, 10f); lineTo(12f, 3f); lineTo(21f, 10f); lineTo(21f, 21f); close() }, color, style = st)
                drawLine(color, Offset(12 * u, 3 * u), Offset(12 * u, 21 * u), 2 * u, StrokeCap.Round)
                drawLine(color, Offset(3 * u, 14 * u), Offset(21 * u, 14 * u), 2 * u, StrokeCap.Round)
            }
            GlyphKind.Drop -> drop(color, u)
            GlyphKind.Plus -> {
                drawLine(color, Offset(12 * u, 5 * u), Offset(12 * u, 19 * u), 2.4f * u, StrokeCap.Round)
                drawLine(color, Offset(5 * u, 12 * u), Offset(19 * u, 12 * u), 2.4f * u, StrokeCap.Round)
            }
            GlyphKind.Play -> drawPath(path(u) { moveTo(8f, 5f); lineTo(19f, 12f); lineTo(8f, 19f); close() }, color)
            GlyphKind.Close -> {
                drawLine(color, Offset(6 * u, 6 * u), Offset(18 * u, 18 * u), 2.2f * u, StrokeCap.Round)
                drawLine(color, Offset(18 * u, 6 * u), Offset(6 * u, 18 * u), 2.2f * u, StrokeCap.Round)
            }
            GlyphKind.Cocoon -> {
                drawOval(color, Offset(7 * u, 3 * u), Size(10 * u, 18 * u), style = st)
                drawPath(path(u) { moveTo(7.6f, 9f); quadraticTo(12f, 11f, 16.4f, 8.5f) }, color, style = st)
                drawPath(path(u) { moveTo(7.4f, 15f); quadraticTo(12f, 17f, 16.6f, 14.5f) }, color, style = st)
            }
            GlyphKind.Check -> drawPath(path(u) { moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f) }, color, style = Stroke(2.4f * u, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drop(color: Color, u: Float) {
    drawPath(path(u) { moveTo(12f, 2f); cubicTo(12f, 2f, 4f, 11f, 4f, 15.5f); cubicTo(4f, 20f, 7.6f, 23f, 12f, 23f); cubicTo(16.4f, 23f, 20f, 20f, 20f, 15.5f); cubicTo(20f, 11f, 12f, 2f, 12f, 2f); close() }, color)
    drawPath(path(u) { moveTo(8.5f, 16f); quadraticTo(8.8f, 19f, 12f, 19.6f) }, Glass.Ground, style = Stroke(1.8f * u, cap = StrokeCap.Round))
}

private inline fun path(u: Float, block: ScaledPath.() -> Unit): Path = ScaledPath(u).apply(block).path

private class ScaledPath(val u: Float) {
    val path = Path()
    fun moveTo(x: Float, y: Float) = path.moveTo(x * u, y * u)
    fun lineTo(x: Float, y: Float) = path.lineTo(x * u, y * u)
    fun quadraticTo(x1: Float, y1: Float, x2: Float, y2: Float) = path.quadraticTo(x1 * u, y1 * u, x2 * u, y2 * u)
    fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) =
        path.cubicTo(x1 * u, y1 * u, x2 * u, y2 * u, x3 * u, y3 * u)
    fun close() = path.close()
}
