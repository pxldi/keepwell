package app.keepwell.ui

import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.keepwell.core.Homes
import app.keepwell.core.DayPhase
import app.keepwell.core.Rhythms
import app.keepwell.core.LocalSky
import app.keepwell.core.Sun
import app.keepwell.core.Weather
import app.keepwell.stage.Daylight
import java.time.ZoneId
import app.keepwell.core.Piles
import app.keepwell.core.HabitDay
import app.keepwell.core.Villager
import app.keepwell.ui.kit.KwTextShadow
import app.keepwell.ui.kit.NoticeMs
import androidx.compose.runtime.State
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import app.keepwell.core.Villagers
import app.keepwell.core.Critter
import app.keepwell.core.CritterKind
import app.keepwell.core.Critters
import app.keepwell.core.Find
import app.keepwell.core.FindKind
import app.keepwell.core.Wilds
import app.keepwell.core.Patrol
import app.keepwell.stage.VillagerLook
import androidx.compose.runtime.mutableFloatStateOf
import kotlin.math.hypot
import kotlin.math.cos
import kotlin.math.sin
import app.keepwell.core.Cairn
import app.keepwell.core.Cairns
import app.keepwell.core.Habit
import app.keepwell.core.Quits
import app.keepwell.stage.Item
import androidx.compose.runtime.produceState
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay
import app.keepwell.core.Res
import app.keepwell.ui.kit.painter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import app.keepwell.core.Actions
import app.keepwell.core.Building
import app.keepwell.core.Camps
import app.keepwell.core.Construction
import app.keepwell.core.GameState
import app.keepwell.core.Keepsakes
import app.keepwell.core.Keepsake
import app.keepwell.core.KeepsakeKind
import app.keepwell.core.Ground
import app.keepwell.core.Kind
import app.keepwell.core.Models
import app.keepwell.core.Prop
import app.keepwell.core.Village
import app.keepwell.stage.Actor
import app.keepwell.stage.Forest
import app.keepwell.stage.Poses
import app.keepwell.stage.Scene
import app.keepwell.stage.SceneBuilder
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.BurstAt
import app.keepwell.ui.kit.BurstStyle
import app.keepwell.ui.kit.CheerColors
import app.keepwell.ui.kit.KwMotion
import app.keepwell.ui.kit.flightTarget
import app.keepwell.ui.kit.kwPop
import app.keepwell.ui.kit.kwReducedMotion
import app.keepwell.ui.kit.rememberCheer
import app.keepwell.ui.kit.rememberKwHaptics
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity

/**
 * The village in 3D. Ready troops wander their army camps ([Camps.pose]) and each habit's villager
 * lives at its home building ([Villagers]); a tap on a villager shows its habit's name over it.
 * [placing] shows a ghost and its footprint, green where it fits and red where it does not.
 * [selected] gets a footprint frame.
 */
