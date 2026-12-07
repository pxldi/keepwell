package app.keepwell.core

import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.absoluteValue
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** A habit's villager at a moment: the building it lives at, how its day stands, and its place there. */
data class Villager(
    val habit: Habit,
    val home: Building,
    val day: HabitDay,
    /** Its place among the villagers of [home], counted in the order their habits were made. */
    val slot: Int,
) {
    /** Kept on [Villagers.LANTERN_DAYS] days or more, so it carries the Hearth's lantern. */
    val lantern: Boolean get() = habit.doneOn.size >= Villagers.LANTERN_DAYS

    /** A woman or a man ([Villagers.woman]); the same for a habit on every day. */
    val woman: Boolean get() = Villagers.woman(habit)
}

/**
 * One villager per habit, so the people in the village are the owner's habits. Each lives at its
 * habit's home building ([Homes.of]). A kept habit's villager works round that building, an open
 * one waits at its door, a missed one sits at the door, and one resting for the week strolls to
 * the Hearth and back. A missed day only shows; nothing is taken away.
 *
 * Pure and driven by a clock, like [Camps], so the same habit stands in the same place on every frame.
 */
object Villagers {
    /** Days kept that give a villager the Hearth's lantern. It counts every day ever kept, so the lantern stays. */
    const val LANTERN_DAYS = 14

    /** What a villager is doing, which picks its clip. */
    enum class Act { Walk, Stand, Sit }

    /** Where a villager stands, which way it faces (radians, 0 facing +z), what it does, and how far it has walked. */
    data class Pose(val x: Float, val z: Float, val facing: Float, val act: Act, val walked: Float = 0f)

    /** How far a villager stands out from its home's door, and apart from the next one there, in tiles. */
    private const val DOOR_OUT = 0.35f
    private const val DOOR_GAP = 0.42f

    /** How far out from its home's faces a working villager goes, in tiles: past the door row. */
    private const val WORK_OUT = 0.95f

    /** Seconds a working villager walks to its next spot, then works there. */
    private const val WORK_WALK = 2.6f
    private const val WORK_STAY = 4.5f

    /** Seconds a resting villager walks between the home and the Hearth, then stands. */
    private const val STROLL_WALK = 5.5f
    private const val STROLL_STAY = 3.0f

    /** How fast a villager on watch turns its head from side to side, in radians a second. */
    private const val WATCH_TURN = 0.35f

    /** Seconds a villager takes to walk out of the door when its habit is kept while the owner looks. */
    const val WALK_OUT = 2.2f

    /**
     * Doors face +z (docs/ART.md), except on these kinds, whose models (tools/art) put the door on
     * the +x face. New art that moves a door only has to change this set.
     */
    private val DOOR_X = setOf(Kind.Scriptorium)

    /** Standing at a door, a villager looks out of it and a little towards the camera. */
    private val OUT_Z = atan2(0.35f, 1f)
    private val OUT_X = atan2(1f, 0.35f)

    /**
     * The villagers of [s] at [now], at most [max] of them. Past [max] the oldest habits keep theirs,
     * so a new habit never takes a villager from an old one. Before the owner's day starts
     * ([Rhythms.starts]) they show the day before as it ended, as the lamps do; a habit that was
     * still open then was missed.
     */
    fun of(s: GameState, now: LocalDateTime, max: Int): List<Villager> {
        val early = now.toLocalTime().isBefore(Rhythms.starts(s))
        val day = if (early) now.toLocalDate().minusDays(1) else now.toLocalDate()
        val at = if (early) LocalTime.MAX else now.toLocalTime()
        val homes = Homes.of(s)
        val byId = s.buildings.associateBy { it.id }
        val count = HashMap<Int, Int>()
        return s.habits.take(max).mapNotNull { h ->
            if (h.quit) {
                // A quit habit's villager keeps to its cairn, and the day stays open until it turns.
                val c = Cairns.of(s, h.id) ?: return@mapNotNull null
                return@mapNotNull Villager(h, Cairns.standIn(c), Homes.day(h, day, at), 0)
            }
            val home = homes[h.id]?.let(byId::get) ?: return@mapNotNull null
            val d = Homes.day(h, day, at).let { if (early && it == HabitDay.Open) HabitDay.Missed else it }
            val slot = count.getOrDefault(home.id, 0)
            count[home.id] = slot + 1
            Villager(h, home, d, slot)
        }
    }

    /**
     * Where [v] is at [t] seconds. [keptAt], when the owner saw the habit kept at that second, makes
     * the villager walk out of the door first instead of appearing at work. A [keptAt] still to
     * come keeps it waiting at the door until then.
     */
    fun pose(s: GameState, v: Villager, t: Float, keptAt: Float? = null): Pose = when (v.day) {
        HabitDay.Open -> door(v).let { (x, z) -> Pose(x, z, out(v.home), Act.Stand) }
        HabitDay.Missed -> door(v).let { (x, z) -> Pose(x, z, out(v.home), Act.Sit) }
        HabitDay.Kept -> if (v.habit.quit) watch(v, t) else {
            val since = keptAt?.let { t - it }
            if (since != null && since < 0f) {
                door(v).let { (x, z) -> Pose(x, z, out(v.home), Act.Stand) }
            } else if (since != null && since in 0f..WALK_OUT) {
                val (ax, az) = door(v)
                val to = work(v, keptAt + WALK_OUT)
                val f = since / WALK_OUT
                Pose(ax + (to.x - ax) * f, az + (to.z - az) * f, atan2(to.x - ax, to.z - az), Act.Walk, hypot(to.x - ax, to.z - az) * f)
            } else work(v, t)
        }
        HabitDay.Rest -> stroll(s, v, t)
    }

