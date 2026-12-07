package app.keepwell.core

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalTime

/**
 * The steps of the first-run tour, in order. The names are part of the save format: never rename
 * them. A save from before the tour has no step and loads as [Done], so it never shows the tour.
 */
@Serializable
enum class Tour(val title: String) {
    Welcome("Welcome"),
    Habit("First habit"),
    Keep("First keep"),
    /** The opt-in to the local sky ([LocalSky]); it waits for "Yes" or "Not now" and can sit anywhere in the tour. */
    Sky("Your sky"),
    Build("First build"),
    Fight("First fight"),
    Farewell("Well kept"),
    Done("");

    /** The step's place in the tour, from 1, as the coach marks count it. */
    val number: Int get() = ordinal + 1

    companion object {
        /** The steps the player sees; [Done] is not one of them. */
        val STEPS = entries.filter { it != Done }
    }
}

/** A habit the welcome screen offers to start with. [goal] is preset in the editor and can be changed there. */
data class Starter(val name: String, val goal: Goal)

/** Where the keep step stands: the habit can be kept now, its window is shut, or it was kept. */
sealed interface KeepStage {
    data class Open(val habit: Habit) : KeepStage
    data class Shut(val habit: Habit, val opens: LocalTime, val closed: Boolean) : KeepStage
    data class Kept(val habit: Habit, val amount: Stock) : KeepStage
}

/** Where the fight step stands: an army camp or workshop to build first, troops to train, or the attack. */
sealed interface FightStage {
    data object Camp : FightStage
    data object Workshop : FightStage
    data class Train(val more: Int) : FightStage

    /** Enough troops are queued; [queued] of them are still training ([Training.QUICK_MS] each). */
    data class Waiting(val queued: Int) : FightStage
    data object Attack : FightStage
}

/**
 * The first-run tour: welcome, a first habit, keeping it, the local sky's opt-in, building the
 * army camp and workshop, and a first fight. The step is saved, so a restart resumes it. A step
 * ends by what the player did in the game, so the tour reads the state after each action; only the
 * keep step, the sky and the farewell wait for a tap.
 *
 * Rule changes the tour needs, all only while it runs:
 * - Its first army camp and workshop are built in [QUICK_MS] instead of 10 minutes, and its troops
 *   train in [Training.QUICK_MS] each.
 * - Raiders do not gather at noon ([Nudges.observe]).
 */
object Onboarding {
    val STARTERS = listOf(
        Starter("Wake up", Goal.Sleep),
        Starter("Walk", Goal.Exercise),
        Starter("Cook", Goal.Other),
        Starter("Read", Goal.Study),
        Starter("Stretch", Goal.Exercise),
    )

    /** The workshop, kept for callers that reference it directly; see [nextBuild] for the full build step. */
    val BUILD = Kind.Barracks

    /** How long the tour's first army camp and workshop take to build, in milliseconds of real time. */
    const val QUICK_MS = 10_000L

    /** The place the tour attacks. */
    const val TARGET = "den"

    /** The clay brutes the tour's fight wants; [BattleTest] shows four take the den. */
    const val ARMY = 4

    /** A fresh village starts with no loose troops before an army camp stands. */
    const val START_ARMY = 0

    /** A new game: the usual village with the tour at its first step. */
    fun start(): GameState = Start.village().copy(tour = Tour.Welcome)

    fun active(s: GameState): Boolean = s.tour != Tour.Done

    /** The next building the tour wants placed: an army camp first, then a workshop, or null once both exist or are under way. */
    fun nextBuild(s: GameState): Kind? = when {
        Village.count(s, Kind.Camp) == 0 -> Kind.Camp
        Village.count(s, Kind.Barracks) == 0 -> Kind.Barracks
        else -> null
    }

    /**
     * Moves the tour on for every step whose goal [s] already meets: a habit made, both an army
     * camp and a workshop standing, the den taken. A keep step with no habit to keep is passed over.
     */
    fun advance(s: GameState): GameState {
        var t = s.tour
        while (true) {
            val next = when (t) {
                Tour.Habit -> if (s.habits.isNotEmpty()) Tour.Keep else t
                Tour.Keep -> if (s.habits.isEmpty()) Tour.Build else t
                Tour.Build -> if (Village.level(s, Kind.Camp) >= 1 && Village.level(s, Kind.Barracks) >= 1) Tour.Fight else t
                Tour.Fight -> if (TARGET in s.taken) Tour.Farewell else t
                else -> t
            }
            if (next == t) break
            t = next
        }
        return if (t == s.tour) s else s.copy(tour = t)
    }

    /** The player tapped Next or Skip: on to the following step, past any whose goal is already met. */
    fun next(s: GameState): GameState {
        if (s.tour == Tour.Done) return s
        val following = Tour.entries[s.tour.ordinal + 1]
        return if (following == Tour.Done) end(s) else advance(s.copy(tour = following))
    }

    /** The tour is over, finished or left. */
    fun end(s: GameState): GameState = if (s.tour == Tour.Done) s else s.copy(tour = Tour.Done)

    /** Skips the rest of the tour without adding free troops. */
    fun skip(s: GameState): GameState = end(s)

    /** The tour's army camp and workshop go up in [QUICK_MS]. */
    fun quick(s: GameState): GameState {
        if (!active(s)) return s
        return s.copy(sites = s.sites.map {
            if ((it.kind == Kind.Camp || it.kind == Kind.Barracks) && !it.upgrade && it.left > QUICK_MS) {
                it.copy(left = QUICK_MS, length = QUICK_MS)
            } else {
                it
            }
        })
    }

    /** The habit the keep step is about: the first one made. */
    fun keep(s: GameState, day: LocalDate, at: LocalTime): KeepStage? {
        val h = s.habits.firstOrNull() ?: return null
        if (day in h.doneOn) return KeepStage.Kept(h, Rules.harvestShare(s, h.copy(doneOn = h.doneOn - day), day))
        val w = h.window
        if (w != null && !w.contains(at)) return KeepStage.Shut(h, w.opens, closed = at.isAfter(w.closes))
        return KeepStage.Open(h)
    }

    fun fight(s: GameState): FightStage {
        val ready = Troop.entries.sumOf { Village.ready(s, it) }
        val queued = Training.queue(s, Kind.Barracks).troops.size
        val room = Village.space(s) - Village.used(s) - Training.queuedSpace(s)
        val canTrain = Actions.blockedTrain(s, Troop.Warden) == null
        return when {
            ready >= ARMY || (room <= 0 && queued == 0) -> FightStage.Attack
            Village.level(s, Kind.Camp) == 0 -> FightStage.Camp
            Village.level(s, Kind.Barracks) == 0 -> if (ready > 0) FightStage.Attack else FightStage.Workshop
            ready + queued >= ARMY || (room <= 0 && queued > 0) -> FightStage.Waiting(queued)
            !canTrain && queued > 0 -> FightStage.Waiting(queued)
            !canTrain && ready > 0 -> FightStage.Attack
            else -> FightStage.Train(minOf(ARMY - ready - queued, room))
        }
    }
}
