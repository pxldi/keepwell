package app.keepwell.core

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs

/**
 * The steps of the first-run tour, in order. The names are part of the save format: never rename
 * them. A save from before the tour has no step and loads as [Done], so it never shows the tour.
 * [Save.decode] maps the names of removed steps to the step that took their place.
 */
@Serializable
enum class Tour(val title: String) {
    Welcome("Welcome"),
    Habit("First habit"),
    Keep("First keep"),
    /** A tower, paid with the deed the keep gave. */
    Build("First build"),
    Defend("First defence"),
    /** The opt-in to the local sky ([LocalSky]); it waits for "Yes" or "Not now" and can sit anywhere in the tour. */
    Sky("Your sky"),
    Farewell("Well kept"),
    Done("");

    /** The step's place in the tour, from 1, as the coach marks count it. */
    val number: Int get() = ordinal + 1

    companion object {
        /** The steps the player sees; [Done] is not one of them. */
        val STEPS = entries.filter { it != Done }

        /** Steps older versions saved, by the step that now stands in their place. */
        val RENAMED = mapOf("Fight" to Build.name)
    }
}

/** A habit the welcome screen offers to start with. [goal] is preset in the editor and can be changed there. */
data class Starter(val name: String, val goal: Goal)

/** Where the keep step stands: the habit can be kept now, its window is shut, or it was kept and brought in [Kept.amount]. */
sealed interface KeepStage {
    data class Open(val habit: Habit) : KeepStage
    data class Shut(val habit: Habit, val opens: LocalTime, val closed: Boolean) : KeepStage
    data class Kept(val habit: Habit, val amount: Stock) : KeepStage
}

/**
 * The first-run tour teaches the habit loop: welcome, a first habit, keeping it and seeing its
 * villager and lamp in the village, spending the deed it gave on a tower, a first defence, the
 * local sky's opt-in, and a farewell at the habit's home. The step is saved, so a restart resumes
 * it. A step ends by what the player did in the game, so the tour reads the state after each
 * action; only the keep step, the sky and the farewell wait for a tap.
 *
 * The tour has no Skip, so no step may wait for something the village cannot do: a build step
 * with no deed or gold left for a tower moves on without one, past the defence.
 *
 * Rule changes the tour needs, all only while it runs:
 * - Its tower is built in [QUICK_MS] instead of 15 minutes, and troops train in [Training.QUICK_MS] each.
 * - Its defence is a small fixed wave ([defence]) that pays nothing and takes nothing: the ladder,
 *   the day's paid defence and the night watch's wisp are left for the real one.
 */
object Onboarding {
    val STARTERS = listOf(
        Starter("Wake up", Goal.Sleep),
        Starter("Walk", Goal.Exercise),
        Starter("Cook", Goal.Other),
        Starter("Read", Goal.Study),
        Starter("Stretch", Goal.Exercise),
    )

    /** The building the tour has the player build: the first defence waits for it ([Defence.blocked]). */
    val BUILD = Kind.Tower

    /** How long the tour's tower takes to build, in milliseconds of real time. */
    const val QUICK_MS = 10_000L

    /**
     * The tour's raiders: three fog wolves, one at a time, at half strength. One tower anywhere
     * in the open ground drives them off before they reach the Hearth (OnboardingTest).
     */
    val WAVES = listOf(
        Wave(1f, listOf(UnitKind.Wolf)),
        Wave(7f, listOf(UnitKind.Wolf)),
        Wave(13f, listOf(UnitKind.Wolf)),
    )

    /** How strong the tour's raiders are against a level-1 wolf. */
    const val STRENGTH = 0.5f

    /** A new game: the usual village with the tour at its first step. */
    fun start(): GameState = Start.village().copy(tour = Tour.Welcome)

    fun active(s: GameState): Boolean = s.tour != Tour.Done

    /** A tower stands, so the defence can be fought. */
    fun towered(s: GameState): Boolean = Defence.blocked(s) == null

    /**
     * No tower stands or is under way, and none can be started today: no deed is left or the
     * store is short. Busy builders finish, so they do not count.
     */
    fun noTower(s: GameState): Boolean =
        !towered(s) && s.sites.none { it.kind in Defence.SHOOTERS } &&
            (Deeds.blocked(s) != null || !s.store.covers(BUILD.levels[0].cost) || Village.count(s, BUILD) >= Village.maxCount(s, BUILD))

