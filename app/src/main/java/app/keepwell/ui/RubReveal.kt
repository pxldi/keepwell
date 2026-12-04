package app.keepwell.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.keepwell.core.ShopItem
import com.google.android.filament.Engine
import io.github.sceneview.SceneScope
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberModelInstance
import kotlin.math.hypot
import kotlin.random.Random

private const val GRID = 18
private const val CLEAN_AT = 0.62f

private data class Crumb(val x: Float, val y: Float, val vx: Float, var vy: Float, val r: Float, val color: Color, val born: Long)

/**
 * A new item arrives caked in peat. The owner rubs it clean: each patch of mud that comes off
 * ticks the phone, crumbs fall from the finger, and past [CLEAN_AT] the rest slides off.
 */
@Composable
fun RubReveal(item: ShopItem, engine: Engine, modelLoader: ModelLoader, onPlant: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val cleared = remember { BooleanArray(GRID * GRID) }
    var clearedCount by remember { mutableStateOf(0) }
    val strokes = remember { mutableStateListOf<Offset>() }
    val crumbs = remember { mutableStateListOf<Crumb>() }
    var now by remember { mutableLongStateOf(0L) }
    var done by remember { mutableStateOf(false) }
    val mudAlpha by animateFloatAsState(if (done) 0f else 1f, tween(650), label = "mud")
    val spin = remember { Animatable(0f) }
    var lastTickCount by remember { mutableFloatStateOf(0f) }

    val blobs = remember(item.id) {
        val rnd = Random(item.id.hashCode())
        List(70) { Triple(Offset(rnd.nextFloat(), rnd.nextFloat()), 0.06f + rnd.nextFloat() * 0.12f, listOf(Glass.Peat, Color(0xFF3B2416), Glass.Clay, Color(0xFF6B4126))[rnd.nextInt(4)]) }
    }
    val specks = remember(item.id) {
        val rnd = Random(item.id.hashCode() + 1)
        List(120) { Triple(Offset(rnd.nextFloat(), rnd.nextFloat()), 1.5f + rnd.nextFloat() * 3f, if (rnd.nextBoolean()) Color(0xFF2A1A10) else Color(0xFFA77A4C)) }
    }

    // One loop for the overlay's lifetime. A loop keyed on "crumbs not empty" missed crumbs added in
    // the same frame the list emptied, and those hung in the air. Frame time and System.nanoTime()
    // share a clock on Android, so crumbs are stamped with the latter.
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { t ->
                if (crumbs.isNotEmpty()) {
                    now = t
                    crumbs.removeAll { t - it.born > 900_000_000L }
                }
            }
        }
    }
    LaunchedEffect(done) {
        if (done) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            spin.animateTo(360f, tween(1600))
        }
    }

    Box(
        // The whole window frosts over: the jar stays behind the glass while the item is cleaned.
        Modifier.modalFrost(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(if (done) item.name else "Something's in the mud", style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
            Text(
                if (done) "Clean. Plant it anywhere the moss has room." else "Rub it clean.",
                style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
            )
            Spacer(Modifier.height(20.dp))
            // Only the drawing is clipped to the circle: a rub that starts just outside it still counts.
            Box(Modifier.size(300.dp)) {
                RevealViewer(engine, modelLoader, Color(0xFF12382D)) {
                    rememberModelInstance(modelLoader, "models/${item.id}.glb")?.let {
                        ModelNode(modelInstance = it, autoAnimate = false, rotation = Rotation(y = spin.value))
                    }
                }
                Canvas(
                    Modifier.fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen; alpha = mudAlpha }
                        .pointerInput(item.id) {
                            detectDragGestures { change, _ ->
                                if (done) return@detectDragGestures
                                val w = size.width.toFloat()
                                val reach = w * 0.075f
                                // A fast drag reports points far apart; fill the gap so the path is unbroken.
                                val a = change.previousPosition
                                val b = change.position
                                val steps = (hypot(b.x - a.x, b.y - a.y) / (reach * 0.5f)).toInt().coerceAtLeast(1)
                                var fresh = 0
                                for (k in 1..steps) {
                                    val p = a + (b - a) * (k.toFloat() / steps)
                                    strokes.add(p)
                                    for (gy in 0 until GRID) for (gx in 0 until GRID) {
                                        val i = gy * GRID + gx
                                        if (cleared[i]) continue
                                        val cx = (gx + 0.5f) / GRID * w
                                        val cy = (gy + 0.5f) / GRID * size.height
                                        if (hypot(cx - p.x, cy - p.y) < reach) { cleared[i] = true; fresh++ }
                                    }
                                }
                                val p = b
                                if (fresh > 0) {
                                    clearedCount += fresh
                                    val rnd = Random(clearedCount)
                                    repeat(fresh.coerceAtMost(3)) {
                                        crumbs.add(Crumb(p.x, p.y, rnd.nextFloat() * 120f - 60f, -rnd.nextFloat() * 80f, 2f + rnd.nextFloat() * 4f, blobs[rnd.nextInt(blobs.size)].third, System.nanoTime()))
                                    }
                                }
                                // A tick for every ~4% of mud removed: dense enough to feel like grit.
                                val frac = clearedCount / (GRID * GRID * 0.8f)
                                if (frac - lastTickCount > 0.04f) {
                                    lastTickCount = frac
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                }
                                if (frac >= CLEAN_AT) done = true
                            }
                        },
                ) {
                    clipPath(Path().apply { addOval(Rect(Offset.Zero, size)) }) {
                        val w = size.width
                        blobs.forEach { (o, r, c) -> drawCircle(c, r * w, Offset(o.x * w, o.y * size.height)) }
                        specks.forEach { (o, r, c) -> drawCircle(c, r, Offset(o.x * w, o.y * size.height)) }
                        strokes.forEach { drawCircle(Color.Black, w * 0.075f, it, blendMode = BlendMode.Clear) }
                    }
                }
                Canvas(Modifier.fillMaxSize()) {
                    crumbs.forEach { c ->
                        val t = (now - c.born) / 1e9f
                        if (t < 0f) return@forEach
                        val x = c.x + c.vx * t
                        val y = c.y + c.vy * t + 900f * t * t
                        drawCircle(c.color.copy(alpha = (1f - t / 0.9f).coerceIn(0f, 1f)), c.r, Offset(x, y))
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            RevealButton(done, "Plant it", onPlant)
        }
    }
}

/** The reveal's frosted window. It takes every touch its content leaves, so nothing behind reacts. */
@Composable
internal fun Modifier.modalFrost(): Modifier =
    fillMaxSize().pane(RoundedCornerShape(0.dp), tint = Glass.Deep.copy(alpha = 0.62f))
        .pointerInput(Unit) { awaitEachGesture { do { val e = awaitPointerEvent(); e.changes.forEach { it.consume() } } while (e.changes.any { it.pressed }) } }

/** A round close-up of one model, in the same pixel look as the jar. */
@Composable
internal fun RevealViewer(engine: Engine, modelLoader: ModelLoader, background: Color, content: @Composable SceneScope.() -> Unit) {
    SceneView(
        modifier = Modifier.fillMaxSize().clip(CircleShape).background(background).pixelated(),
        engine = engine,
        modelLoader = modelLoader,
        surfaceType = SurfaceType.TextureSurface,
        isOpaque = false,
        autoCenterContent = false,
        cameraManipulator = rememberCameraManipulator(
            orbitHomePosition = Position(x = 0f, y = 0.32f, z = 0.62f),
            targetPosition = Position(x = 0f, y = 0.08f, z = 0f),
        ),
        content = content,
    )
}

/** The moss button that ends a reveal. Its space is held while hidden, so nothing jumps when it shows. */
@Composable
internal fun RevealButton(visible: Boolean, text: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(64.dp)) {
        AnimatedVisibility(visible, enter = fadeIn(tween(400)) + scaleIn(initialScale = 0.85f)) {
            Box(
                Modifier.padding(horizontal = 40.dp).fillMaxWidth().height(64.dp).clip(RoundedCornerShape(32.dp)).background(Glass.Moss)
                    .clickable(role = Role.Button, onClick = onClick),
                contentAlignment = Alignment.Center,
            ) { Text(text, style = MaterialTheme.typography.labelLarge, color = Glass.OnMoss) }
        }
    }
}
