package app.keepwell.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.keepwell.core.Campaign
import app.keepwell.core.Incursions
import app.keepwell.core.GameState
import app.keepwell.core.Kind
import app.keepwell.core.Models
import app.keepwell.core.Village
import app.keepwell.stage.Feed
import app.keepwell.stage.Item
import app.keepwell.stage.Scene
import app.keepwell.ui.kit.KwMotion
import app.keepwell.ui.kit.kwReducedMotion
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.tan

/**
 * A campaign map as Godot draws it (godot/main.gd): the land, a landmark on every open place and
 * cloud over the rest. Only open places are sent, so nothing of a locked one shows. One finger
 * drags the map up and down; a tap picks the open place nearest to it, worked out from the same
 * camera Godot is given. [overlay] draws over the map and is told where each place shows.
 */
@Composable
fun CampaignScene(
    s: GameState, map: Int, picked: String, onPick: (String) -> Unit,
    /** The day, for this week's blight camps ([app.keepwell.core.Incursions]). */
    day: java.time.LocalDate = java.time.LocalDate.now(),
    overlay: @Composable (place: (String) -> Offset) -> Unit = {},
) {
    val owner = remember { Any() }
    DisposableEffect(owner) {
        Feed.open(owner)
        onDispose { Feed.close(owner) }
    }
    val scene = remember(s, map, picked, day) { campaignScene(s, map, picked, day) }
    val json = remember(scene) { scene.json() }
    SideEffect { Feed.scene(owner, json) }

    val board = CampaignMap.board(map)
    // The map opens close over the home end and pulls back while it glides to the picked place,
    // as if the camera rose out of the village.
    val reduced = kwReducedMotion()
    val focus = remember(map) { Animatable(if (reduced) board.focus(picked) else board.near) }
    val pull = remember(map) { Animatable(if (reduced) 1f else 0f) }
    val scope = rememberCoroutineScope()
    // The pull starts once Godot shows the map, so it is not spent under the veil while the map loads.
    LaunchedEffect(map) { Feed.awaitShown(owner); pull.animateTo(1f, tween(KwMotion.Travel, easing = KwMotion.Move)) }
    // A newly picked place slides into view; a drag stops the slide.
    LaunchedEffect(map, picked) {
        if (pull.value < 1f) Feed.awaitShown(owner)
        focus.animateTo(board.focus(picked), tween(if (pull.value < 1f) KwMotion.Travel else 600, easing = KwMotion.Move))
    }
    val distance = { CampaignMap.distance(pull.value) }
    LaunchedEffect(owner) {
        snapshotFlow { focus.value to distance() }.collect { (z, d) -> Feed.camera(owner, CampaignMap.camera(z, d)) }
    }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val pick by rememberUpdatedState(onPick)
    Box(
        Modifier.fillMaxSize()
            .onSizeChanged { size = it }
            .pointerInput(map) {
                detectVerticalDragGestures { _, dy ->
                    val z = focus.value - dy * CampaignMap.worldPerPixel(size.height)
                    scope.launch { focus.snapTo(z.coerceIn(board.far, board.near)) }
                }
            }
            .pointerInput(map, s, day) {
                detectTapGestures { p ->
                    val reach = 56.dp.toPx()
                    Campaign.places(s, day, map).filter { Campaign.open(s, it) }
                        .map { it.id to CampaignMap.screen(board.spot(it.id), focus.value, size, distance()) }
                        .minByOrNull { (_, at) -> hypot(at.x - p.x, at.y - p.y) }
                        ?.takeIf { (_, at) -> hypot(at.x - p.x, at.y - p.y) < reach }
                        ?.let { pick(it.first) }
                }
            },
    ) {
        // Where each landmark's top shows now, for plaques that follow the map as it moves. They
        // come in over the second half of the pull, once the places have settled near their spots.
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = (pull.value * 2f - 1f).coerceIn(0f, 1f) }) {
            overlay { id -> CampaignMap.screen(board.spot(id), focus.value, size, distance()) }
        }
    }
}