@Composable
fun VillageScene(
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
    selectedTrap: Pair<Int, Int>? = null,
    /** A wall line is being laid, so the tile grid shows even before its first tile. */
    walling: Boolean = wallDraft.isNotEmpty(),
    /** Traps are being set, so the tile grid shows where they can land. */
    trapping: Boolean = false,
    selectedKeepsake: Pair<Int, Int>? = null,
    /** A keepsake is being placed, so the tile grid shows where it can stand. */
    keepsaking: Boolean = false,
    /** The quit habit whose cairn is selected, by id. */
    selectedCairn: String? = null,
    /** A sheet covers the village, so a cairn's moment waits until it closes. */
    covered: Boolean = false,
    /** A cairn reached a mark and its moment is about to play. */
    onCairnMark: (Cairn) -> Unit = {},
    onTap: ((Int, Int, Ground) -> Unit)? = null,
    /** A held finger, as [IsoStage] reports it, for dragging things about. */
    onHold: ((Ground?) -> Unit)? = null,
    onGrab: ((Ground, Boolean) -> Boolean)? = null,
    /** A trap or keepsake under a finger, drawn as a ghost where it hovers. */
    carried: Carried? = null,
    carryFits: Boolean = true,
    /** The last collect, which flies its numbers up from the yards once. */
    collected: Collect? = null,
    /** Tapping a pile's bubble collects; null shows no bubbles (the tour, screenshots of other things). */
    onCollect: (() -> Unit)? = null,
    /** The last find cleared, which bursts once where it stood. */
    cleared: Cleared? = null,
    /** A hare or a robin was tapped and runs off. */
    onFright: (CritterKind) -> Unit = {},
    /** The owner's sky, when they opted in to it. */
    sky: LocalSky? = null,
    /** A time of day or a weather the debug tools force. */
    forced: ForcedSky? = null,
    /**
     * Seconds a habit's villager waits at its door after the keep before it walks out, so the
     * tour's camera arrives at the home building first.
     */
    walkLead: Float = 0f,
    overlay: @Composable BoxScope.(IntSize) -> Unit = {},
) {
    // The lamps and the light follow the clock, so the scene is built again each minute.
    val minute by produceState(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)) {
        while (true) {
            delay(60_000L - System.currentTimeMillis() % 60_000L)
            value = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)
        }
    }
    val scene = remember(s, placing, placeFits, selected, wallDraft, wallFits, selectedWall, props, selectedTrap, walling, trapping, selectedKeepsake, keepsaking, carried, carryFits, minute, sky, forced, selectedCairn) {
        villageScene(s, placing, placeFits, selected, wallDraft, wallFits, selectedWall, props, selectedTrap, walling, trapping, selectedKeepsake, keepsaking, carried, carryFits, minute, sky, forced = forced, selectedCairn = selectedCairn)
    }
    val troopCount = scene.actors.count { it.i < PATROL_ID_BASE }
    val patrol = remember(s, placing?.moving) { Patrol.walkers(s, skip = placing?.moving) }
    val roster = remember(s, minute) { Villagers.of(s, minute, MAX_WALKERS) }
    val critters = remember(s) { Critters.of(s) }
    // The second each frightened animal ran off, by its index, and where each stood on the last frame.
    val fled = remember(critters) { HashMap<Int, Float>() }
    val critterSpots = remember { FloatArray(Critters.MAX * 2) }
    // The clock starts at the first frame, so the seconds stay small enough for a Float to step smoothly.
    val clock = remember { longArrayOf(-1L, 0L) }
    fun seconds() = if (clock[0] < 0) 0f else (clock[1] - clock[0]) / 1e9f
    // A habit kept while the owner looks: its villager walks out of the door from that second.
    val keptAt = remember { HashMap<String, Float>() }
    val seen = remember { HashMap<String, HabitDay>() }
    LaunchedEffect(roster) {
        val now = seconds()
        for (v in roster) {
            val before = seen.put(v.habit.id, v.day)
            if (v.day == HabitDay.Kept && before != null && before != HabitDay.Kept && clock[0] >= 0) keptAt[v.habit.id] = now + walkLead
            if (v.day != HabitDay.Kept) keptAt.remove(v.habit.id)
        }
    }
    // Where each villager stood on the last frame, x and z, for taps and the name label.
    val spots = remember { FloatArray(MAX_WALKERS * 2) }
    var named by remember { mutableStateOf<Pair<String, Int>?>(null) }
    val tick = remember { mutableFloatStateOf(0f) }
    IsoStage(
        cam, scene, modifier,
        onFrame = { nanos, poses ->
            if (clock[0] < 0) clock[0] = nanos
            clock[1] = nanos
            val t = seconds()
            for (i in 0 until troopCount) stroll(poses, Camps.pose(s, i, t), i, i, t)
            posePatrol(patrol, t, poses)
            poseVillagers(s, roster, t, poses, keptAt, spots)
            poseCritters(critters, t, poses, fled, critterSpots)
            if (named != null) tick.floatValue = t
        },
        onTap = onTap?.let { tap ->
            { x, z, g ->
                val free = placing == null && !walling && !trapping && !keepsaking && carried == null
                val hit = if (free) pickVillager(spots, roster.size, g) else null
                // A tap on a hare or a robin that is still about frightens it off; a tame animal hops for joy.
                val animal = if (free && hit == null) Critters.pick(critterSpots, critters.size, g.x, g.z)?.takeIf { i ->
                    val since = fled[i]?.let { seconds() - it }
                    since == null || since >= Critters.busy(critters[i].kind)
                } else null
                when {
                    hit != null -> named = roster[hit].habit.id to (named?.second ?: 0) + 1
                    animal != null -> { fled[animal] = seconds(); onFright(critters[animal].kind) }
                    else -> { named = null; tap(x, z, g) }
                }
            }
        },
        onHold = onHold,
        onGrab = onGrab,
        overlay = { size ->
            for (c in s.sites) key(c.id, c.upgrade) { SiteChip(cam, size, s, c, s.focus != null, placing?.moving == c.id) }
            BuildPuffs(cam, size, s)
            FindBurst(cam, size, cleared)
            CairnMoments(cam, size, s, covered, onCairnMark)
            if (placing == null) for (k in s.keepsakes) {
                val lifted = carried?.keepsake == k
                if (k.kind == KeepsakeKind.Statue && k.name != null && k.placed && !lifted) key("plaque", k.x, k.z) { StatuePlaque(cam, size, k) }
            }
            named?.let { (id, n) ->
                val i = roster.indexOfFirst { it.habit.id == id }
                if (i >= 0) key("named", n) {
                    VillagerName(cam, size, roster[i].habit.name, { spots[i * 2] }, { spots[i * 2 + 1] }, tick) { if (named?.second == n) named = null }
                }
            }
            if (onCollect != null && placing == null) {
                for (b in s.buildings) {
                    // A building can show more than one pile, as the Hearth does before any storage stands.
                    val here = Res.entries.filter { Piles.spot(s, it) == b.kind }
                    for ((i, r) in here.withIndex()) key("pile", b.id, r) {
                        PileChip(cam, size, b, r, Piles.at(s, b.kind, r), onCollect, stack = i)
                        CollectFly(cam, size, b, r, collected)
                    }
                }
            }
            overlay(size)
        },
    )
}

