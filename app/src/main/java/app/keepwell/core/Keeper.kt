@file:UseSerializers(DaySerializer::class)

package app.keepwell.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate

/** Steady days counted for the Keeper, and the last one, so a day counts once. */
@Serializable
data class Steady(val days: Int = 0, val last: LocalDate? = null)

/**
 * The Keeper (roadmap C1): a hero whose level comes from consistency, not from resources. A steady
 * day is one on which every daily habit was kept, and at least one habit; weekly habits never break
 * a day. Every [DAYS_PER_LEVEL] steady days add a level, with no top, and a missed day takes nothing
 * away. From [HEARTH] on, the Keeper joins every attack with the first troop sent in and stands by
 * the Hearth in every defence, rallying the troops round him.
 */
object Keeper {
    const val DAYS_PER_LEVEL = 7

    /** The Keeper wakes at Kindling. */
    const val HEARTH = 2

    /** Health and damage grow by this share of the base for every level above the first. */
    const val GROWTH = 0.08f

    /** Iron costs to temper the Keeper's gear, ranks 1 through 5. */
    val GEAR_COSTS = listOf(25, 45, 70, 100, 140)

    /** Health and damage grow by this share per rank of tempered iron gear. */
    const val GEAR_STEP = 0.10f

    val MODEL = "keeper"

    fun level(s: GameState): Int = 1 + s.steady.days / DAYS_PER_LEVEL

    /** Steady days still needed for the next level. */
    fun toNext(s: GameState): Int = DAYS_PER_LEVEL - s.steady.days % DAYS_PER_LEVEL

    /** True when the Keeper fights for [s]. */
    fun awake(s: GameState): Boolean = Village.hearth(s) >= HEARTH

    /** Highest iron gear rank allowed by the village's Hearth level. */
    fun maxGear(s: GameState): Int = (Village.hearth(s) - 1).coerceIn(0, GEAR_COSTS.size)

    /** Iron cost for the next gear rank, or null when at the highest rank. */
    fun nextGearCost(s: GameState): Stock? =
        if (s.keeperGear in GEAR_COSTS.indices) Stock(iron = GEAR_COSTS[s.keeperGear]) else null

    /** Why the Keeper's gear cannot be tempered now, or null when it can. */
    fun blockedTemper(s: GameState): String? {
        if (!awake(s)) return "The Keeper joins at Kindling"
        if (Village.level(s, Kind.Forge) == 0) return "Build a forge first"
        val cost = nextGearCost(s) ?: return "Keeper gear is at its highest rank"
        if (s.keeperGear >= maxGear(s)) return "Upgrade the Hearth first"
        Storage.tooBig(s, cost)?.let { return it }
        if (!s.store.covers(cost)) return "Needs ${cost.iron - s.store.iron} more iron"
        return null
    }

    /** Pays iron to raise the Keeper's gear rank by one, or null when blocked. */
    fun temper(s: GameState): GameState? {
        if (blockedTemper(s) != null) return null
        val cost = nextGearCost(s) ?: return null
        return s.copy(store = s.store - cost, keeperGear = s.keeperGear + 1)
    }

    /** The level he fights at in [s], or 0 while he sleeps. */
    fun fighting(s: GameState): Int = if (awake(s)) level(s) else 0

    /** True when [day] is steady in [s]: every daily habit kept, and at least one habit. */
    fun steady(s: GameState, day: LocalDate): Boolean =
        s.habits.any { day in it.doneOn } && s.habits.filter { it.schedule == Schedule.Daily }.all { day in it.doneOn }

    /** After a habit was kept on [day]: the day counts once it is steady. */
    fun kept(s: GameState, day: LocalDate): GameState =
        if (s.steady.last == day || !steady(s, day)) s else s.copy(steady = Steady(s.steady.days + 1, day))

    /** Health and damage multiplier from iron gear [gear]. */
    fun gearMult(gear: Int): Float = 1f + gear.coerceAtLeast(0) * GEAR_STEP

    /** How much stronger than level 1 he is at [level] and iron gear [gear]. */
    fun mult(level: Int, gear: Int = 0): Float =
        (1f + GROWTH * (level - 1).coerceAtLeast(0)) * gearMult(gear)

    /** The Keeper by the Hearth in a defence, when he is awake. */
    fun posts(s: GameState): List<Post> {
        val lvl = fighting(s)
        if (lvl == 0) return emptyList()
        val hall = s.buildings.firstOrNull { it.kind == Kind.Hall } ?: return emptyList()
        return listOf(Post(UnitKind.Keeper, hall.cx - hall.kind.size / 2f - 0.8f, hall.cz, lvl, boost = gearMult(s.keeperGear)))
    }
}