/** What Godot draws for campaign [map]: the board, the home village and every open place. */
fun campaignScene(s: GameState, map: Int, picked: String, day: java.time.LocalDate = java.time.LocalDate.now()): Scene {
    val board = CampaignMap.board(map)
    val items = ArrayList<Item>()
    items += Item("board", listOf(0f, 0f, 0f), m = "${board.name}_ground")
    items += Item("trees", listOf(0f, 0f, 0f), m = "${board.name}_trees")
    items += Item("clouds", listOf(0f, 0f, 0f), m = "${board.name}_clouds")
    if (map == 1) {
        // Home: the Hearth at its own level among a few houses, as the village stands in the Vale.
        val (hx, hy, hz) = board.home
        val hearth = Models.model(Kind.Hall, Village.hearth(s))
        items += Item("home.hearth", listOf(hx, hy, hz), m = hearth, s = listOf(1.4f, 1.4f, 1.4f), f = Models.fire(hearth))
        for ((i, h) in HOME.withIndex()) {
            items += Item("home.$i", listOf(hx + h.dx * 1.15f, hy, hz + h.dz * 1.15f), m = h.model, s = listOf(1.15f, 1.15f, 1.15f))
        }
    }
    val open = Campaign.places(s, day, map).filter { Campaign.open(s, it) }
    for (t in open) {
        val at = board.spot(t.id)
        if (Incursions.isOne(t.id)) {
            // A blight camp borrows the raid camp's landmark of its map, a little smaller than a place.
            items += Item("lm.${t.id}", listOf(at.x, at.y, at.z), m = if (map == 2) "lm_bogcamp" else "lm_camp", r = at.yaw, s = listOf(at.scale, at.scale, at.scale))
            continue
        }
        val taken = Campaign.taken(s, t) || (t.repeatable && (s.stars[t.id] ?: 0) > 0)
        items += Item("lm.${t.id}", listOf(at.x, at.y, at.z), m = "lm_${t.id}", r = at.yaw, s = listOf(at.scale, at.scale, at.scale))
        CampaignMap.FLAGS[t.id]?.takeIf { taken }?.let { f ->
            // The flag's spot on the landmark, turned and scaled with it as Godot turns the item.
            val a = Math.toRadians(at.yaw.toDouble())
            val x = (f[0] * cos(a) + f[2] * sin(a)).toFloat() * at.scale
            val z = (-f[0] * sin(a) + f[2] * cos(a)).toFloat() * at.scale
            val k = at.scale * f[3]
            items += Item("lm.${t.id}.flag", listOf(at.x + x, at.y + f[1] * at.scale, at.z + z), m = "lm_flag", r = at.yaw, s = listOf(k, k, k))
        }
    }
    board.spots[picked]?.takeIf { open.any { it.id == picked } }?.let { at ->
        items += Item("ring", listOf(at.x, at.y + 0.02f, at.z), m = "lm_ring")
    }
    return Scene(items, clear = open.filterNot { Incursions.isOne(it.id) }.map { it.id }, bg = board.sky)
}

private data class HomePiece(val model: String, val dx: Float, val dz: Float)

// The houses round the Hearth on the Vale map, as in the approved mockup.
private val HOME = listOf(
    HomePiece("house_2", -3.2f, -1.2f), HomePiece("house_3", 3.2f, -1.0f), HomePiece("house_1_b", -3.0f, 2.6f),
    HomePiece("house_2_b", 3.4f, 2.4f), HomePiece("library_1", -5.6f, 0.8f), HomePiece("tower_1", 5.6f, -2.8f),
    HomePiece("lumber_2", 6.0f, 1.6f), HomePiece("farm_2", -1.8f, 5.2f), HomePiece("farm_1_b", 2.6f, 5.4f),
)

/**
 * Where everything stands on the campaign maps, and the camera that looks at them. The place
 * positions and heights come from tools/art/campaign.py, which prints them when it builds the
 * ground; CampaignMapTest checks that every campaign place has one.
 */
object CampaignMap {
    data class Spot(val x: Float, val y: Float, val z: Float, val scale: Float = 1.9f, val yaw: Float = 0f, val top: Float = 2.5f)

