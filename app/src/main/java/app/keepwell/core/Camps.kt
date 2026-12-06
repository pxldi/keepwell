package app.keepwell.core

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Where the army and peaceful villagers stand in the village. Troops live strictly inside army
 * camps and wander their yards; peaceful villagers stroll between the Hearth, houses, and
 * collectors. Pure and driven by a clock, so every renderer shows the same figure in the same place.
 */
object Camps {
    /** One troop's place at a moment: where it stands, which way it faces, and whether it walks. */
    data class Pose(
        val x: Float,
        val z: Float,
        /** Radians around the vertical, 0 facing +z, as in [Fighter.facing]. */
        val facing: Float,
        val moving: Boolean,
        /** Tiles walked so far, for the walk clip's phase. */
        val walked: Float,
    )

    /** Seconds a troop walks from one spot to the next, then stands. */
    const val WALK = 3.5f
    const val REST = 3.0f

    /** How far from a camp's centre its yard spots lie, in tiles. */
    const val YARD = 0.8f

    /**
     * The camp's fire, which troops gather round. Camps are 3 tiles across; the pavilion stands in
     * the far corner (-x, -z), so the yard and its fire sit towards the camera.
     */
    fun fire(b: Building): Pair<Float, Float> = b.cx + 0.25f to b.cz + 0.25f

    /** The camps in the order troops fill them. */
    fun camps(s: GameState): List<Building> = s.buildings.filter { it.kind == Kind.Camp }.sortedBy { it.id }

    /** The troops in camp, one entry per troop, in a stable order. Empty when no camp stands. */
    fun troops(s: GameState): List<Troop> =
        if (camps(s).isEmpty()) emptyList() else Troop.entries.flatMap { t -> List(Village.ready(s, t)) { t } }

    /** Where troop [i] of [troops] stands at [t] seconds. */
    fun pose(s: GameState, i: Int, t: Float): Pose {
        val camps = camps(s)
        if (camps.isEmpty()) return round(s, i, t)
        val b = camps[i % camps.size]
        val (fx, fz) = fire(b)
        fun spot(k: Long): Pair<Float, Float> {
            // A fixed scatter of angles per troop and leg, so no two troops walk in step.
            val a = Math.floorMod(i * 7919L + k * 104729L, 360L) * (Math.PI.toFloat() / 180f)
            val r = YARD * (0.55f + 0.45f * (Math.floorMod(i * 31L + k * 17L, 10L) / 10f))
            return fx + cos(a) * r to fz + sin(a) * r
        }
        val leg = WALK + REST
        val u = t + i * 1.9f
        val k = (u / leg).toLong()
        val into = u - k * leg
        val (ax, az) = spot(k)
        val (bx, bz) = spot(k + 1)
        val d = hypot(bx - ax, bz - az)
        return if (into < WALK) {
            val f = into / WALK
            Pose(ax + (bx - ax) * f, az + (bz - az) * f, atan2(bx - ax, bz - az), true, k * YARD + d * f)
        } else {
            // Standing, they turn to the fire.
            Pose(bx, bz, atan2(fx - bx, fz - bz), false, k * YARD + d)
        }
    }

    /** Before the first camp: a slow loop round the Hearth, as the village always had. */
    private fun round(s: GameState, i: Int, t: Float): Pose {
        val hall = s.buildings.firstOrNull { it.kind == Kind.Hall }
        val hx = hall?.cx ?: (Village.SIZE / 2f)
        val hz = hall?.cz ?: (Village.SIZE / 2f)
        val r = 2.6f + (i % 4) * 0.9f
        val speed = 0.08f + (i % 3) * 0.025f
        val dir = if (i % 2 == 0) 1 else -1
        val c = (t + i * 2.3f) % 9f
        val walked = ((t + i * 2.3f) / 9f).toInt() * 6f + minOf(c, 6f)
        val a = i * 1.7f + walked * speed * dir
        val x = hx + cos(a) * r
        val z = hz + sin(a) * r * 0.8f
        val nx = hx + cos(a + 0.01f * dir) * r
        val nz = hz + sin(a + 0.01f * dir) * r * 0.8f
        return Pose(x, z, atan2(nx - x, nz - z), c < 6f, walked * speed * r * 0.9f)
    }

    private val VILLAGER_KINDS = setOf(Kind.Hall, Kind.House, Kind.Farm, Kind.Lumber, Kind.Granary, Kind.TimberYard)
    private const val VILLAGER_WALK = 4.2f
    private const val VILLAGER_REST = 2.6f

    /** How many peaceful villagers stroll the village: one for the Hearth and one per house, up to 5. */
    fun villagerCount(s: GameState): Int = (1 + s.buildings.count { it.kind == Kind.House }).coerceAtMost(5)

