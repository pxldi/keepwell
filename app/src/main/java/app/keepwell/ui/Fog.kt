package app.keepwell.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.random.Random

private data class Droplet(val x: Float, val y: Float, val r: Float)

/**
 * Condensation on the glass. While [interactive], a finger drag wipes it; once enough is wiped,
 * [onWiped] fires (the start of the 2-minute timer). [density] 0..1 scales the fog, which the
 * focus screen uses to build condensation as the session runs.
 */
@Composable
fun Fog(
    density: Float,
    interactive: Boolean,
    onWiped: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    val current = remember { mutableStateListOf<Offset>() }
    var wipedLength by remember { mutableFloatStateOf(0f) }
    val shown by animateFloatAsState(density, tween(if (density < 0.01f) 1400 else 600), label = "fog")
    val drops = remember {
        val rnd = Random(11)
        List(46) { Droplet(rnd.nextFloat(), rnd.nextFloat() * 0.7f, 1.5f + rnd.nextFloat() * 4f) }
    }
    if (shown <= 0.01f) return

    val gestures = if (interactive) Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { current.clear(); current.add(it) },
            onDragEnd = {
                strokes.add(current.toList()); current.clear()
            },
        ) { change, drag ->
            current.add(change.position)
            wipedLength += drag.getDistance()
            // About one and a half widths of the jar (0.6 of the canvas) counts as a wipe.
            if (wipedLength > size.width * 0.9f) {
                wipedLength = Float.NEGATIVE_INFINITY
                onWiped()
            }
        }
    } else Modifier

    Canvas(
        modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen; alpha = shown }
            .then(gestures),
    ) {
        val w = size.width
        val h = size.height
        val top = h * 0.15f
        val bottom = h * 0.68f
        // The jar's outline at the home camera position: neck, shoulder, body, rounded base.
        // Fog outside it would hang in the air beside the glass.
        val jar = Path().apply {
            moveTo(w * 0.27f, top)
            lineTo(w * 0.73f, top)
            lineTo(w * 0.73f, h * 0.18f)
            cubicTo(w * 0.80f, h * 0.19f, w * 0.81f, h * 0.22f, w * 0.81f, h * 0.27f)
            lineTo(w * 0.81f, bottom - w * 0.06f)
            quadraticTo(w * 0.81f, bottom, w * 0.75f, bottom)
            lineTo(w * 0.25f, bottom)
            quadraticTo(w * 0.19f, bottom, w * 0.19f, bottom - w * 0.06f)
            lineTo(w * 0.19f, h * 0.27f)
            cubicTo(w * 0.19f, h * 0.22f, w * 0.20f, h * 0.19f, w * 0.27f, h * 0.18f)
            close()
        }
        clipPath(jar) {
            drawRect(
                Brush.verticalGradient(
                    0f to Color(0x80E8F6F2),
                    0.12f to Color(0xC8E8F6F2),
                    0.62f to Color(0x9EE8F6F2),
                    1f to Color(0x00E8F6F2),
                    startY = top, endY = bottom,
                ),
            )
            drops.forEach { d ->
                drawCircle(Color(0xB3FFFFFF), d.r * density * 1.4f, Offset(w * (0.2f + d.x * 0.6f), top + (bottom - top) * d.y))
            }
        }
        // Thinner at the curved sides, where the glass turns away from the eye.
        drawRect(
            Brush.horizontalGradient(
                0.19f to Color(0x55000000),
                0.32f to Color.Black,
                0.68f to Color.Black,
                0.81f to Color(0x55000000),
            ),
            blendMode = BlendMode.DstIn,
        )
        val wipe = Stroke(width = size.width * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        (strokes + listOf(current.toList())).forEach { pts ->
            if (pts.size < 2) return@forEach
            val p = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
            drawPath(p, Color.Black, style = wipe, blendMode = BlendMode.Clear)
        }
    }
}