/** Everything the village shows, as Godot draws it. */
fun villageScene(
    s: GameState,
    placing: Placement? = null,
    placeFits: Boolean = true,
    selected: Int? = null,
    wallDraft: List<Pair<Int, Int>> = emptyList(),
    wallFits: Boolean = true,
    selectedWall: Pair<Int, Int>? = null,
    props: List<Prop> = emptyList(),
    selectedTrap: Pair<Int, Int>? = null,
    walling: Boolean = wallDraft.isNotEmpty(),
    trapping: Boolean = false,
    selectedKeepsake: Pair<Int, Int>? = null,
    keepsaking: Boolean = false,
    carried: Carried? = null,
    carryFits: Boolean = true,
    /** The moment the scene shows, for the lamps and the light. */
    now: LocalDateTime = LocalDateTime.now(),
    /** The owner's sky, when they opted in to it. */
    sky: LocalSky? = null,
    /** The phone's time zone, which [now] is in, for the sun's times. */
    zone: ZoneId = ZoneId.systemDefault(),
    /** A time of day or a weather the debug tools force. */
    forced: ForcedSky? = null,
    /** The quit habit whose cairn is selected, by id; its footprint shows. */
    selectedCairn: String? = null,
): Scene {
    // A forced time of day moves the clock for the lamps too, so the evening shows its dark lamps.
    // It is the middle of that part of a day with the fixed times, whatever the owner's sky says.
    val clock = forced?.phase?.let { now.with(Sun.middle(it)) } ?: now
    val light = if (forced?.phase != null) Sun.light(clock.toLocalTime(), Sun.FIXED) else Sun.light(clock, zone, sky)
    val weather = forced?.weather ?: sky?.weather
    val g = SceneBuilder()
    g.model("ground", "ground", 0f, 0f, 0f)
    // The buildings stand on soft footprints that do not show the tiles, so the grid shows while
    // something is being placed or moved, as Clash of Clans does it.
    if (placing != null || walling || trapping || keepsaking || carried != null) grid(g, Village.hearth(s))
    for (b in s.buildings) {
        if (placing?.moving == b.id) continue
        Models.building(b).let { g.model("b:${b.id}", it, b.cx, 0f, b.cz, drop = true, fire = Models.fire(it)) }
    }
    for (c in s.sites) {
        if (placing?.moving == c.id) continue
        site(g, c)
    }
    for (p in props) g.model("prop:${p.model}:${p.x}:${p.z}", p.model, p.x, 0f, p.z, rotY = p.turn)
    for (t in s.traps) if (t != carried?.trap) g.model("trap:${t.x}:${t.z}", if (t.armed) t.kind.model else t.kind.sprungModel, t.x + 0.5f, 0f, t.z + 0.5f)
    selectedTrap?.let { (x, z) -> g.footprint("trapframe", x, z, 1, SelectFrame) }
    // A find drops in like a new building when it grows, turned a little so no two stand alike.
    for (f in s.finds.standing) g.model("find:${f.x}:${f.z}", f.kind.model, f.x + 0.5f, 0f, f.z + 0.5f, rotY = findTurn(f), drop = true)
    for (k in s.keepsakes) {
        if (k == carried?.keepsake) continue
        val x = k.x ?: continue
        val z = k.z ?: continue
        g.model("keepsake:$x:$z", k.kind.model, x + k.kind.size / 2f, 0f, z + k.kind.size / 2f, drop = true)
    }
    selectedKeepsake?.let { (x, z) ->
        Keepsakes.at(s, x, z)?.let { k -> g.footprint("keepsakeframe", k.x!!, k.z!!, k.kind.size, SelectFrame) }
    }
    val day = Rhythms.day(s, clock.toLocalDate(), clock.toLocalTime())
    for (c in s.cairns) {
        if (c == carried?.cairn) continue
        val h = s.habits.firstOrNull { it.id == c.habit && it.quit } ?: continue
        cairn(g, c, h, Quits.held(h, day))
    }
    selectedCairn?.let { id -> Cairns.of(s, id)?.let { g.footprint("cairnframe", it.x, it.z, Cairns.SIZE, SelectFrame) } }
    val posts = s.walls.associate { (it.x to it.z) to Models.wall(it.level) }
    wallPieces(g, "wall", posts)
    if (wallDraft.isNotEmpty()) {
        val ghost = wallDraft.filter { it !in posts }.associateWith { Models.wall(1) }
        wallPieces(g, "draft", ghost + posts.filterKeys { it in wallDraft }, only = ghost.keys)
        for ((x, z) in wallDraft) g.footprint("draftframe:$x:$z", x, z, 1, if (wallFits) GhostOk else GhostBad)
    }
    selectedWall?.let { (x, z) -> g.footprint("wallframe", x, z, 1, SelectFrame) }
    placing?.let { p ->
        // The id the building will get, so the ghost shows the look it will be built in.
        val ghost = Building(p.moving ?: s.nextId, p.kind, 1, p.x, p.z)
        Models.building(ghost).let { g.model("ghost", it, ghost.cx, 0.02f, ghost.cz, fire = Models.fire(it)) }
        g.footprint("ghostframe", p.x, p.z, p.kind.size, if (placeFits) GhostOk else GhostBad)
    }
    carried?.let { c ->
        val model = c.trap?.let { if (it.armed) it.kind.model else it.kind.sprungModel } ?: c.keepsake?.kind?.model
            ?: c.cairn?.let { "rocks_b" }
        if (model != null) g.model("carried", model, c.x + c.size / 2f, 0.02f, c.z + c.size / 2f)
        g.footprint("carriedframe", c.x, c.z, c.size, if (carryFits) GhostOk else GhostBad)
    }
    selected?.let { id ->
        s.buildings.firstOrNull { it.id == id }?.let { g.footprint("selframe", it.x, it.z, it.kind.size, SelectFrame) }
            ?: s.sites.firstOrNull { it.id == id }?.let { g.footprint("selframe", it.x, it.z, it.kind.size, SelectFrame) }
    }
    val troops = Camps.troops(s).take(MAX_WALKERS)
    // The villagers have a cap of their own, so a big army never hides the owner's habits.
    val villagers = Villagers.of(s, now, MAX_WALKERS)
    val patrol = Patrol.walkers(s, skip = placing?.moving)
    val actors = troops.mapIndexed { i, t -> Actor(i, Models.unit(t.unit)) } +
        patrol.mapIndexed { i, w -> Actor(PATROL_ID_BASE + i, Models.unit(w.troop.unit)) } +
        villagers.mapIndexed { i, v -> Actor(VILLAGER_ID_BASE + i, Models.villager(v.habit.goal, v.woman)) } +
        Critters.of(s).mapIndexed { i, c -> Actor(CRITTER_ID_BASE + i, c.kind.model) }
    val looks = villagers.mapIndexed { i, v -> VillagerLook(VILLAGER_ID_BASE + i, v.lantern) }
    // The woods stand round the plot even once the Hearth has opened all of it.
    val woods = Forest(Village.open(Village.hearth(s)), Village.SIZE)
    val map = if (app.keepwell.core.Campaign.opened(s, 2)) 2 else 1
    val board = CampaignMap.board(map)
    val preload = listOf("${board.name}_ground", "${board.name}_trees", "${board.name}_clouds", "lm_ring", "lm_siege", "lm_den", "tent", "tent_b", "rot_imp", "bog_slinger")
    val lamps = Homes.lamps(s, clock.toLocalDate(), clock.toLocalTime(), Rhythms.starts(s)).entries.associate { (id, lamp) -> "b:$id" to lamp.name.lowercase() } +
        Homes.quitLamps(s, clock.toLocalDate(), clock.toLocalTime(), Rhythms.starts(s))
            .filterKeys { id -> s.cairns.any { it.habit == id && it != carried?.cairn } }
            .entries.associate { (id, lamp) -> "q:$id" to lamp.name.lowercase() }
    val daylight = Daylight(light.sun, weather?.name?.lowercase(), light.warm, light.arc, light.phase.name.lowercase())
    // Falling rain and snow need frames; clear weather leaves the idle village at its low rate.
    val fps = if (weather in FALLING) CALM_FPS else null
    return Scene(g.items, actors, woods, preload = preload, lamps = lamps, daylight = daylight, fps = fps, villagers = looks.ifEmpty { null })
}

