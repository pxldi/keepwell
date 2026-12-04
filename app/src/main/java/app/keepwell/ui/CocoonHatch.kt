package app.keepwell.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.keepwell.core.Critter
import app.keepwell.core.Rules
import com.google.android.filament.Engine
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.rememberModelInstance
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Finger travel, in widths of the cocoon's circle, that warms it from cold to splitting. */
private const val RUBS_TO_SPLIT = 4f

private val Cold = Color(0xFF12382D)
private val Warm = Color(0xFF5A3420)

/** How big each species is drawn in the close-up, and how high: the swarm floats. */
private fun closeUp(species: String) = when (species) {
    "isopod" -> 1.4f to 0.02f
    "snail" -> 1.3f to 0.0f
    "newt" -> 1.1f to 0.02f
    else -> 1.2f to 0.06f
}

private data class Fleck(val angle: Float, val speed: Float, val r: Float, val color: Color)

/**
 * A cocoon from seven active days. Holding it makes it shake, and rubbing warms it until it
 * splits and shows [inside]. [onSplit] runs at the split, so the companion is kept even if the
 * app dies before the owner taps "Let it in". Closing before the split keeps the cocoon for later.
 */
@Composable
fun CocoonHatch(
    inside: Critter,
    firstOfKind: Boolean,
    engine: Engine,
    modelLoader: ModelLoader,
    onSplit: () -> Unit,
    onLetIn: () -> Unit,
    onLater: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var warmth by remember { mutableFloatStateOf(0f) }
    var held by remember { mutableStateOf(false) }
    var split by remember { mutableStateOf(false) }
    var lastTick by remember { mutableFloatStateOf(0f) }
    var shakeTime by remember { mutableFloatStateOf(0f) }
    var burstAt by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(0L) }
    val glow by animateFloatAsState(if (split) 0f else warmth, tween(if (split) 900 else 250), label = "glow")
    val open = remember { Animatable(0f) }
    val gone = remember { Animatable(0f) }
    val grow = remember { Animatable(0f) }
    val spin = remember { Animatable(0f) }
    val flecks = remember {
        val rnd = Random(inside.hashCode())
        List(22) { Fleck(rnd.nextFloat() * 2f * PI.toFloat(), 260f + rnd.nextFloat() * 420f, 2f + rnd.nextFloat() * 3.5f, if (rnd.nextBoolean()) Color(0xFFFFF6E2) else Color(0xFFE6DCC3)) }
    }

    fun warm(by: Float) {
        if (split) return
        warmth = (warmth + by).coerceAtMost(1f)
        // A tick for every 5% of warmth, so the rub has grain.
        if (warmth - lastTick > 0.05f) {
            lastTick = warmth
            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
        if (warmth >= 1f) {
            split = true
            onSplit()
        }
    }

    BackHandler { if (split) onLetIn() else onLater() }

    // The shake runs only while a finger is on it, and grows with the warmth.
    LaunchedEffect(held, split) {
        var lastBeat = 0L
        while (held && !split) {
            withFrameNanos { t ->
                shakeTime = t / 1e9f
                if (t - lastBeat > 260_000_000L) {
                    lastBeat = t
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                }
            }
        }
    }
    LaunchedEffect(split) {
        if (!split) return@LaunchedEffect
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        burstAt = System.nanoTime()
        coroutineScope {
            launch { open.animateTo(1f, tween(650)); gone.animateTo(1f, tween(450)) }
            launch { grow.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow)) }
            launch { spin.animateTo(400f, tween(1800)) }
            launch {
                while (System.nanoTime() - burstAt < 1_100_000_000L) withFrameNanos { now = it }
            }
        }
    }

    Box(Modifier.modalFrost(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(if (split) Rules.describe(inside) else "A cocoon", style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
            Text(
                when {
                    split && firstOfKind -> "Your first ${Rules.species(inside.species)?.name ?: "of its kind"}. It moves into the jar."
                    split -> "A new colour. It moves into the jar."
                    warmth > 0f -> "It's warming up. Keep rubbing."
                    else -> "Hold it, then rub to warm it."
                },
                style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
            )
            Spacer(Modifier.height(20.dp))
            Box(
                Modifier.size(300.dp)
                    // The warmth glows past the circle's edge, the way a lamp lights the glass around it.
                    .drawBehind {
                        if (glow > 0f) {
                            val r = size.width * 0.78f
                            drawCircle(Brush.radialGradient(listOf(Glass.Cap.copy(alpha = 0.5f * glow), Color.Transparent), center, r), r, center)
                        }
                    }
            ) {
                RevealViewer(engine, modelLoader, lerp(Cold, Warm, glow * 0.8f)) {
                    val shake = if (held && !split) sin(shakeTime * 2f * PI.toFloat() * 6f) * (3f + 9f * warmth) else 0f
                    listOf("models/cocoon_a.glb" to -1f, "models/cocoon_b.glb" to 1f).forEach { (file, side) ->
                        key(file) {
                            rememberModelInstance(modelLoader, file)?.let {
                                val o = open.value
                                ModelNode(
                                    modelInstance = it,
                                    autoAnimate = false,
                                    position = Position(x = side * 0.09f * o, y = 0.03f * o, z = 0f),
                                    rotation = Rotation(z = shake - side * 35f * o),
                                    scale = Scale(1.3f * (1f - gone.value)),
                                )
                            }
                        }
                    }
                    if (split) {
                        val (s, lift) = closeUp(inside.species)
                        rememberModelInstance(modelLoader, critterModel(inside))?.let {
                            ModelNode(
                                modelInstance = it,
                                autoAnimate = false,
                                position = Position(y = lift),
                                rotation = Rotation(y = spin.value),
                                scale = Scale(s * grow.value),
                            )
                        }
                    }
                }
                // On top of the viewer, which would otherwise take the finger to turn its camera.
                Box(
                    Modifier.fillMaxSize()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown().consume()
                                held = true
                                do {
                                    val e = awaitPointerEvent()
                                    e.changes.forEach { c ->
                                        warm((c.position - c.previousPosition).getDistance() / (size.width * RUBS_TO_SPLIT))
                                        c.consume()
                                    }
                                } while (e.changes.any { it.pressed })
                                held = false
                            }
                        }
                        // Rubbing cannot be done with a screen reader; a double tap warms it a third of the way.
                        .semantics {
                            role = Role.Button
                            contentDescription = if (split) Rules.describe(inside) else "Cocoon"
                            onClick("Warm the cocoon") { warm(0.34f); true }
                        },
                )
                // Silk flecks thrown out when it splits.
                Canvas(Modifier.fillMaxSize()) {
                    if (burstAt == 0L) return@Canvas
                    val t = (now - burstAt) / 1e9f
                    if (t < 0f || t > 1.1f) return@Canvas
                    flecks.forEach { f ->
                        val x = center.x + cos(f.angle) * f.speed * t
                        val y = center.y + sin(f.angle) * f.speed * t + 700f * t * t
                        drawCircle(f.color.copy(alpha = (1f - t / 1.1f).coerceIn(0f, 1f)), f.r, Offset(x, y))
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            Box(contentAlignment = Alignment.Center) {
                RevealButton(split, "Let it in", onLetIn)
                if (!split) {
                    Text(
                        "Later",
                        style = MaterialTheme.typography.titleMedium, color = Glass.Muted,
                        modifier = Modifier.clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClickLabel = "Keep the cocoon for later", onClick = onLater)
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                    )
                }
            }
        }
    }
}