    class Board(
        val name: String,
        val home: Triple<Float, Float, Float>,
        val spots: Map<String, Spot>,
        /** The fog-edge spots of the blight camps, in the order of [Incursions.EDGES]. */
        val edges: List<Spot>,
        /** How far the camera's target may move towards the viewer and away, in z. */
        val near: Float,
        val far: Float,
        val sky: List<String>,
    ) {
        fun spot(id: String) = find(id) ?: error("no spot for $id")

        private fun find(id: String) = spots[id] ?: Incursions.spot(id)?.let { edges.getOrNull(it.second) }

        /** The camera target that shows [id] in the open band between the header and the card; the home end for none. */
        fun focus(id: String) = ((find(id)?.z ?: home.third) + 7f).coerceIn(far, near)
    }

    private val SKY = listOf("#c6d6e6", "#b9c9dc", "#a9bcd2", "1500")

    val VALE = Board(
        "vale", Triple(0f, 0.37f, 25f),
        mapOf(
            "den" to Spot(-6.5f, 0.54f, 16f, yaw = 10f, top = 2.6f),
            "mill" to Spot(6f, 0.72f, 9.5f, yaw = -15f, top = 3.6f),
            "camp" to Spot(8.5f, 0.13f, 19f, yaw = 15f, top = 3.2f),
            "ford" to Spot(-3f, 0.44f, -6f, top = 4.6f),
            "hill" to Spot(-6f, 5.32f, -13f, scale = 1.8f, top = 4.4f),
            "abbey" to Spot(5.5f, 0.06f, -20.5f, scale = 1.8f, yaw = 10f, top = 4.2f),
            "varn" to Spot(-0.5f, 0.66f, -30f, scale = 2f, top = 6.2f),
        ),
        // Heights from tools/art/campaign.py's height() at each spot.
        edges = listOf(
            Spot(-10f, 0.87f, 9f, 1.4f, 20f), Spot(10f, 0.06f, 3f, 1.4f, -20f), Spot(-10f, 1.53f, -8f, 1.4f, 15f),
            Spot(10f, 0.64f, -12f, 1.4f, -15f), Spot(-10f, 1.32f, -22f, 1.4f, 10f), Spot(9f, 1.29f, -27f, 1.4f, -10f),
            Spot(-10f, 0.27f, 24f, 1.4f, 20f), Spot(11f, 0.5f, 24f, 1.4f, -20f), Spot(-9f, 0.2f, 0f, 1.4f, 15f),
            Spot(10f, 0.62f, 13f, 1.4f, -15f),
        ),
        near = 20f, far = -22f, sky = SKY,
    )

    val MARSH = Board(
        "marsh", Triple(0f, -0.02f, 29f),
        mapOf(
            "reeds" to Spot(-5f, -0.07f, 17f, top = 3.2f),
            "bogcamp" to Spot(7.5f, 0.15f, 20f, yaw = -10f, top = 3.2f),
            "farmstead" to Spot(6f, 0.01f, 8f, yaw = -10f, top = 3.2f),
            "causeway" to Spot(-1f, -0.2f, -3f, top = 3.6f),
            "chapel" to Spot(-7.5f, 0.27f, -13f, yaw = 10f, top = 4f),
            "stilts" to Spot(5f, 0.03f, -21f, yaw = -10f, top = 4f),
            "nest" to Spot(-0.5f, -0.12f, -31f, scale = 2f, top = 3.6f),
        ),
        edges = listOf(
            Spot(-10f, 0.22f, 10f, 1.4f, 20f), Spot(11f, 0.13f, 12f, 1.4f, -20f), Spot(-10f, 0.26f, -10f, 1.4f, 15f),
            Spot(10f, -0.15f, -12f, 1.4f, -15f), Spot(-10f, 0.06f, -24f, 1.4f, 10f), Spot(10f, 0.02f, -28f, 1.4f, -10f),
            Spot(-10f, -0.13f, 25f, 1.4f, 20f), Spot(11f, -0.06f, 27f, 1.4f, -20f), Spot(-9f, 0.24f, 3f, 1.4f, 15f),
        ),
        near = 22f, far = -23f, sky = SKY,
    )