    /**
     * Where peaceful villager [i] stands at [t] seconds, strolling deterministically between the
     * Hearth, houses, and collectors with calm walk and rest cycles, or looping gently round the
     * Hearth when only the Hearth stands.
     */
    fun villagerPose(s: GameState, i: Int, t: Float): Pose {
        val stops = s.buildings.filter { it.kind in VILLAGER_KINDS }.sortedBy { it.id }
        val leg = VILLAGER_WALK + VILLAGER_REST
        val u = t + i * 2.1f
        val k = (u / leg).toLong()
        val into = u - k * leg
        if (stops.size <= 1) {
            val hall = stops.firstOrNull() ?: s.buildings.firstOrNull { it.kind == Kind.Hall }
            val hx = hall?.cx ?: (Village.SIZE / 2f)
            val hz = hall?.cz ?: (Village.SIZE / 2f)
            val r = 2.4f + (i % 3) * 0.45f
            val dir = if (i % 2 == 0) 1f else -1f
            val stepAngle = 1.05f
            val a0 = i * 1.9f + k * stepAngle * dir
            val a1 = a0 + stepAngle * dir
            val arcLen = stepAngle * r
            return if (into < VILLAGER_WALK) {
                val f = into / VILLAGER_WALK
                val a = a0 + (a1 - a0) * f
                val x = hx + cos(a) * r
                val z = hz + sin(a) * r
                Pose(x, z, atan2(-sin(a) * dir, cos(a) * dir), true, k * arcLen + arcLen * f)
            } else {
                val x = hx + cos(a1) * r
                val z = hz + sin(a1) * r
                Pose(x, z, atan2(hx - x, hz - z), false, (k + 1) * arcLen)
            }
        }
        fun spot(step: Long): Pair<Building, Pair<Float, Float>> {
            val idx = Math.floorMod(i * 3L + step, stops.size.toLong()).toInt()
            val b = stops[idx]
            val a = Math.floorMod(i * 6131L + step * 9973L, 360L) * (Math.PI.toFloat() / 180f)
            val r = b.kind.size * 0.5f + 0.55f
            return b to (b.cx + cos(a) * r to b.cz + sin(a) * r)
        }
        val (_, from) = spot(k)
        val (toBuilding, to) = spot(k + 1)
        val (ax, az) = from
        val (bx, bz) = to
        val d = hypot(bx - ax, bz - az)
        return if (into < VILLAGER_WALK) {
            val f = into / VILLAGER_WALK
            Pose(ax + (bx - ax) * f, az + (bz - az) * f, atan2(bx - ax, bz - az), true, k * 4f + d * f)
        } else {
            Pose(bx, bz, atan2(toBuilding.cx - bx, toBuilding.cz - bz), false, k * 4f + d)
        }
    }

    /** Army space the houses of an old save gave, by house level, before camps held the army. */
    private val OLD_HOUSE_SPACE = listOf(3, 4, 5)

    /**
     * For a save from before camps: houses held the army then. Free camps go up, as many and as high
     * as the Hearth level allows, until the army has at least the room the houses gave it. A camp
     * that finds no free spot is paid out instead, so it can be built later.
     */
    fun grant(start: GameState): GameState {
        var s = start
        val houses = s.buildings.filter { it.kind == Kind.House }
        if (houses.isEmpty() || camps(s).isNotEmpty()) return s
        val had = Village.BASE_SPACE + houses.sumOf { OLD_HOUSE_SPACE[(it.level - 1).coerceIn(0, OLD_HOUSE_SPACE.lastIndex)] }
        val top = Village.maxLevel(s, Kind.Camp)
        val level = houses.maxOf { it.level }.coerceIn(1, top)
        while (Village.space(s) < had && camps(s).size < Village.maxCount(s, Kind.Camp)) {
            val spot = Village.freeSpot(s, Kind.Camp)
            if (spot == null) {
                s = s.copy(store = s.store + Kind.Camp.levels.take(level).fold(Stock()) { a, l -> a + l.cost })
                break
            }
            s = s.copy(buildings = s.buildings + Building(s.nextId, Kind.Camp, level, spot.first, spot.second), nextId = s.nextId + 1)
        }
        // Still short: raise the camps one level at a time, as far as the Hearth allows.
        while (Village.space(s) < had) {
            val low = camps(s).filter { it.level < top }.minByOrNull { it.level } ?: break
            s = s.copy(buildings = s.buildings.map { if (it.id == low.id) it.copy(level = it.level + 1) else it })
        }
        return s
    }
}
