package app.keepwell.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.keepwell.core.Critter
import app.keepwell.core.Growth
import app.keepwell.core.Mood
import app.keepwell.core.Placed
import app.keepwell.core.Rules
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
    critters: List<Critter> = emptyList(),
    cocoon: Boolean = false,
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
        // The jar has room for eight; the latest ones show.
        critters.takeLast(8).forEachIndexed { i, c ->
            key(i, c) { CritterNode(modelLoader, c, i, world, mood, cocoon) }
        }
        if (cocoon) CocoonNode(modelLoader)
    }
}

/** The model file for a companion; variant 0 is the plain name, so the first isopod kept its file. */
fun critterModel(c: Critter): String {
    val colours = Rules.species(c.species)?.colours?.size ?: 1
    val v = c.variant % colours
    return if (v == 0) "models/${c.species}.glb" else "models/${c.species}_$v.glb"
}

/** How a species moves: rest between walks, walk time, stride, and the size it is drawn at. */
private class Gait(val rest: LongRange, val walkMs: Int, val stride: Float, val scale: Float, val hover: Float = 0f)

private val Gaits = mapOf(
    "isopod" to Gait(3500L..7000L, 2600, 0.33f, 1.15f),
    "snail" to Gait(7000L..13000L, 9000, 0.14f, 1.0f),
    "newt" to Gait(4000L..9000L, 1400, 0.3f, 1.0f),
    // The swarm drifts above the moss and hardly rests.
    "firefly" to Gait(400L..1500L, 4200, 0.3f, 1.3f, hover = 0.3f),
)

/** Where the cocoon rests: the top of the mound, which no slot uses. */
private const val COCOON_X = 0f
private const val COCOON_Z = 0f

/**
 * One companion. It wanders between gaps in the moss, then rests. When the owner left focus early
 * it curls up and stays put: the isopod rolls into a ball, the snail pulls into its shell, the
 * newt flattens and the swarm settles low.
 */
@Composable
private fun io.github.sceneview.SceneScope.CritterNode(
    modelLoader: ModelLoader,
    critter: Critter,
    index: Int,
    world: List<Placed>,
    mood: Mood,
    cocoon: Boolean,
) {
    val gait = Gaits[critter.species] ?: return
    // Companions start spread round the mound, so a new one does not land inside another.
    val start = index * 2.4f
    val x = remember { Animatable(0.14f * kotlin.math.cos(start)) }
    val z = remember { Animatable(0.14f * kotlin.math.sin(start)) }
    val heading = remember { Animatable(Math.toDegrees(start.toDouble()).toFloat()) }
    val curl = remember { Animatable(if (mood == Mood.Curled) 1f else 0f) }
    LaunchedEffect(mood, cocoon) {
        curl.animateTo(if (mood == Mood.Curled) 1f else 0f, tween(700))
        if (mood == Mood.Curled) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(gait.rest.first, gait.rest.last))
            val a = Random.nextFloat() * 6.283f
            // A short stride is a step from where it stands; a long one is anywhere on the mound.
            val near = gait.stride < 0.2f
            val r = if (near) Random.nextFloat() * gait.stride else 0.08f + Random.nextFloat() * (gait.stride - 0.08f)
            val tx = (if (near) x.value else 0f) + r * kotlin.math.cos(a)
            val tz = (if (near) z.value else 0f) + r * kotlin.math.sin(a)
            if (hypot(tx, tz) > 0.38f) continue
            if (gait.hover == 0f && world.any { hypot(it.x - tx, it.y - tz) < 0.12f }) continue
            if (gait.hover == 0f && cocoon && hypot(tx - COCOON_X, tz - COCOON_Z) < 0.1f) continue
            val target = Math.toDegrees(atan2(-(tz - z.value), tx - x.value).toDouble()).toFloat()
            heading.animateTo(target, tween(500))
            kotlinx.coroutines.coroutineScope {
                launch { x.animateTo(tx, tween(gait.walkMs)) }
                launch { z.animateTo(tz, tween(gait.walkMs)) }
            }
        }
    }
    rememberModelInstance(modelLoader, critterModel(critter))?.let {
        val c = curl.value
        val ground = mossHeight(hypot(x.value, z.value)) - 0.004f
        val s = gait.scale
        val scale = when (critter.species) {
            "isopod" -> Scale(x = s - c * 0.45f, y = s + c * 0.35f, z = s - c * 0.25f)
            "snail" -> Scale(x = s - c * 0.3f, y = s - c * 0.1f, z = s)
            "newt" -> Scale(x = s, y = s - c * 0.3f, z = s + c * 0.1f)
            else -> Scale(s)
        }
        ModelNode(
            modelInstance = it,
            autoAnimate = false,
            position = Position(x = x.value, y = ground + gait.hover * (1f - c * 0.7f), z = z.value),
            rotation = Rotation(y = heading.value, z = if (critter.species == "isopod") c * 25f else 0f),
            scale = scale,
        )
    }
}

/** A waiting cocoon on the top of the mound. Now and then it twitches, the only motion it makes. */
@Composable
private fun io.github.sceneview.SceneScope.CocoonNode(modelLoader: ModelLoader) {
    val twitch = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(5000, 11000))
            repeat(3) {
                twitch.animateTo(1f, tween(70))
                twitch.animateTo(-1f, tween(140))
            }
            twitch.animateTo(0f, tween(70))
        }
    }
    val y = mossHeight(0f) - 0.01f
    listOf("models/cocoon_a.glb", "models/cocoon_b.glb").forEach { file ->
        key(file) {
            rememberModelInstance(modelLoader, file)?.let {
                ModelNode(
                    modelInstance = it,
                    autoAnimate = false,
                    position = Position(x = COCOON_X, y = y, z = COCOON_Z),
                    rotation = Rotation(z = twitch.value * 6f),
                    scale = Scale(1.1f),
                )
            }
        }
    }
}
