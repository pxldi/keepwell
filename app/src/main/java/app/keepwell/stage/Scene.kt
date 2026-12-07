package app.keepwell.stage

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * One thing in a scene, keyed so Godot keeps it between scenes and only moves or swaps it. Either
 * a model [m] by its asset name, or an unlit box of size [b] in colour [c]. [r] and [rx] turn it
 * about y and x in degrees, [d] drops it in with a bounce when it first shows or its model
 * changes, and [f] lights the Hearth's fire of that level on it. A [bare] model leaves its ground
 * patch out, as a building standing on the campaign land does.
 */
@Serializable
data class Item(
    val k: String,
    val p: List<Float>,
    val m: String? = null,
    val b: List<Float>? = null,
    val c: String? = null,
    val r: Float = 0f,
    val rx: Float = 0f,
    val s: List<Float>? = null,
    val d: Boolean = false,
    val f: Int = 0,
    val bare: Boolean = false,
)

/** A model the app poses every frame, by id (see [Poses]). */
@Serializable
data class Actor(val i: Int, val m: String)

/** The woods round an open square [open] tiles across, centred on a plot [size] tiles across (godot/forest.gd). */
@Serializable
data class Forest(val open: Int, val size: Int)

/**
 * The light over a scene ([app.keepwell.core.SunLight]): [sun] runs from 0 at night to 1 by day,
 * [warm] from 0 to 1 for the low sun of dawn and the golden hour, and [arc] is the sun's way across
 * the sky, 0 at rising and 1 at setting. [weather] is a [app.keepwell.core.Weather] name in lower
 * case, or null for none. [phase] is the [app.keepwell.core.DayPhase] by name, for the logs.
 */
@Serializable
data class Daylight(
    val sun: Float = 1f,
    val weather: String? = null,
    val warm: Float = 0f,
    val arc: Float = 0.5f,
    val phase: String? = null,
)

/** How the villager that is actor [i] is dressed: [lantern] shows the Hearth's lantern it carries (godot/villagers.gd). */
@Serializable
data class VillagerLook(val i: Int, val lantern: Boolean = false)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class Scene(
    val items: List<Item> = emptyList(),
    val actors: List<Actor> = emptyList(),
    val forest: Forest? = null,
    /** The ground gradient behind the scene (ui/Pane.kt): inner, middle and outer colour and radius in pixels. */
    @EncodeDefault val bg: List<String> = listOf("#1d4a3b", "#0e2b23", "#081a15", "1500"),
    /** On a campaign map, the places whose cloud is gone (godot/main.gd _clear). */
    val clear: List<String>? = null,
    /** On a battle field, the palette of its ground ([app.keepwell.core.Terrain.key]). Without one the field is a meadow. */
    val ground: String? = null,
    /** Frames a second to draw at. Without one Godot draws 30 and drops to 20 while nothing moves (godot/main.gd _pace). */
    val fps: Int? = null,
    /** Models Godot loads in the background without showing them, so a scene that adds one later does not wait for it. */
    val preload: List<String>? = null,
    /** The lamp of each building some habit lives at, by item key: "lit", "waiting" or "dark" (godot/lamps.gd). */
    val lamps: Map<String, String>? = null,
    /** The light of the time of day and the weather (godot/daylight.gd). Without it the village keeps its fixed daylight. */
    val daylight: Daylight? = null,
    /** How each habit's villager is dressed, by actor id (godot/villagers.gd). */
    val villagers: List<VillagerLook>? = null,
    /** A battle: buildings that fall come down into rubble and the towers aim and shoot (godot/battle.gd). */
    val battle: Boolean? = null,
) {
    fun json(): String = format.encodeToString(serializer(), this)

    companion object {
        /** A battle's rate: the troops and the hits move fast, and a fight lasts minutes. */
        const val BATTLE_FPS = 60
        private val format = Json { explicitNulls = false; encodeDefaults = false }
    }
}

/** Builds a [Scene]'s items. */
class SceneBuilder {
    val items = ArrayList<Item>()

    fun model(key: String, name: String, x: Float, y: Float, z: Float, rotY: Float = 0f, scaleY: Float = 1f, drop: Boolean = false, fire: Int = 0) {
        items += Item(key, listOf(x, y, z), m = name, r = rotY, s = if (scaleY == 1f) null else listOf(1f, scaleY, 1f), d = drop, f = fire)
    }

    fun box(key: String, sx: Float, sy: Float, sz: Float, x: Float, y: Float, z: Float, colour: Int) {
        items += Item(key, listOf(x, y, z), b = listOf(sx, sy, sz), c = hex(colour))
    }

    /** A flat frame of four thin bars round a footprint of [size] tiles at ([x], [z]). */
    fun footprint(key: String, x: Int, z: Int, size: Int, colour: Int) {
        val w = 0.12f
        val y = 0.03f
        val s = size.toFloat()
        box("$key.n", s, 0.04f, w, x + s / 2, y, z + w / 2, colour)
        box("$key.s", s, 0.04f, w, x + s / 2, y, z + s - w / 2, colour)
        box("$key.w", w, 0.04f, s, x + w / 2, y, z + s / 2, colour)
        box("$key.e", w, 0.04f, s, x + s - w / 2, y, z + s / 2, colour)
    }

    private fun hex(argb: Int) = "#%06x".format(argb and 0xFFFFFF)
}

/**
 * The poses of a scene's actors for one frame, nine floats each: id, x, y, z, yaw and tilt in
 * degrees, visible (1 or 0), clip ([IDLE], [WALK], [ATTACK], [SIT] or [NONE]) and the clip's time. An
 * attack's time is a fraction of its clip, so the swing lands on the tick the blow is dealt; the
 * others are seconds and loop.
 */
class Poses {
    private var data = FloatArray(16 * STRIDE)
    private var n = 0

    fun clear() { n = 0 }

    fun add(id: Int, x: Float, y: Float, z: Float, yaw: Float, tilt: Float = 0f, visible: Boolean = true, clip: Int = NONE, time: Float = 0f) {
        if ((n + 1) * STRIDE > data.size) data = data.copyOf(data.size * 2)
        val o = n * STRIDE
        data[o] = id.toFloat(); data[o + 1] = x; data[o + 2] = y; data[o + 3] = z; data[o + 4] = yaw
        data[o + 5] = tilt; data[o + 6] = if (visible) 1f else 0f; data[o + 7] = clip.toFloat(); data[o + 8] = time
        n++
    }

    fun toArray(): FloatArray = data.copyOf(n * STRIDE)

    companion object {
        const val STRIDE = 9
        const val NONE = -1
        const val IDLE = 0
        const val WALK = 1
        const val ATTACK = 2

        /** Sitting on the ground, as a villager does at the door of a missed habit. A model without the clip idles. */
        const val SIT = 3
    }
}
