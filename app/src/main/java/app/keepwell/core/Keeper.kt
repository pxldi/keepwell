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

    val MODEL = "keeper"

    fun level(s: GameState): Int = 1 + s.steady.days / DAYS_PER_LEVEL

    /** Steady days still needed for the next level. */
    fun toNext(s: GameState): Int = DAYS_PER_LEVEL - s.steady.days % DAYS_PER_LEVEL

    /** True when the Keeper fights for [s]. */
    fun awake(s: GameState): Boolean = Village.hearth(s) >= HEARTH

    /** The level he fights at in [s], or 0 while he sleeps. */
    fun fighting(s: GameState): Int = if (awake(s)) level(s) else 0

    /** True when [day] is steady in [s]: every daily habit kept, and at least one habit. */
    fun steady(s: GameState, day: LocalDate): Boolean =
        s.habits.any { day in it.doneOn } && s.habits.filter { it.schedule == Schedule.Daily }.all { day in it.doneOn }

    /** After a habit was kept on [day]: the day counts once it is steady. */
    fun kept(s: GameState, day: LocalDate): GameState =
        if (s.steady.last == day || !steady(s, day)) s else s.copy(steady = Steady(s.steady.days + 1, day))

    /** How much stronger than level 1 he is at [level]. */
    fun mult(level: Int): Float = 1f + GROWTH * (level - 1).coerceAtLeast(0)

    /** The Keeper by the Hearth in a defence, when he is awake. */
    fun posts(s: GameState): List<Post> {
        val lvl = fighting(s)
        if (lvl == 0) return emptyList()
        val hall = s.buildings.firstOrNull { it.kind == Kind.Hall } ?: return emptyList()
        return listOf(Post(UnitKind.Keeper, hall.cx - hall.kind.size / 2f - 0.8f, hall.cz, lvl))
    }
}