    fun board(map: Int) = if (map == 2) MARSH else VALE

    /**
     * Where a taken place's banner (lm_flag) stands on its landmark: x, y, z in the landmark's own
     * units and the banner's height, as each builder in tools/art/landmarks.py plants it.
     */
    val FLAGS: Map<String, FloatArray> = mapOf(
        "den" to floatArrayOf(0.15f, 1.15f, -0.4f, 1f), "mill" to floatArrayOf(-0.85f, 1.55f, 0f, 1f),
        "camp" to floatArrayOf(0.5f, 1.4f, -0.2f, 1f), "ford" to floatArrayOf(0.42f, 2.12f, 0.42f, 1f),
        "hill" to floatArrayOf(0f, 2.7f, -0.1f, 0.8f), "abbey" to floatArrayOf(0.52f, 2.1f, -0.8f, 0.8f),
        "varn" to floatArrayOf(-1f, 2f, 1f, 0.8f), "reeds" to floatArrayOf(-0.35f, 0.9f, -0.45f, 1f),
        "bogcamp" to floatArrayOf(-0.45f, 1.05f, -0.3f, 1f), "farmstead" to floatArrayOf(0.4f, 1.32f, 0f, 1f),
        "causeway" to floatArrayOf(0.55f, 1.6f, -0.25f, 0.9f), "chapel" to floatArrayOf(0.3f, 1.15f, -0.3f, 0.9f),
        "stilts" to floatArrayOf(-0.55f, 1.6f, -0.2f, 1f), "nest" to floatArrayOf(0.2f, 1.35f, -0.5f, 1f),
    )

    // A perspective camera from the south, as in the mockup: 41.5 degrees down from 69 units away
    // with a vertical field of view of 46.4 degrees (a 28 mm lens on a 24 mm sensor).
    private const val PITCH = 41.5f
    private const val DISTANCE = 69.4f
    private const val FOV = 46.4f
    /** How close the camera starts when the map opens, near enough to see the village's houses. */
    private const val CLOSE = 28f

    /** The camera's distance at [pull], from 0 when the map opens to 1 once it has pulled back. */
    fun distance(pull: Float) = CLOSE + (DISTANCE - CLOSE) * pull.coerceIn(0f, 1f)

    /** The floats Godot's camera takes (godot/main.gd apply_camera), looking at (0, 0, [z]) from [distance]. */
    fun camera(z: Float, distance: Float = DISTANCE) = floatArrayOf(0f, z, 0f, PITCH, 0f, distance, 0f, 0f, 1f, 1f, FOV)

    /** How far a one-pixel drag moves the ground under the finger, near the middle of the view. */
    fun worldPerPixel(height: Int): Float {
        if (height == 0) return 0f
        val t = tan(Math.toRadians(FOV / 2.0)).toFloat()
        return 2f * DISTANCE * t / height / sin(Math.toRadians(PITCH.toDouble())).toFloat()
    }

    /** Where the top of the landmark at [p] shows on a view of [size] pixels, with the target at z [focus]. */
    fun screen(p: Spot, focus: Float, size: IntSize, distance: Float = DISTANCE): Offset {
        if (size.height == 0) return Offset(-1e6f, -1e6f)
        val pitch = Math.toRadians(PITCH.toDouble())
        val sp = sin(pitch).toFloat()
        val cp = cos(pitch).toFloat()
        // The eye sits up and back along the view, which looks towards -z.
        val ex = 0f
        val ey = distance * sp
        val ez = focus + distance * cp
        val rx = p.x - ex
        val ry = p.y + p.top * 0.5f * p.scale - ey
        val rz = p.z - ez
        val up = ry * cp - rz * sp
        val depth = -(ry * sp + rz * cp)
        val t = tan(Math.toRadians(FOV / 2.0)).toFloat()
        val aspect = size.width.toFloat() / size.height
        val nx = rx / (depth * t * aspect)
        val ny = up / (depth * t)
        return Offset((nx + 1f) / 2f * size.width, (1f - ny) / 2f * size.height)
    }
}