    /**
     * Moves the tour on for every step whose goal [s] already meets: a habit made, a tower
     * standing. A keep step with no habit to keep is passed over, and so are the build and the
     * defence when no tower can be had.
     */
    fun advance(s: GameState): GameState {
        var t = s.tour
        while (true) {
            val next = when (t) {
                Tour.Habit -> if (s.habits.isNotEmpty()) Tour.Keep else t
                Tour.Keep -> if (s.habits.isEmpty()) Tour.Build else t
                Tour.Build -> when {
                    towered(s) -> Tour.Defend
                    noTower(s) -> Tour.Sky
                    else -> t
                }
                Tour.Defend -> if (!towered(s)) Tour.Sky else t
                else -> t
            }
            if (next == t) break
            t = next
        }
        return if (t == s.tour) s else s.copy(tour = t)
    }

    /** The player tapped Next: on to the following step, past any whose goal is already met. */
    fun next(s: GameState): GameState {
        if (s.tour == Tour.Done) return s
        val following = Tour.entries[s.tour.ordinal + 1]
        return if (following == Tour.Done) end(s) else advance(s.copy(tour = following))
    }

    /** The tour is over. */
    fun end(s: GameState): GameState = if (s.tour == Tour.Done) s else s.copy(tour = Tour.Done)

    /** The tour's tower goes up in [QUICK_MS]. */
    fun quick(s: GameState): GameState {
        if (!active(s)) return s
        return s.copy(sites = s.sites.map {
            if (it.kind == BUILD && !it.upgrade && it.left > QUICK_MS) it.copy(left = QUICK_MS, length = QUICK_MS) else it
        })
    }

    /** The habit the keep step is about: the first one made. */
    fun keep(s: GameState, day: LocalDate, at: LocalTime): KeepStage? {
        val h = s.habits.firstOrNull() ?: return null
        if (day in h.doneOn) {
            // The tour's keep is the game's first action, so it also made the first kept day and brought in its embers.
            val first = if (s.activeDays == setOf(day)) Stock(embers = Rules.DAY_EMBERS) else Stock()
            return KeepStage.Kept(h, Rules.harvestShare(s, h.copy(doneOn = h.doneOn - day), day) + first)
        }
        val w = h.window
        if (w != null && !w.contains(at)) return KeepStage.Shut(h, w.opens, closed = at.isAfter(w.closes))
        return KeepStage.Open(h)
    }

    /** The building the first habit lives at ([Homes.of]), which the keep and the farewell show. */
    fun home(s: GameState): Building? {
        val h = s.habits.firstOrNull() ?: return null
        val id = Homes.of(s)[h.id] ?: return null
        return s.buildings.firstOrNull { it.id == id }
    }

    /**
     * The tour's defence: the village's own buildings against [WAVES], out of the fog on the side
     * nearest its tower and level with it, so the tower meets the raiders wherever the player put it.
     */
    fun defence(s: GameState, seed: Long): Battle {
        val tower = s.buildings.filter { it.kind in Defence.SHOOTERS }.minByOrNull { it.id }
        val mid = Village.SIZE / 2f
        val dx = (tower?.cx ?: mid) - mid
        val dz = (tower?.cz ?: mid) - mid
        val eastWest = abs(dx) >= abs(dz)
        val edge = if (eastWest) (if (dx < 0) 0 else 1) else (if (dz < 0) 2 else 3)
        return Battle(
            Campaign.villageSites(s), emptyList(), waves = WAVES, seed = seed, field = Village.SIZE,
            ring = Village.openStart(Village.hearth(s)), edges = listOf(edge), strength = STRENGTH,
            along = (if (eastWest) tower?.cz else tower?.cx) ?: mid,
        )
    }

    /**
     * After the tour's defence: a held one moves the tour on and marks the defence hint seen, since
     * the tour just taught it. A lost or stopped one waits for another try.
     */
    fun defended(s: GameState, held: Boolean): GameState =
        if (s.tour != Tour.Defend || !held) s else next(Hints.seen(s, Hint.Defence))

    /**
     * The tour's defence [b] fought on [day]. A held one is also the day's first defence, so it pays
     * as any other does; otherwise the Battle tile would still ask for a defence the player just won.
     * A lost or stopped one takes nothing.
     */
    fun defended(s: GameState, day: LocalDate, b: Battle): GameState {
        val held = b.holding && !b.retreated
        if (s.tour != Tour.Defend || !held) return s
        return defended(Actions.settleDefence(s, day, b), held = true)
    }
}