/** A time of day or a weather the debug tools force on the village, so each can be seen at any hour. */
data class ForcedSky(val phase: DayPhase? = null, val weather: Weather? = null)

private val FALLING = setOf(Weather.Rain, Weather.Storm, Weather.Snow)

/** godot/main.gd's CALM_FPS: enough for rain to fall smoothly. */
private const val CALM_FPS = 30

private const val MAX_WALKERS = 18

/** The actor id of the first villager; troops take the ids below it. */
const val VILLAGER_ID_BASE = 1000

/** The actor id of the first patrol troop ([Patrol]); the camps' troops take the ids below it. */
const val PATROL_ID_BASE = 900

/** The actor id of the first hare or robin ([Critters]), after the few patrol troops. */
const val CRITTER_ID_BASE = 960

/** Poses the animals of [critters] at [t] seconds, as [villageScene] added them, and puts each one's x and z in [spots]. */
fun poseCritters(critters: List<Critter>, t: Float, poses: Poses, fled: Map<Int, Float>, spots: FloatArray) {
    for ((i, c) in critters.withIndex()) {
        val p = Critters.pose(c, t, fled[i])
        if (i * 2 + 1 < spots.size) { spots[i * 2] = p.x; spots[i * 2 + 1] = p.z }
        poses.add(CRITTER_ID_BASE + i, p.x, p.y, p.z, Math.toDegrees(p.facing.toDouble()).toFloat(), p.tilt, p.visible)
    }
}

/** How far a find is turned, in degrees: a little either way by its tile, so the cut end of a log still faces the camera. */
fun findTurn(f: Find): Float = (Math.floorMod(f.x * 7 + f.z * 13, 5) - 2) * 9f

/** How tall a find stands, in tiles (tools/art/wilds.py), so a tap on its top counts. */
private const val FIND_HEIGHT = 0.5f

/** The find the owner tapped, walking back along the view ray as [pickAt] does. */
fun pickFind(s: GameState, g: Ground): Find? {
    var t = FIND_HEIGHT
    while (t >= 0f) {
        Wilds.at(s, kotlin.math.floor(g.x + t).toInt(), kotlin.math.floor(g.z + t).toInt())?.let { return it }
        t -= 0.25f
    }
    return null
}

/** Poses the patrol posts' troops of [walkers] at [t] seconds, as [villageScene] added them. */
fun posePatrol(walkers: List<Patrol.Walker>, t: Float, poses: Poses) {
    for ((i, w) in walkers.withIndex()) stroll(poses, Patrol.pose(w, t), PATROL_ID_BASE + i, w.post * 7 + w.i, t)
}

/**
 * Poses the villagers of [roster] at [t] seconds as actors from [VILLAGER_ID_BASE], as
 * [villageScene] added them. [keptAt] holds the second a habit was seen kept, and [spots], when
 * given, gets each villager's x and z.
 */
fun poseVillagers(s: GameState, roster: List<Villager>, t: Float, poses: Poses, keptAt: Map<String, Float> = emptyMap(), spots: FloatArray? = null) {
    for ((i, v) in roster.withIndex()) {
        val p = Villagers.pose(s, v, t, keptAt[v.habit.id])
        val x = p.x.coerceIn(0.3f, Village.SIZE - 0.3f)
        val z = p.z.coerceIn(0.3f, Village.SIZE - 0.3f)
        if (spots != null && i * 2 + 1 < spots.size) { spots[i * 2] = x; spots[i * 2 + 1] = z }
        val seed = Math.floorMod(v.habit.id.hashCode(), 97)
        poses.add(
            VILLAGER_ID_BASE + i, x, 0f, z, Math.toDegrees(p.facing.toDouble()).toFloat(),
            clip = when (p.act) {
                Villagers.Act.Walk -> Poses.WALK
                Villagers.Act.Stand -> Poses.IDLE
                Villagers.Act.Sit -> Poses.SIT
            },
            // Walk clips are made for 1.3 tiles a second, so the steps follow the ground covered.
            time = if (p.act == Villagers.Act.Walk) p.walked / 1.3f + seed * 0.37f else t + seed * 0.61f,
        )
    }
}

/** How tall a villager stands, in tiles, and how near the view ray has to pass it to count as a tap on it. */
private const val FIGURE = 0.75f
private const val REACH = 0.3f

/**
 * The villager a tap that met the ground at [g] lands on, by its index in [spots], or null. The
 * view ray rises about a tile for each tile it comes towards the camera on both axes ([pickAt]),
 * so it passes over a villager's feet at (x, z) when it is that far up.
 */
fun pickVillager(spots: FloatArray, count: Int, g: Ground): Int? {
    var best: Int? = null
    var nearest = REACH
    for (i in 0 until minOf(count, spots.size / 2)) {
        val x = spots[i * 2] - g.x
        val z = spots[i * 2 + 1] - g.z
        val up = ((x + z) / 2f).coerceIn(0f, FIGURE)
        val d = hypot(x - up, z - up)
        if (d < nearest) { nearest = d; best = i }
    }
    return best
}

/**
 * A habit's name over its villager, after a tap on it, on the dark smoke the village's chips use.
 * It follows the villager: [x] and [z] read where it stood on the last frame, and [tick] moves on
 * with every frame. It closes itself after a notice's time ([NoticeMs]), or at a tap.
 */
