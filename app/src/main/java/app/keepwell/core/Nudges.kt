@file:UseSerializers(DaySerializer::class)

package app.keepwell.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate
import java.time.LocalTime

/** The day raiders last gathered at the fog edge, and whether the owner drove them off. */
@Serializable
data class Nudge(val day: LocalDate? = null, val held: Boolean = false)

/**
 * A nudge that pushes but never punishes. If nothing is done by noon, raiders gather at the fog
 * edge. They take nothing: the owner chooses whether to fight them, and if nobody does they leave at
 * midnight. Holding them pays a little iron. An owner with no habits, or still on the first-run tour,
 * is never nudged.
 */
object Nudges {
    val NOON: LocalTime = LocalTime.NOON

    /**
     * Records that raiders gathered when it is [at] or past noon on [day] and the day is not kept yet.
     * The app calls it before any action, so a first action after noon still finds them there.
     */
    fun observe(s: GameState, day: LocalDate, at: LocalTime): GameState = when {
        // The first-run tour is no time for raiders.
        s.habits.isEmpty() || Onboarding.active(s) || at.isBefore(NOON) || day in s.activeDays || s.nudge.day == day -> s
        else -> s.copy(nudge = Nudge(day))
    }

    /** True while raiders stand at the fog edge on [day]: they gathered today and nobody drove them off. */
    fun waiting(s: GameState, day: LocalDate): Boolean = s.nudge.day == day && !s.nudge.held

    /** One wave, smaller than a defence's, sized by the Hearth level. */
    fun wave(level: Int): List<Wave> = listOf(
        Wave(
            1f,
            when (level) {
                1 -> List(3) { UnitKind.Wolf } + List(2) { UnitKind.Bandit }
                2 -> List(3) { UnitKind.Wolf } + List(2) { UnitKind.Bandit } + List(2) { UnitKind.Bowman }
                else -> List(2) { UnitKind.Guard } + List(3) { UnitKind.Bandit } + List(2) { UnitKind.Bowman }
            },
        ),
    )

    /** The scout report on the raiders at the edge, as the village screen shows it with them. */
    fun scoutLine(s: GameState): String = Campaign.scoutLine(wave(Village.hearth(s)))

    /** The most iron holding them can pay at a Hearth level: 2, 3 or 4, never more than a defence. Provisional. */
    fun most(level: Int) = 1 + level

    /**
     * What holding them pays: iron in proportion to the share of buildings left standing, so a
     * defence built well pays more. At least 1 iron once the Hearth stands.
     */
    fun reward(level: Int, standing: Float) = Stock(iron = maxOf(1, Math.round(most(level) * standing.coerceIn(0f, 1f))))

    /** The fight with the raiders at the edge, the village's buildings and ready troops against them. */
    fun battle(s: GameState, seed: Long): Battle {
        val level = Village.hearth(s)
        return Battle(
            Campaign.villageSites(s), Campaign.villagePosts(s) + NightWatch.posts(s), waves = wave(level), seed = seed,
            field = Village.SIZE, ring = Village.openStart(level), toughness = Goals.toughness(s),
        )
    }

    /**
     * After the fight: held, they are gone and pay by [standing], the share of buildings still up;
     * lost, they stay till midnight and nothing is taken.
     */
    fun settle(before: GameState, day: LocalDate, held: Boolean, standing: Float = 1f): GameState {
        if (!waiting(before, day)) return before
        // The night watch's wisp fights once, whichever fight comes first.
        val s = NightWatch.spend(before)
        if (!held) return s
        return s.copy(nudge = s.nudge.copy(held = true), store = s.store + reward(Village.hearth(s), standing))
    }

    /** The raiders standing just inside the fog edge, on the far side, facing the village. */
    fun props(s: GameState, day: LocalDate): List<Prop> {
        if (!waiting(s, day)) return emptyList()
        val level = Village.hearth(s)
        val edge = Village.openStart(level) + 0.7f
        val mid = Village.SIZE / 2f
        return wave(level).single().units.mapIndexed { i, k ->
            Prop(Models.unit(k), mid + (i - 3) * 0.9f + (i % 2) * 0.3f, edge + (i % 2) * 0.5f, turn = 0f)
        }
    }

    fun models(): List<String> = (1..3).flatMap { wave(it).single().units }.distinct().map { Models.unit(it) }
}
