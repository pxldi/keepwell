package app.keepwell.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import app.keepwell.core.Building
import app.keepwell.core.GameState
import app.keepwell.core.Ground
import app.keepwell.core.Models
import app.keepwell.core.Troop
import app.keepwell.core.Village
import com.google.android.filament.Engine
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.SceneScope
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.node.ModelNode
import io.github.sceneview.rememberModelInstance
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * The village in 3D. Ready troops stroll around the hall; [placing] shows a ghost and its
 * footprint, green where it fits and red where it does not. [selected] gets a footprint frame.
 */
@Composable
fun VillageScene(
    engine: Engine,
    modelLoader: ModelLoader,
    s: GameState,
    modifier: Modifier = Modifier,
    cam: IsoCam = rememberIsoCam(),
    placing: Placement? = null,
    placeFits: Boolean = true,
    selected: Int? = null,
    onTap: ((Int, Int, Ground) -> Unit)? = null,
    overlay: @Composable BoxScope.(IntSize) -> Unit = {},
) {
    val walkers = remember { arrayOfNulls<ModelNode>(MAX_WALKERS) }
    val hall = s.buildings.firstOrNull { it.kind == app.keepwell.core.Kind.Hall }
    val hx = hall?.cx ?: 8f
    val hz = hall?.cz ?: 8f
    val troops = Troop.entries.flatMap { t -> List(Village.ready(s, t)) { t } }.take(MAX_WALKERS)
    IsoStage(
        engine, modelLoader, cam, modifier,
        continuous = true,
        onFrame = { nanos ->
            val t = nanos / 1e9f
            walkers.forEachIndexed { i, n -> n?.let { stroll(it, i, t, hx, hz) } }
        },
        onTap = onTap,
        overlay = overlay,
    ) {
        Model(modelLoader, "ground", Float3(0f))
        for (b in s.buildings) {
            if (placing?.moving == b.id) continue
            key(b.id) { BuildingNode(modelLoader, b) }
        }
        placing?.let { p ->
            val ghost = Building(-1, p.kind, 1, p.x, p.z)
            Model(modelLoader, Models.building(ghost), Float3(ghost.cx, 0.02f, ghost.cz))
            Footprint(p.x, p.z, p.kind.size, if (placeFits) GhostOk else GhostBad)
        }
        selected?.let { id -> s.buildings.firstOrNull { it.id == id }?.let { Footprint(it.x, it.z, it.kind.size, SelectFrame) } }
        troops.forEachIndexed { i, t ->
            key(i, t) {
                rememberModelInstance(modelLoader, "models/${Models.unit(t.unit)}.glb")?.let {
                    ModelNode(modelInstance = it, autoAnimate = false, position = Float3(hx, 0f, hz + 3f), apply = { walkers[i] = this })
                }
            }
        }
    }
}

private const val MAX_WALKERS = 14

private val GhostOk = 0xFFB8D534.toInt()
private val GhostBad = 0xFFFF7A59.toInt()
private val SelectFrame = 0xFFE8D9B0.toInt()

/** A building drops in with a bounce when it first appears or changes level. */
@Composable
private fun SceneScope.BuildingNode(modelLoader: ModelLoader, b: Building) {
    val drop = remember(b.level) { Animatable(0.6f) }
    LaunchedEffect(b.level) { drop.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow)) }
    rememberModelInstance(modelLoader, "models/${Models.building(b)}.glb")?.let {
        ModelNode(modelInstance = it, autoAnimate = false, position = Float3(b.cx, 0f, b.cz), scale = Float3(1f, drop.value, 1f))
    }
}

@Composable
fun SceneScope.Model(modelLoader: ModelLoader, name: String, at: Float3, rotY: Float = 0f, scale: Float = 1f, rotX: Float = 0f) {
    rememberModelInstance(modelLoader, "models/$name.glb")?.let {
        ModelNode(modelInstance = it, autoAnimate = false, position = at, rotation = Float3(rotX, rotY, 0f), scale = Float3(scale))
    }
}

/** A flat frame of four thin bars around a footprint. */
@Composable
private fun SceneScope.Footprint(x: Int, z: Int, size: Int, colour: Int) {
    val material = remember(colour) { materialLoader.createUnlitColorInstance(colour) }
    val w = 0.12f
    val y = 0.03f
    val s = size.toFloat()
    CubeNode(size = Float3(s, 0.04f, w), materialInstance = material, position = Float3(x + s / 2, y, z + w / 2))
    CubeNode(size = Float3(s, 0.04f, w), materialInstance = material, position = Float3(x + s / 2, y, z + s - w / 2))
    CubeNode(size = Float3(w, 0.04f, s), materialInstance = material, position = Float3(x + w / 2, y, z + s / 2))
    CubeNode(size = Float3(w, 0.04f, s), materialInstance = material, position = Float3(x + s - w / 2, y, z + s / 2))
}

/**
 * Walks troop [i] along a slow loop around the hall, with rests. Each troop has its own loop, so
 * the yard looks busy without any two walking in step. Buildings are not avoided: the loops are
 * wide enough to pass between them most of the time.
 */
private fun stroll(n: ModelNode, i: Int, t: Float, hx: Float, hz: Float) {
    val r = 2.6f + (i % 4) * 0.9f
    val speed = 0.08f + (i % 3) * 0.025f
    val phase = i * 1.7f
    // Walk for 6 seconds, stand for 3.
    val cycle = 9f
    val c = (t + i * 2.3f) % cycle
    val walked = ((t + i * 2.3f) / cycle).toInt() * 6f + minOf(c, 6f)
    val a = phase + walked * speed * (if (i % 2 == 0) 1 else -1)
    val x = hx + cos(a) * r
    val z = hz + sin(a) * r * 0.8f
    val nx = hx + cos(a + 0.01f * (if (i % 2 == 0) 1 else -1)) * r
    val nz = hz + sin(a + 0.01f * (if (i % 2 == 0) 1 else -1)) * r * 0.8f
    val moving = c < 6f
    val bob = if (moving) kotlin.math.abs(sin(t * 9f + i)) * 0.05f else 0f
    n.position = Float3(x.coerceIn(0.3f, Village.SIZE - 0.3f), bob, z.coerceIn(0.3f, Village.SIZE - 0.3f))
    n.rotation = Float3(0f, Math.toDegrees(atan2((nx - x).toDouble(), (nz - z).toDouble())).toFloat(), 0f)
}