@Composable
fun VillagerName(cam: IsoCam, size: IntSize, name: String, x: () -> Float, z: () -> Float, tick: State<Float>, onDone: () -> Unit) {
    if (size.width == 0) return
    LaunchedEffect(Unit) {
        delay(NoticeMs)
        onDone()
    }
    BasicText(
        name, maxLines = 1, overflow = TextOverflow.Ellipsis,
        style = Kw.type.label.copy(color = KwColors.Ink),
        modifier = Modifier
            .layout { m, c ->
                val p = m.measure(c.copy(minWidth = 0, minHeight = 0, maxWidth = 160.dp.roundToPx()))
                layout(p.width, p.height) {
                    tick.value
                    val at = cam.screen(x(), FIGURE + 0.2f, z(), size)
                    p.place((at.x - p.width / 2).toInt(), (at.y - p.height).toInt())
                }
            }
            .clip(RoundedCornerShape(8.dp))
            .background(KwColors.Glass)
            .border(1.dp, KwColors.GlassLine, RoundedCornerShape(8.dp))
            .clickable(onClickLabel = "Close") { onDone() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Thin lines along every tile edge of the open plot at Hearth [level], just over the grass. */
private fun grid(g: SceneBuilder, level: Int) {
    val lo = Village.openStart(level).toFloat()
    val hi = Village.openEnd(level).toFloat()
    val mid = (lo + hi) / 2
    val w = 0.035f
    for (i in Village.openStart(level)..Village.openEnd(level)) {
        g.box("grid:x:$i", w, 0.004f, hi - lo + w, i.toFloat(), 0.006f, mid, GridLine)
        g.box("grid:z:$i", hi - lo + w, 0.004f, w, mid, 0.006f, i.toFloat(), GridLine)
    }
}

/**
 * How tall each building stands, in tiles. docs/ART.md caps every building's highest level at 1.6
 * and each level below it 0.2 lower, so this is that cap less a little. Taps and labels use it.
 */
fun heightOf(kind: Kind, level: Int): Float =
    // From level 4 on, buildings keep the level 3 height and change material (docs/CONTENT.md).
    if (kind == Kind.Hall) hearthFlame(level)
    else 1.5f - 0.2f * (minOf(kind.levels.size, 3) - level.coerceIn(1, kind.levels.size)).coerceAtLeast(0)

/** The Hearth is a low ring, but its flame (godot/fire.gd) stands this tall, and a tap on it counts. */
private fun hearthFlame(level: Int) = minOf(0.75f + 0.4f * (level - 1), 2.2f) * 0.8f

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

/** How tall each keepsake model stands, in tiles (tools/art/keepsakes.py), so a tap on its top counts. */
private fun keepsakeHeight(kind: KeepsakeKind) = when (kind) {
    KeepsakeKind.Statue -> 1.25f
    KeepsakeKind.Fountain -> 0.95f
    KeepsakeKind.Banner -> 1.45f
    KeepsakeKind.Arch -> 1.3f
}

/** The corner tile of the keepsake the owner tapped, walking back along the view ray as [pickAt] does. */
fun pickKeepsake(s: GameState, g: Ground): Pair<Int, Int>? {
    var t = 1.5f
    while (t >= 0f) {
        val x = kotlin.math.floor(g.x + t).toInt()
        val z = kotlin.math.floor(g.z + t).toInt()
        Keepsakes.at(s, x, z)?.takeIf { keepsakeHeight(it.kind) >= t }?.let { return it.x!! to it.z!! }
        t -= 0.25f
    }
    return null
}

/** The quit habit whose cairn the owner tapped, by id, walking back along the view ray as [pickAt] does. */
fun pickCairn(s: GameState, g: Ground): String? {
    var t = 0.75f
    while (t >= 0f) {
        Cairns.at(s, kotlin.math.floor(g.x + t).toInt(), kotlin.math.floor(g.z + t).toInt())?.let { return it.habit }
        t -= 0.25f
    }
    return null
}

/**
 * A quit habit's cairn, built from the game's rocks, standing stone and flower models until it has
 * a model of its own (the art pass): a ring of pebbles, a stone on the pile for each kept day up to
 * [PILE], and a piece more at each mark ([Quits.MARKS]): bigger ring stones at 7 days, a standing
 * stone at 14, flowers at 30 and a great stone at 90. A new stone or piece drops in with Godot's
 * bounce, which is the mark's moment in the world. [candles] are the urges held today, up to three.
 */
private fun cairn(g: SceneBuilder, c: Cairn, h: Habit, candles: Int) {
    val key = "q:${h.id}"
    // A tiny box under the ground that only gives the lamp a corner (godot/lamps.gd). It sits back and
    // to the right of the pile as the camera sees it, so the lantern does not stand in front of the stones.
    g.box(key, 0.02f, 0.002f, 0.02f, c.cx + LAMP_X, -0.05f, c.cz + LAMP_Z, 0xFF5A4A30.toInt())
    val stage = Quits.stage(h)
    val ring = if (stage >= 3) 0.5f else 0.34f
    for (i in 0 until 7) {
        val a = i * (2 * Math.PI / 7) + 0.3
        stone(g, "$key:r$i", c.cx + cos(a).toFloat() * 0.78f, 0f, c.cz + sin(a).toFloat() * 0.78f, ring, i)
    }
    for ((i, p) in PILE_SPOTS.take(minOf(Quits.days(h), PILE)).withIndex()) {
        stone(g, "$key:s$i", c.cx + p[0], p[1], c.cz + p[2], p[3], i + 3, drop = true)
    }
    if (stage >= 4) {
        val big = stage >= 6
        g.items += Item("$key:stone", listOf(c.cx - 0.45f, 0f, c.cz - 0.6f), m = if (big) "standingstone_3" else "standingstone_1", r = 20f, s = List(3) { if (big) 0.62f else 0.5f }, d = true)
    }
    if (stage >= 5) for (i in 0 until 5) {
        val a = i * (2 * Math.PI / 5) + 0.9
        g.items += Item("$key:f$i", listOf(c.cx + cos(a).toFloat() * 0.62f, 0f, c.cz + sin(a).toFloat() * 0.62f), m = "tuft_flower", r = i * 71f, d = true)
    }
    for (i in 0 until minOf(candles, Quits.URGE_CAP)) {
        val x = c.cx + 0.55f - i * 0.22f
        val z = c.cz + 0.45f + i * 0.22f
        g.box("$key:c$i", 0.07f, 0.16f, 0.07f, x, 0.08f, z, 0xFFF3E6C4.toInt())
        g.box("$key:cf$i", 0.045f, 0.07f, 0.045f, x, 0.2f, z, 0xFFFFB54A.toInt())
    }
}

/** One stone of a cairn, the two rock models taking turns so the pile does not repeat. */
private fun stone(g: SceneBuilder, key: String, x: Float, y: Float, z: Float, size: Float, i: Int, drop: Boolean = false) {
    g.items += Item(key, listOf(x, y, z), m = if (i % 2 == 0) "rocks" else "rocks_b", r = i * 67f, s = List(3) { size }, d = drop)
}

/** Stones on a cairn's pile, one per kept day: the most it shows. */
private const val PILE = 10

/** Where the lamp of a cairn's habit stands from its middle: back and to the right as the camera sees it. */
private const val LAMP_X = 0.4f
private const val LAMP_Z = -0.9f

/** Where each stone of the pile sits, as x, y and z from the cairn's middle and its size: a ring of five, then three, then two on top. */
private val PILE_SPOTS: List<FloatArray> = buildList {
    for (i in 0 until 5) {
        val a = i * (2 * Math.PI / 5)
        add(floatArrayOf(cos(a).toFloat() * 0.3f, 0f, sin(a).toFloat() * 0.3f, 0.6f))
    }
    for (i in 0 until 3) {
        val a = i * (2 * Math.PI / 3) + 0.5
        add(floatArrayOf(cos(a).toFloat() * 0.17f, 0.22f, sin(a).toFloat() * 0.17f, 0.52f))
    }
    add(floatArrayOf(0.02f, 0.42f, -0.02f, 0.46f))
    add(floatArrayOf(0f, 0.6f, 0f, 0.4f))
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
private fun site(g: SceneBuilder, c: Construction) {
    val b = Building(c.id, c.kind, if (c.upgrade) c.level - 1 else c.level, c.x, c.z)
    val key = "site:${c.id}:${c.upgrade}"
    if (!c.upgrade) {
        g.model("$key.model", Models.building(b), b.cx, 0f, b.cz, scaleY = rise(c))
        g.footprint("$key.frame", c.x, c.z, c.kind.size, Timber)
    }
    val size = c.kind.size.toFloat()
    val h = minOf(heightOf(c.kind, b.level), 2.4f) * if (c.upgrade) 1f else 0.85f
    val w = 0.09f
    val inset = 0.12f
    val corners = listOf(inset to inset, size - inset to inset, inset to size - inset, size - inset to size - inset)
    for ((i, corner) in corners.withIndex()) {
        g.box("$key.post$i", w, h, w, c.x + corner.first, h / 2, c.z + corner.second, Timber)
    }
    // Two rails round the top and the middle.
    for ((j, y) in listOf(h * 0.5f, h - w / 2).withIndex()) {
        val span = size - 2 * inset
        val r = w * 0.7f
        g.box("$key.rail$j.n", span, r, r, c.x + size / 2, y, c.z + inset, Timber)
        g.box("$key.rail$j.s", span, r, r, c.x + size / 2, y, c.z + size - inset, Timber)
        g.box("$key.rail$j.w", r, r, span, c.x + inset, y, c.z + size / 2, Timber)
        g.box("$key.rail$j.e", r, r, span, c.x + size - inset, y, c.z + size / 2, Timber)
    }
}

/** The screen point over the top of [b], where its bubbles float. */
private fun IsoCam.over(b: Building, size: IntSize) = screen(b.cx, minOf(heightOf(b.kind, b.level), 2.6f) + 0.3f, b.cz, size)

/**
 * A bubble over a farm or a lumber camp with what waits in its pile. It bobs so the eye finds it, and
 * a tap collects every pile at once.
 */
@Composable
private fun PileChip(cam: IsoCam, size: IntSize, b: Building, r: Res, amount: Int, onCollect: () -> Unit, stack: Int = 0) {
    if (amount <= 0 || size.width == 0) return
    val haptics = LocalHapticFeedback.current
    // A gain for the pile flies here from the Today list (HabitLine), and the bubble bumps as it lands.
    val grew = rememberCheer(amount)
    val bob by rememberInfiniteTransition(label = "pile").animateFloat(
        0f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob",
    )
    Row(
        Modifier
            .layout { m, k ->
                val p = m.measure(k.copy(minWidth = 0, minHeight = 0))
                layout(p.width, p.height) {
                    val at = cam.over(b, size)
                    val gap = stack * 6.dp.toPx()
                    p.place((at.x - p.width / 2).toInt(), (at.y - p.height * (1 + stack) - gap - bob * 6.dp.toPx()).toInt())
                }
            }
            .flightTarget("pile:${r.name}")
            .kwPop(grew, delay = KwMotion.Flight - 80)
            .clip(RoundedCornerShape(50))
            .background(KwColors.Glass)
            .border(1.dp, KwColors.Sun, RoundedCornerShape(50))
            .clickable(onClickLabel = "Collect") { haptics.performHapticFeedback(HapticFeedbackType.Confirm); onCollect() }
            .semantics { contentDescription = "$amount ${r.label} in the pile. Tap to collect." }
            .padding(start = 6.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(r.icon.painter(), null, Modifier.size(22.dp))
        Spacer(Modifier.width(4.dp))
        BasicText("$amount", style = Kw.type.label.copy(color = KwColors.Ink))
    }
}

/** "+12" rising from a yard and fading after each collect. */
@Composable
private fun CollectFly(cam: IsoCam, size: IntSize, b: Building, r: Res, c: Collect?) {
    if (c == null || size.width == 0) return
    val amount = c.got[r]
    if (amount <= 0) return
    // The bubble bursts as its pile is taken; the icons fly to the chips from the tap (StorageChip).
    if (!kwReducedMotion()) key(c.n) { BurstAt(c.n * 31 + r.ordinal, CheerColors.of(r.fill), BurstStyle.Sparks, count = 8, reach = 30.dp) { cam.over(b, size) } }
    val t = remember(c.n) { Animatable(0f) }
    LaunchedEffect(c.n) { t.animateTo(1f, tween(1100, easing = LinearOutSlowInEasing)) }
    if (t.value >= 1f) return
    Row(
        Modifier
            .layout { m, k ->
                val p = m.measure(k.copy(minWidth = 0, minHeight = 0))
                layout(p.width, p.height) {
                    val at = cam.over(b, size)
                    p.place((at.x - p.width / 2).toInt(), (at.y - p.height - t.value * 70.dp.toPx()).toInt())
                }
            }
            .graphicsLayer { alpha = 1f - t.value * t.value; scaleX = 1f + 0.25f * (1f - t.value); scaleY = scaleX },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(r.icon.painter(), null, Modifier.size(20.dp))
        BasicText("+$amount", style = Kw.type.title.copy(color = KwColors.OnDark, shadow = KwTextShadow.OnScene))
    }
}

/**
 * Where a find was cleared: a puff of leaves or dust, sparks in the colour of what it gave, and
 * each amount rising with its icon. The icons fly on to the chips from the tap (StorageChip).
 */
@Composable
private fun FindBurst(cam: IsoCam, size: IntSize, c: Cleared?) {
    if (c == null || size.width == 0) return
    val x = c.find.x + 0.5f
    val z = c.find.z + 0.5f
    val got = Res.entries.filter { c.got[it] > 0 }
    if (!kwReducedMotion()) key(c.n) {
        val leafy = c.find.kind == FindKind.Berries || c.find.kind == FindKind.Mushrooms
        BurstAt(c.n * 29 + 1, if (leafy) LeafColors else CheerColors.Dust, if (leafy) BurstStyle.Petals else BurstStyle.Dust, count = 12, reach = 40.dp) {
            cam.screen(x, 0.15f, z, size)
        }
        BurstAt(c.n * 29 + 3, got.firstOrNull()?.let { CheerColors.of(it.fill) } ?: CheerColors.Gold, BurstStyle.Sparks, count = 9, reach = 32.dp) {
            cam.screen(x, 0.4f, z, size)
        }
    }
    val t = remember(c.n) { Animatable(0f) }
    LaunchedEffect(c.n) { t.animateTo(1f, tween(1300, easing = LinearOutSlowInEasing)) }
    if (t.value >= 1f) return
    Column(
        Modifier
            .layout { m, k ->
                val p = m.measure(k.copy(minWidth = 0, minHeight = 0))
                layout(p.width, p.height) {
                    val at = cam.screen(x, 0.6f, z, size)
                    p.place((at.x - p.width / 2).toInt(), (at.y - p.height - t.value * 70.dp.toPx()).toInt())
                }
            }
            .graphicsLayer { alpha = 1f - t.value * t.value; scaleX = 1f + 0.25f * (1f - t.value); scaleY = scaleX },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        for (r in got) Row(verticalAlignment = Alignment.CenterVertically) {
            Image(r.icon.painter(), null, Modifier.size(20.dp))
            BasicText("+${c.got[r]}", style = Kw.type.title.copy(color = KwColors.OnDark, shadow = KwTextShadow.OnScene))
        }
    }
}

/** The greens of a bush or a ring of grass as it is cleared. */
private val LeafColors = listOf(Color(0xFF8ECB6A), Color(0xFF5FA85B), Color(0xFFC7E68A))

/**
 * A puff of dust round each building the builders just finished, and a few gold sparks over it,
 * with a firm haptic. Godot already drops the new model in with a bounce, and GameViewModel.tick
 * plays the chime.
 */
@Composable
private fun BuildPuffs(cam: IsoCam, size: IntSize, s: GameState) {
    val haptics = rememberKwHaptics()
    val reduced = kwReducedMotion()
    val puffs = remember { mutableStateListOf<Pair<Int, Int>>() }
    var sites by remember { mutableStateOf(s.sites) }
    var n by remember { mutableIntStateOf(0) }
    LaunchedEffect(s.sites) {
        val done = sites
            .filter { c -> s.sites.none { it.id == c.id && it.upgrade == c.upgrade } }
            .filter { c -> s.buildings.any { it.id == c.id && it.level == c.level } }
        sites = s.sites
        if (done.isEmpty()) return@LaunchedEffect
        haptics.firm()
        if (!reduced) for (c in done) puffs += c.id to n++
    }
    if (size.width == 0) return
    val shown = puffs.mapNotNull { p -> s.buildings.firstOrNull { it.id == p.first }?.let { p to it } }
    for ((puff, b) in shown) key(puff.second) {
        // The dust reaches about the building's own width on screen.
        val reach = with(LocalDensity.current) {
            (cam.screen(b.x + b.kind.size.toFloat(), 0f, b.cz, size).x - cam.screen(b.x.toFloat(), 0f, b.cz, size).x).toDp() * 0.75f
        }
        BurstAt(puff.second * 17 + 3, CheerColors.Dust, BurstStyle.Dust, count = 12, reach = reach, ms = KwMotion.Burst + KwMotion.Base, onDone = { puffs.remove(puff) }) {
            cam.screen(b.cx, 0.05f, b.cz, size)
        }
        BurstAt(puff.second * 17 + 5, CheerColors.Gold, BurstStyle.Sparks, count = 7, reach = 30.dp) { cam.over(b, size) }
    }
}

/**
 * The moments of the cairns: gold sparks and petals and a firm knock when a quit habit reaches a
 * mark ([Quits.MARKS]), and a few ember sparks and a light tap when an urge is held to the end. They
 * take the place of a notice. The owner confirms and holds urges in sheets that cover the village,
 * so a moment waits while [covered] is true; a mark then calls [onMark] to bring its cairn into view.
 */
@Composable
private fun CairnMoments(cam: IsoCam, size: IntSize, s: GameState, covered: Boolean, onMark: (Cairn) -> Unit) {
    val haptics = rememberKwHaptics()
    val reduced = kwReducedMotion()
    // Habit id and true for a mark or false for an urge held, waiting for the village to show.
    val waiting = remember { mutableStateListOf<Pair<String, Boolean>>() }
    // The same, with a running number for the key, while its burst plays.
    val playing = remember { mutableStateListOf<Triple<String, Boolean, Int>>() }
    val day = Rhythms.day(s, java.time.LocalDate.now(), java.time.LocalTime.now())
    val now = s.habits.filter { it.quit }.associate { it.id to (Quits.stage(it) to Quits.held(it, day)) }
    var seen by remember { mutableStateOf(now) }
    var n by remember { mutableIntStateOf(0) }
    LaunchedEffect(now) {
        val before = seen
        seen = now
        for ((id, v) in now) {
            val was = before[id] ?: continue
            if (v.first > was.first) waiting += id to true
            else if (v.second > was.second) waiting += id to false
        }
    }
    LaunchedEffect(covered, waiting.size) {
        if (covered || waiting.isEmpty()) return@LaunchedEffect
        val due = waiting.toList()
        waiting.clear()
        val mark = due.firstOrNull { it.second }?.let { Cairns.of(s, it.first) }
        if (mark != null) {
            onMark(mark)
            // The camera glides first, so the burst plays where the owner looks.
            delay(KwMotion.Travel.toLong())
            haptics.firm()
        } else haptics.light()
        if (!reduced) for ((id, m) in due) playing += Triple(id, m, n++)
    }
    if (size.width == 0) return
    for (m in playing.toList()) {
        val c = Cairns.of(s, m.first)
        if (c == null) { playing.remove(m); continue }
        key(m.third) {
            if (m.second) {
                BurstAt(m.third * 13 + 7, CheerColors.Gold, BurstStyle.Sparks, count = 10, reach = 44.dp, ms = KwMotion.Burst + KwMotion.Base, onDone = { playing.remove(m) }) {
                    cam.screen(c.cx, 0.6f, c.cz, size)
                }
                BurstAt(m.third * 13 + 9, CheerColors.Gold, BurstStyle.Petals, count = 8, reach = 36.dp) { cam.screen(c.cx, 0.9f, c.cz, size) }
            } else {
                BurstAt(m.third * 13 + 11, CheerColors.Embers, BurstStyle.Sparks, count = 6, reach = 24.dp, onDone = { playing.remove(m) }) {
                    cam.screen(c.cx + 0.33f, 0.3f, c.cz + 0.67f, size)
                }
            }
        }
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
private fun SiteChip(cam: IsoCam, size: IntSize, s: GameState, c: Construction, focusing: Boolean, hidden: Boolean) {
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
            .background(KwColors.Glass)
            .border(1.dp, KwColors.GlassLine, RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            shortTime(Actions.timeLeft(s, c, focusing)) + if (focusing) " ×${Village.FOCUS_BUILD_SPEED}" else "",
            style = Kw.type.label.copy(color = if (focusing) KwColors.CoralDeep else KwColors.Ink),
        )
        Spacer(Modifier.height(3.dp))
        Box(Modifier.width(46.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.Black.copy(alpha = 0.5f))) {
            Box(Modifier.fillMaxWidth(c.progress).height(4.dp).background(KwColors.Coral))
        }
    }
}

/**
 * The habit's name on a statue's plinth, as if cut into its gold plaque: the 3D scene draws no text,
 * so the name sits over the plaque on the plinth's front face.
 */
@Composable
private fun StatuePlaque(cam: IsoCam, size: IntSize, k: Keepsake) {
    val name = k.name ?: return
    if (size.width == 0) return
    val x = k.x ?: return
    val z = k.z ?: return
    BasicText(
        name, maxLines = 1, overflow = TextOverflow.Ellipsis,
        style = Kw.type.caption.copy(color = KwColors.SunDeep, fontSize = 9.sp, lineHeight = 10.sp),
        modifier = Modifier
            .layout { m, c ->
                val p = m.measure(c.copy(minWidth = 0, minHeight = 0, maxWidth = 64.dp.roundToPx()))
                layout(p.width, p.height) {
                    // The plaque's middle: the plinth's front face, a quarter of a tile up.
                    val at = cam.screen(x + 0.5f, 0.27f, z + 0.74f, size)
                    p.place((at.x - p.width / 2).toInt(), (at.y - p.height / 2).toInt())
                }
            }
            .clip(RoundedCornerShape(2.dp))
            .background(KwColors.Sun)
            .padding(horizontal = 3.dp, vertical = 1.dp)
            .semantics { contentDescription = "Statue of $name" },
    )
}

private val GhostOk = 0xFFB8D534.toInt()
private val GhostBad = 0xFFFF7A59.toInt()
private val SelectFrame = 0xFFE8D9B0.toInt()
private val GridLine = 0xFF62A040.toInt()

/**
 * Wall posts at the centres of [posts]' tiles and links to the next post in +x and +z. With [only],
 * just those tiles' posts and links are drawn, the rest of [posts] only joins them.
 */
fun wallPieces(g: SceneBuilder, key: String, posts: Map<Pair<Int, Int>, String>, only: Set<Pair<Int, Int>>? = null) {
    for ((tile, model) in posts) {
        val (x, z) = tile
        val mine = only == null || tile in only
        if (mine) g.model("$key:$x:$z", model, x + 0.5f, 0f, z + 0.5f)
        val east = x + 1 to z
        val south = x to z + 1
        if (east in posts && (mine || east in only.orEmpty())) g.model("$key.x:$x:$z", Models.wallLink(model, alongX = true), x + 1f, 0f, z + 0.5f)
        if (south in posts && (mine || south in only.orEmpty())) g.model("$key.z:$x:$z", Models.wallLink(model, alongX = false), x + 0.5f, 0f, z + 1f)
    }
}

/** Poses an actor [id] at [p], with its walk or idle clip offset by [seed]. */
private fun stroll(poses: Poses, p: Camps.Pose, id: Int, seed: Int, t: Float) {
    // Walk clips are made for 1.3 tiles a second; a stroll is slower, so its steps are too.
    poses.add(
        id, p.x.coerceIn(0.3f, Village.SIZE - 0.3f), 0f, p.z.coerceIn(0.3f, Village.SIZE - 0.3f), Math.toDegrees(p.facing.toDouble()).toFloat(),
        clip = if (p.moving) Poses.WALK else Poses.IDLE,
        time = if (p.moving) p.walked / 1.3f + seed * 0.37f else t + seed * 0.61f,
    )
}
