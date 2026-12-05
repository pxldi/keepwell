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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Drawn icons in one 2px stroke on a 24-unit grid, so they share a weight with the stakes. */
enum class GlyphKind {
    Focus, Plus, Play, Close, Check, Village, Army, Campaign, Food, Timber, Stone, Lore, Iron, Relic, Work, Star, StarEmpty, Shield, Hammer, Move, Up, Ember,
}

@Composable
fun Glyph(kind: GlyphKind, color: Color, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Canvas(modifier.size(size)) {
        val u = this.size.width / 24f
        val st = Stroke(width = 2f * u, cap = StrokeCap.Round)
        when (kind) {
            GlyphKind.Focus -> {
                drawCircle(color, 8 * u, Offset(12 * u, 13 * u), style = st)
                drawLine(color, Offset(12 * u, 13 * u), Offset(12 * u, 9 * u), 2 * u, StrokeCap.Round)
                drawLine(color, Offset(10 * u, 2 * u), Offset(14 * u, 2 * u), 2 * u, StrokeCap.Round)
            }
            GlyphKind.Plus -> {
                drawLine(color, Offset(12 * u, 5 * u), Offset(12 * u, 19 * u), 2.4f * u, StrokeCap.Round)
                drawLine(color, Offset(5 * u, 12 * u), Offset(19 * u, 12 * u), 2.4f * u, StrokeCap.Round)
            }
            GlyphKind.Play -> drawPath(path(u) { moveTo(8f, 5f); lineTo(19f, 12f); lineTo(8f, 19f); close() }, color)
            GlyphKind.Close -> {
                drawLine(color, Offset(6 * u, 6 * u), Offset(18 * u, 18 * u), 2.2f * u, StrokeCap.Round)
                drawLine(color, Offset(18 * u, 6 * u), Offset(6 * u, 18 * u), 2.2f * u, StrokeCap.Round)
            }
            GlyphKind.Village -> drawPath(path(u) { moveTo(3f, 20f); lineTo(3f, 10f); lineTo(8f, 6f); lineTo(13f, 10f); lineTo(13f, 20f); moveTo(13f, 20f); lineTo(13f, 13f); lineTo(21f, 13f); lineTo(21f, 20f); moveTo(2f, 20f); lineTo(22f, 20f) }, color, style = st)
            GlyphKind.Army, GlyphKind.Shield -> drawPath(path(u) { moveTo(12f, 3f); lineTo(19f, 6f); lineTo(19f, 12f); cubicTo(19f, 16f, 16f, 19f, 12f, 21f); cubicTo(8f, 19f, 5f, 16f, 5f, 12f); lineTo(5f, 6f); close() }, color, style = st)
            GlyphKind.Campaign -> drawPath(path(u) { moveTo(3f, 6f); lineTo(9f, 4f); lineTo(15f, 6f); lineTo(21f, 4f); lineTo(21f, 18f); lineTo(15f, 20f); lineTo(9f, 18f); lineTo(3f, 20f); close(); moveTo(9f, 4f); lineTo(9f, 18f); moveTo(15f, 6f); lineTo(15f, 20f) }, color, style = st)
            GlyphKind.Food -> {
                drawLine(color, Offset(12 * u, 22 * u), Offset(12 * u, 6 * u), 2 * u, StrokeCap.Round)
                for (y in listOf(8f, 12f, 16f)) {
                    drawOval(color, Offset(7.5f * u, (y - 2.5f) * u), Size(4.5f * u, 3.4f * u))
                    drawOval(color, Offset(12f * u, (y - 2.5f) * u), Size(4.5f * u, 3.4f * u))
                }
                drawOval(color, Offset(10f * u, 2f * u), Size(4f * u, 4.5f * u))
            }
            GlyphKind.Timber -> {
                drawRoundRect(color, Offset(3 * u, 8 * u), Size(18 * u, 8 * u), CornerRadius(4 * u))
                drawCircle(Glass.Deep, 2.6f * u, Offset(17 * u, 12 * u))
                drawCircle(color, 1f * u, Offset(17 * u, 12 * u))
            }
            GlyphKind.Stone -> drawPath(path(u) { moveTo(4f, 18f); lineTo(6f, 9f); lineTo(12f, 5f); lineTo(19f, 8f); lineTo(21f, 17f); lineTo(14f, 20f); close() }, color)
            GlyphKind.Lore -> {
                drawPath(path(u) { moveTo(12f, 6f); cubicTo(9f, 4f, 5f, 4f, 3f, 5f); lineTo(3f, 19f); cubicTo(5f, 18f, 9f, 18f, 12f, 20f); cubicTo(15f, 18f, 19f, 18f, 21f, 19f); lineTo(21f, 5f); cubicTo(19f, 4f, 15f, 4f, 12f, 6f); close() }, color, style = st)
                drawLine(color, Offset(12 * u, 6 * u), Offset(12 * u, 20 * u), 2 * u)
            }
            GlyphKind.Iron -> drawPath(path(u) { moveTo(3f, 17f); lineTo(6f, 9f); lineTo(18f, 9f); lineTo(21f, 17f); close() }, color)
            GlyphKind.Ember -> {
                drawPath(path(u) { moveTo(12f, 2f); cubicTo(16f, 7f, 19f, 10f, 19f, 15f); cubicTo(19f, 19f, 16f, 22f, 12f, 22f); cubicTo(8f, 22f, 5f, 19f, 5f, 15f); cubicTo(5f, 11f, 9f, 9f, 12f, 2f); close() }, color)
                drawPath(path(u) { moveTo(12f, 12f); cubicTo(14f, 14f, 15f, 16f, 15f, 17.5f); cubicTo(15f, 19.2f, 13.6f, 20f, 12f, 20f); cubicTo(10.4f, 20f, 9f, 19.2f, 9f, 17.5f); cubicTo(9f, 16f, 10.5f, 14.5f, 12f, 12f); close() }, Glass.Deep)
            }
            GlyphKind.Relic -> drawPath(path(u) { moveTo(12f, 2f); lineTo(19f, 9f); lineTo(12f, 22f); lineTo(5f, 9f); close() }, color)
            GlyphKind.Work, GlyphKind.Hammer -> {
                drawLine(color, Offset(6 * u, 20 * u), Offset(15 * u, 9 * u), 2.6f * u, StrokeCap.Round)
                drawPath(path(u) { moveTo(11f, 5f); lineTo(16f, 2f); lineTo(22f, 8f); lineTo(19f, 11f); close() }, color)
            }
            GlyphKind.Star, GlyphKind.StarEmpty -> {
                val star = path(u) {
                    for (i in 0 until 10) {
                        val a = -Math.PI / 2 + i * Math.PI / 5
                        val r = if (i % 2 == 0) 10f else 4.4f
                        val x = 12f + r * kotlin.math.cos(a).toFloat()
                        val y = 12.5f + r * kotlin.math.sin(a).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                if (kind == GlyphKind.Star) drawPath(star, color) else drawPath(star, color, style = Stroke(1.6f * u, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
            GlyphKind.Move -> {
                drawLine(color, Offset(12 * u, 3 * u), Offset(12 * u, 21 * u), 2 * u, StrokeCap.Round)
                drawLine(color, Offset(3 * u, 12 * u), Offset(21 * u, 12 * u), 2 * u, StrokeCap.Round)
                drawPath(path(u) { moveTo(9f, 6f); lineTo(12f, 3f); lineTo(15f, 6f); moveTo(9f, 18f); lineTo(12f, 21f); lineTo(15f, 18f); moveTo(6f, 9f); lineTo(3f, 12f); lineTo(6f, 15f); moveTo(18f, 9f); lineTo(21f, 12f); lineTo(18f, 15f) }, color, style = st)
            }
            GlyphKind.Up -> drawPath(path(u) { moveTo(5f, 13f); lineTo(12f, 5f); lineTo(19f, 13f); moveTo(12f, 5f); lineTo(12f, 20f) }, color, style = st)
            GlyphKind.Check -> drawPath(path(u) { moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f) }, color, style = Stroke(2.4f * u, cap = StrokeCap.Round))
        }
    }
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
