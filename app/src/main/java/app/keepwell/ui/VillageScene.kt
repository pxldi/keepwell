package app.keepwell.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.keepwell.core.Actions
import app.keepwell.core.Building
import app.keepwell.core.Construction
import app.keepwell.core.Kind
import app.keepwell.core.GameState
import app.keepwell.core.Ground
import app.keepwell.core.Models
import app.keepwell.core.Paths
import app.keepwell.core.Prop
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
    /** Tiles of a wall line being laid, shown as ghost wall. */
    wallDraft: List<Pair<Int, Int>> = emptyList(),
    wallFits: Boolean = true,
    selectedWall: Pair<Int, Int>? = null,
    /** Things that stand in the village for a while, such as the trader's cart. */
    props: List<Prop> = emptyList(),
    onTap: ((Int, Int, Ground) -> Unit)? = null,
    overlay: @Composable BoxScope.(IntSize) -> Unit = {},
) {
    val walkers = remember { arrayOfNulls<ModelNode>(MAX_WALKERS) }
    val hall = s.buildings.firstOrNull { it.kind == app.keepwell.core.Kind.Hall }
    val hx = hall?.cx ?: (Village.SIZE / 2f)
    val hz = hall?.cz ?: (Village.SIZE / 2f)
    val troops = Troop.entries.flatMap { t -> List(Village.ready(s, t)) { t } }.take(MAX_WALKERS)
    IsoStage(
        engine, modelLoader, cam, modifier,
        continuous = true,
        onFrame = { nanos ->
            val t = nanos / 1e9f
            walkers.forEachIndexed { i, n -> n?.let { stroll(it, i, t, hx, hz) } }
        },
        onTap = onTap,
        overlay = { size ->
            for (c in s.sites) key(c.id, c.upgrade) { SiteChip(cam, size, c, s.focus != null, placing?.moving == c.id) }
            overlay(size)
        },
    ) {
        Model(modelLoader, "ground", Float3(0f))
        Models.fog(Village.open(Village.hearth(s)))?.let { Model(modelLoader, it, Float3(0f)) }
        val paths = remember(s.buildings, s.sites) { Paths.tiles(s) }
        val doors = remember(s.buildings) { s.buildings.map { Paths.door(it) to it } }
        for ((x, z) in paths) key("path", x, z) {
            Model(modelLoader, "path", Float3(x + 0.5f, 0.004f, z + 0.5f))
            // A link runs to the next path tile in +x and +z; the one before draws the link in -x and -z.
            if (x + 1 to z in paths) Model(modelLoader, "path_link", Float3(x + 1f, 0.004f, z + 0.5f))
            if (x to z + 1 in paths) Model(modelLoader, "path_link", Float3(x + 0.5f, 0.004f, z + 1f), rotY = 90f)
        }
        // From each door tile on the network up to its building's door.
        for ((tile, b) in doors) if (tile in paths) key("door", b.id) {
            val (x, z) = tile
            if (b.kind == Kind.Library) Model(modelLoader, "path_link", Float3(x.toFloat(), 0.004f, z + 0.5f))
            else Model(modelLoader, "path_link", Float3(x + 0.5f, 0.004f, z.toFloat()), rotY = 90f)
        }
        for (b in s.buildings) {
            if (placing?.moving == b.id) continue
            key(b.id) { BuildingNode(modelLoader, b) }
        }
        for (c in s.sites) {
            if (placing?.moving == c.id) continue
            key(c.id, c.upgrade) { SiteNode(modelLoader, c) }
        }
        for (p in props) key("prop", p.model, p.x, p.z) { Model(modelLoader, p.model, Float3(p.x, 0f, p.z), rotY = p.turn) }
        val posts = remember(s.walls) { s.walls.associate { (it.x to it.z) to Models.wall(it.level) } }
        WallPieces(modelLoader, posts)
        if (wallDraft.isNotEmpty()) {
            val ghost = wallDraft.filter { it !in posts }.associateWith { Models.wall(1) }
            WallPieces(modelLoader, ghost + posts.filterKeys { it in wallDraft }, only = ghost.keys)
            for ((x, z) in wallDraft) key("draft", x, z) { Footprint(x, z, 1, if (wallFits) GhostOk else GhostBad) }
        }
        selectedWall?.let { (x, z) -> Footprint(x, z, 1, SelectFrame) }
        placing?.let { p ->
            // The id the building will get, so the ghost shows the look it will be built in.
            val ghost = Building(p.moving ?: s.nextId, p.kind, 1, p.x, p.z)
            Model(modelLoader, Models.building(ghost), Float3(ghost.cx, 0.02f, ghost.cz))
            Footprint(p.x, p.z, p.kind.size, if (placeFits) GhostOk else GhostBad)
        }
        selected?.let { id ->
            s.buildings.firstOrNull { it.id == id }?.let { Footprint(it.x, it.z, it.kind.size, SelectFrame) }
                ?: s.sites.firstOrNull { it.id == id }?.let { Footprint(it.x, it.z, it.kind.size, SelectFrame) }
        }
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

/**
 * How tall each building stands, in tiles. docs/ART.md caps every building's highest level at 1.6
 * and each level below it 0.2 lower, so this is that cap less a little. Taps and labels use it.
 */
fun heightOf(kind: Kind, level: Int): Float = 1.5f - 0.2f * (kind.levels.size - level.coerceIn(1, kind.levels.size))

/**
 * The building or site the owner tapped, by id. A tap on a roof lands on the ground behind the
 * building, so this walks back along the view ray: [g] moved t tiles towards the camera on both
 * axes is where the ray stands about t tiles high. The building nearest the camera wins.
 */
fun pickAt(s: GameState, g: Ground): Int? {
    var t = 1.9f
    while (t >= 0f) {
        val x = kotlin.math.floor(g.x + t).toInt()
        val z = kotlin.math.floor(g.z + t).toInt()
        fun inside(bx: Int, bz: Int, size: Int) = x in bx until bx + size && z in bz until bz + size
        s.buildings.firstOrNull { inside(it.x, it.z, it.kind.size) && heightOf(it.kind, it.level) >= t }?.let { return it.id }
        s.sites.firstOrNull { !it.upgrade && inside(it.x, it.z, it.kind.size) && siteHeight(it) >= t }?.let { return it.id }
        t -= 0.25f
    }
    return null
}

/** The wall tile the owner tapped. Walls are low, so the view ray is walked back only a little. */
fun pickWall(s: GameState, g: Ground): Pair<Int, Int>? {
    var t = 0.5f
    while (t >= 0f) {
        val x = kotlin.math.floor(g.x + t).toInt()
        val z = kotlin.math.floor(g.z + t).toInt()
        if (s.walls.any { it.x == x && it.z == z }) return x to z
        t -= 0.25f
    }
    return null
}

private fun siteHeight(c: Construction) = maxOf(heightOf(c.kind, c.level) * rise(c), 0.9f)

/** How far a new building has risen: a fifth at the start, all of it when done. */
private fun rise(c: Construction) = 0.2f + 0.8f * c.progress

private val Timber = 0xFFC8925A.toInt()

/**
 * A building under way. A new one rises out of its footprint inside a timber scaffold; an upgrade
 * keeps the building as it is and only gets the scaffold.
 */
@Composable
private fun SceneScope.SiteNode(modelLoader: ModelLoader, c: Construction) {
    val b = Building(c.id, c.kind, if (c.upgrade) c.level - 1 else c.level, c.x, c.z)
    if (!c.upgrade) {
        rememberModelInstance(modelLoader, "models/${Models.building(b)}.glb")?.let {
            ModelNode(modelInstance = it, autoAnimate = false, position = Float3(b.cx, 0f, b.cz), scale = Float3(1f, rise(c), 1f))
        }
        Footprint(c.x, c.z, c.kind.size, Timber)
    }
    val wood = remember { materialLoader.createUnlitColorInstance(Timber) }
    val size = c.kind.size.toFloat()
    val h = minOf(heightOf(c.kind, b.level), 2.4f) * if (c.upgrade) 1f else 0.85f
    val w = 0.09f
    val inset = 0.12f
    for ((px, pz) in listOf(inset to inset, size - inset to inset, inset to size - inset, size - inset to size - inset)) {
        CubeNode(size = Float3(w, h, w), materialInstance = wood, position = Float3(c.x + px, h / 2, c.z + pz))
    }
    // Two rails round the top and the middle.
    for (y in listOf(h * 0.5f, h - w / 2)) {
        val span = size - 2 * inset
        CubeNode(size = Float3(span, w * 0.7f, w * 0.7f), materialInstance = wood, position = Float3(c.x + size / 2, y, c.z + inset))
        CubeNode(size = Float3(span, w * 0.7f, w * 0.7f), materialInstance = wood, position = Float3(c.x + size / 2, y, c.z + size - inset))
        CubeNode(size = Float3(w * 0.7f, w * 0.7f, span), materialInstance = wood, position = Float3(c.x + inset, y, c.z + size / 2))
        CubeNode(size = Float3(w * 0.7f, w * 0.7f, span), materialInstance = wood, position = Float3(c.x + size - inset, y, c.z + size / 2))
    }
}

/** "45 s", "12 min", "3 h 20 min". */
fun shortTime(ms: Long): String {
    val sec = (ms + 999) / 1000
    if (sec < 60) return "$sec s"
    val min = (sec + 59) / 60
    if (min < 60) return "$min min"
    val h = min / 60
    val m = min % 60
    return if (m == 0L) "$h h" else "$h h $m min"
}

/** The time left and a progress bar, floating over a building site. */
@Composable
private fun SiteChip(cam: IsoCam, size: IntSize, c: Construction, focusing: Boolean, hidden: Boolean) {
    if (hidden || size.width == 0) return
    val top = minOf(heightOf(c.kind, c.level), 2.6f) + 0.35f
    Column(
        Modifier
            .layout { m, k ->
                val p = m.measure(k.copy(minWidth = 0, minHeight = 0))
                layout(p.width, p.height) {
                    val at = cam.screen(c.x + c.kind.size / 2f, top, c.z + c.kind.size / 2f, size)
                    p.place((at.x - p.width / 2).toInt(), (at.y - p.height).toInt())
                }
            }
            .clip(RoundedCornerShape(8.dp))
            .background(Glass.Deep.copy(alpha = 0.78f))
            .padding(horizontal = 7.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            shortTime(Actions.timeLeft(c, focusing)) + if (focusing) " ×${Village.FOCUS_BUILD_SPEED}" else "",
            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
            color = if (focusing) Glass.Moss else Glass.Ink,
        )
        Spacer(Modifier.height(3.dp))
        Box(Modifier.width(46.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.Black.copy(alpha = 0.5f))) {
            Box(Modifier.fillMaxWidth(c.progress).height(4.dp).background(Glass.Moss))
        }
    }
}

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

/**
 * Wall posts at the centres of [posts]' tiles and links to the next post in +x and +z. With [only],
 * just those tiles' posts and links are drawn, the rest of [posts] only joins them.
 */
@Composable
fun SceneScope.WallPieces(modelLoader: ModelLoader, posts: Map<Pair<Int, Int>, String>, only: Set<Pair<Int, Int>>? = null) {
    for ((tile, model) in posts) {
        val (x, z) = tile
        val mine = only == null || tile in only
        if (mine) key("wall", x, z, model) { Model(modelLoader, model, Float3(x + 0.5f, 0f, z + 0.5f)) }
        val east = x + 1 to z
        val south = x to z + 1
        if (east in posts && (mine || east in only.orEmpty())) key("wallx", x, z, model) {
            Model(modelLoader, Models.wallLink(model, alongX = true), Float3(x + 1f, 0f, z + 0.5f))
        }
        if (south in posts && (mine || south in only.orEmpty())) key("wallz", x, z, model) {
            Model(modelLoader, Models.wallLink(model, alongX = false), Float3(x + 0.5f, 0f, z + 1f))
        }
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
    val clips = n.clips
    // Walk clips are made for 1.3 tiles a second; a stroll is slower, so its steps are too.
    if (clips.animated) clips.pose(if (moving) "Walk" else "Idle", if (moving) walked * speed * r * 0.9f / 1.3f + i * 0.37f else t + i * 0.61f)
    val bob = if (moving && !clips.animated) kotlin.math.abs(sin(t * 9f + i)) * 0.05f else 0f
    n.position = Float3(x.coerceIn(0.3f, Village.SIZE - 0.3f), bob, z.coerceIn(0.3f, Village.SIZE - 0.3f))
    n.rotation = Float3(0f, Math.toDegrees(atan2((nx - x).toDouble(), (nz - z).toDouble())).toFloat(), 0f)
}
