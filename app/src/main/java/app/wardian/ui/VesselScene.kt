package app.wardian.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.wardian.core.Growth
import app.wardian.core.Mood
import app.wardian.core.Placed
import com.google.android.filament.Engine
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberModelInstance
import kotlin.math.atan2
import kotlin.math.hypot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Top of the soil strata; the moss mound rises above it towards the centre. */
private const val SOIL_TOP = 0.31f

/** Height of the moss surface at distance [d] from the jar's axis, matching make_models.py. */
fun mossHeight(d: Float): Float = SOIL_TOP + 0.09f * (1f - (d / 0.47f).coerceIn(0f, 1f)) + 0.005f

// Long items rest on the mound at their centre height; the mound rises toward the middle, so
// without a lift the inner end of a log disappears into the moss.
private val Lift = mapOf("log" to 0.035f)

private fun growthScale(g: Growth) = when (g) {
    Growth.Seed -> 0.55f
    Growth.Sprout -> 0.7f
    Growth.Grown -> 1f
    Growth.Flowering -> 1.15f
}

/**
 * One jar in 3D. The camera orbits with a finger; rendering is on demand, so a still jar costs
 * no frames.
 */
@Composable
fun VesselScene(
    engine: Engine,
    modelLoader: ModelLoader,
    world: List<Placed>,
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    SceneView(
        modifier = modifier,
        engine = engine,
        modelLoader = modelLoader,
        // Inline texture so the bottle-green Compose background shows through the glass.
        surfaceType = SurfaceType.TextureSurface,
        isOpaque = false,
        autoCenterContent = false,
        // Always set: without a manipulator the camera falls back to looking at the origin. While
        // the glass is fogged the Fog overlay takes the drags, so the jar cannot turn.
        cameraManipulator = rememberCameraManipulator(
            orbitHomePosition = Position(x = 0f, y = 1.05f, z = 2.35f),
            targetPosition = Position(x = 0f, y = 0.62f, z = 0f),
        ),
    ) {
        rememberModelInstance(modelLoader, "models/jar.glb")?.let {
            ModelNode(modelInstance = it, autoAnimate = false)
        }
        world.forEachIndexed { index, placed ->
            key(index, placed.itemId) {
                val drop = remember { Animatable(0f) }
                val target = growthScale(placed.growth)
                LaunchedEffect(target) {
                    drop.animateTo(target, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
                }
                val d = hypot(placed.x, placed.y)
                rememberModelInstance(modelLoader, "models/${placed.itemId}.glb")?.let {
                    ModelNode(
                        modelInstance = it,
                        autoAnimate = false,
                        position = Position(x = placed.x, y = mossHeight(d) + (Lift[placed.itemId] ?: 0f), z = placed.y),
                        rotation = Rotation(y = (index * 67 % 360).toFloat()),
                        scale = Scale(drop.value),
                    )
                }
            }
        }
        Isopod(modelLoader, world, mood)
    }
}

/** The companion wanders between gaps in the moss, then rests; a curled isopod stays put. */
@Composable
private fun io.github.sceneview.SceneScope.Isopod(modelLoader: ModelLoader, world: List<Placed>, mood: Mood) {
    val x = remember { Animatable(0.02f) }
    val z = remember { Animatable(0.02f) }
    val heading = remember { Animatable(0f) }
    val curl = remember { Animatable(if (mood == Mood.Curled) 1f else 0f) }
    LaunchedEffect(mood) {
        curl.animateTo(if (mood == Mood.Curled) 1f else 0f, tween(700))
        if (mood == Mood.Curled) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(3500, 7000))
            val a = Random.nextFloat() * 6.283f
            val r = 0.08f + Random.nextFloat() * 0.25f
            val tx = r * kotlin.math.cos(a)
            val tz = r * kotlin.math.sin(a)
            if (world.any { hypot(it.x - tx, it.y - tz) < 0.12f }) continue
            val target = Math.toDegrees(atan2(-(tz - z.value), tx - x.value).toDouble()).toFloat()
            heading.animateTo(target, tween(500))
            kotlinx.coroutines.coroutineScope {
                launch { x.animateTo(tx, tween(2600)) }
                launch { z.animateTo(tz, tween(2600)) }
            }
        }
    }
    rememberModelInstance(modelLoader, "models/isopod.glb")?.let {
        val c = curl.value
        ModelNode(
            modelInstance = it,
            autoAnimate = false,
            position = Position(x = x.value, y = mossHeight(hypot(x.value, z.value)) - 0.004f, z = z.value),
            rotation = Rotation(y = heading.value, z = c * 25f),
            scale = Scale(x = 1.15f - c * 0.45f, y = 1.15f + c * 0.35f, z = 1.15f - c * 0.25f),
        )
    }
}