    /** The spot in front of [v]'s home's door: the first villager in the middle, the next ones to either side. */
    fun door(v: Villager): Pair<Float, Float> {
        val b = v.home
        val side = if (v.slot % 2 == 1) 1 else -1
        val off = (v.slot + 1) / 2 * DOOR_GAP * side
        return if (b.kind in DOOR_X) b.x + b.kind.size + DOOR_OUT to b.cz + off else b.cx + off to b.z + b.kind.size + DOOR_OUT
    }

    private fun out(b: Building) = if (b.kind in DOOR_X) OUT_X else OUT_Z

    /**
     * Whether [h]'s villager is a woman. It comes from the habit's id alone, so a habit's villager
     * never changes. The hash is multiplied by an odd constant first so that ids differing only in
     * their last character, like "habit-1" and "habit-2", still spread over both.
     */
    fun woman(h: Habit): Boolean = (h.id.hashCode() * -0x61c88647) ushr 31 == 1

    /** A number of [h]'s own, from its id as [Homes.of] picks a yard, so other habits never change it. */
    private fun seed(h: Habit): Int = h.id.hashCode().absoluteValue

    /**
     * Working: walking between spots round the faces of the home the camera sees, and standing at
     * each facing the building. The spots run round the corner in order and the walk goes there and
     * back along them, so no leg crosses the building. They lie further out than the door row, so
     * the workers pass in front of those waiting rather than through them.
     */
    private fun work(v: Villager, t: Float): Pose {
        val b = v.home
        val n = b.kind.size.toFloat()
        val spots = listOf(
            b.x + n + WORK_OUT to b.z + n * 0.3f,
            b.x + n + WORK_OUT to b.z + n * 0.75f,
            b.x + n + WORK_OUT to b.z + n + WORK_OUT,
            b.x + n * 0.75f to b.z + n + WORK_OUT,
            b.x + n * 0.3f to b.z + n + WORK_OUT,
        )
        val seed = seed(v.habit)
        val round = 2L * (spots.size - 1)
        fun spot(k: Long): Pair<Float, Float> {
            val m = Math.floorMod(seed + k, round).toInt()
            val (x, z) = spots[if (m < spots.size) m else round.toInt() - m]
            // A little scatter per leg, so two villagers at one home do not share a spot for long.
            val jx = (Math.floorMod(seed * 31L + k * 17L, 11L) - 5) * 0.04f
            val jz = (Math.floorMod(seed * 7L + k * 13L, 11L) - 5) * 0.04f
            return x + jx to z + jz
        }
        val leg = WORK_WALK + WORK_STAY
        val u = t + (seed % 97) * 0.37f
        val k = (u / leg).toLong()
        val into = u - k * leg
        val (ax, az) = spot(k)
        val (bx, bz) = spot(k + 1)
        val d = hypot(bx - ax, bz - az)
        return if (into < WORK_WALK) {
            val f = into / WORK_WALK
            Pose(ax + (bx - ax) * f, az + (bz - az) * f, atan2(bx - ax, bz - az), Act.Walk, k * 1.5f + d * f)
        } else {
            Pose(bx, bz, atan2(b.cx - bx, b.cz - bz), Act.Stand, k * 1.5f + d)
        }
    }

    /**
     * Standing watch at a kept quit habit's cairn: at its far corner, looking out over the village
     * edge, and turning slowly from side to side.
     */
    private fun watch(v: Villager, t: Float): Pose {
        val b = v.home
        val n = b.kind.size.toFloat()
        val look = sin((t + seed(v.habit) % 31) * WATCH_TURN) * 0.6f
        return Pose(b.x + n + 0.3f, b.z + n * 0.35f, atan2(1f, 0.15f) + look, Act.Stand)
    }

    /** Resting for the week: a slow walk from the home's door to the Hearth and back, with a stop at each end. */
    private fun stroll(s: GameState, v: Villager, t: Float): Pose {
        val hall = s.buildings.firstOrNull { it.kind == Kind.Hall }
        val seed = seed(v.habit)
        val home = door(v)
        val far = if (hall == null || hall.id == v.home.id) {
            // Living at the Hearth, it walks along the front of the ring instead.
            val side = if (seed % 2 == 0) 1.6f else -1.6f
            home.first + side to home.second + 0.5f
        } else {
            val a = (seed % 360) * (Math.PI.toFloat() / 180f)
            hall.cx + cos(a) * 0.6f to hall.z + hall.kind.size + 0.6f + sin(a) * 0.3f
        }
        val leg = STROLL_WALK + STROLL_STAY
        val u = t + (seed % 89) * 0.53f
        val k = (u / leg).toLong()
        val into = u - k * leg
        val (ax, az) = if (k % 2 == 0L) home else far
        val (bx, bz) = if (k % 2 == 0L) far else home
        val d = hypot(bx - ax, bz - az)
        return if (into < STROLL_WALK) {
            val f = into / STROLL_WALK
            Pose(ax + (bx - ax) * f, az + (bz - az) * f, atan2(bx - ax, bz - az), Act.Walk, k * d + d * f)
        } else {
            Pose(bx, bz, OUT_Z, Act.Stand, (k + 1) * d)
        }
    }
}
