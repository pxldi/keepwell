package app.keepwell.core

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalTime

/**
 * The steps of the first-run tour, in order. The names are part of the save format: never rename
 * them. A save from before the tour has no step and loads as [Done], so it never shows the tour.
 * [Save.decode] maps the names of removed steps to the step that took their place.
 */
@Serializable
enum class Tour(val title: String) {
    /** The welcome, where the first habits are picked. */
    Welcome("Welcome"),
    /** Only for an owner who writes the first habit instead of picking one. */
    Habit("First habit"),
    Keep("First keep"),
    /** The gift the very first keep brought, and the animal in it ([GiftRules]). */
    Gift("First gift"),
    /** A tower, paid with the deed the keep gave. */
    Build("First build"),
    Farewell("Well kept"),
    Done("");

    /** The step's place in the tour, from 1, as the coach marks count it. Writing a habit is part of the welcome. */
    val number: Int get() = STEPS.indexOf(if (this == Habit) Welcome else this) + 1

    companion object {
        /** The steps the player counts. */
        val STEPS = entries.filter { it != Done && it != Habit }

        /** Steps older versions saved, by the step that now stands in their place. */
        val RENAMED = mapOf("Fight" to Build.name, "Defend" to Farewell.name, "Sky" to Farewell.name)
    }
}

/** What a starter habit is about, as the welcome groups them. */
enum class Theme(val label: String) {
    Move("Move"),
    Rest("Sleep and morning"),
    Phone("Less phone"),
    Learn("Learn and focus"),
}

/** A habit the welcome offers to start with. The editor can change all of it later. */
data class Starter(val name: String, val goal: Goal, val theme: Theme, val icon: HabitIcon, val schedule: Schedule = Schedule.Daily)

/** Where the keep step stands: the habit can be kept now, its window is shut, or it was kept and brought in [Kept.amount]. */
sealed interface KeepStage {
    data class Open(val habit: Habit) : KeepStage
    data class Shut(val habit: Habit, val opens: LocalTime, val closed: Boolean) : KeepStage
    data class Kept(val habit: Habit, val amount: Stock) : KeepStage
}

/**
 * The first-run tour teaches the habit loop: picking a few habits, keeping one and seeing its
 * villager and lamp in the village, opening the gift it brought, spending its deed on a tower, and a
 * farewell at the habit's home. The step is saved, so a restart resumes it. A step ends by what the
 * player did in the game, so the tour reads the state after each action; only the keep step and the
 * farewell wait for a tap.
 *
 * The tour has no Skip, so no step may wait for something the village cannot do: a gift step with
 * nothing to open moves on, and so does a build step with no deed or gold left for a tower.
 *
 * Rule changes the tour needs, all only while it runs: its tower is built in [QUICK_MS] instead of
 * 15 minutes, and troops train in [Training.QUICK_MS] each.
 */
object Onboarding {
    val STARTERS = listOf(
        Starter("Walk", Goal.Exercise, Theme.Move, HabitIcon.Walk),
        Starter("Stretch", Goal.Exercise, Theme.Move, HabitIcon.Stretch),
        Starter("Workout", Goal.Exercise, Theme.Move, HabitIcon.Lift, Schedule.TimesPerWeek(3)),
        Starter("Run", Goal.Exercise, Theme.Move, HabitIcon.Run, Schedule.TimesPerWeek(2)),
        Starter("Up on time", Goal.Sleep, Theme.Rest, HabitIcon.Wake),
        Starter("Bed on time", Goal.Sleep, Theme.Rest, HabitIcon.Sleep),
        Starter("Drink water", Goal.Other, Theme.Rest, HabitIcon.Water),
        Starter("Make the bed", Goal.Other, Theme.Rest, HabitIcon.Clean),
        Starter("No phone in bed", Goal.Sleep, Theme.Phone, HabitIcon.Phone),
        Starter("No morning scroll", Goal.Other, Theme.Phone, HabitIcon.Star),
        Starter("Quiet minutes", Goal.Other, Theme.Phone, HabitIcon.Mind),
        Starter("Read", Goal.Study, Theme.Learn, HabitIcon.Read),
        Starter("Study", Goal.Study, Theme.Learn, HabitIcon.Study),
        Starter("Deep work", Goal.Study, Theme.Learn, HabitIcon.Code),
        Starter("Write", Goal.Study, Theme.Learn, HabitIcon.Write),
    )

    /** The most habits the welcome lets a new owner start with. More can be added any time after. */
    const val MOST = 4

    /** The habit [pick] stands for, with the id [id]. */
    fun habit(id: String, pick: Starter): Habit =
        Habit(id, pick.name, schedule = pick.schedule, yields = pick.goal.pays, goal = pick.goal, icon = pick.icon)

    /**
     * Starts the village with the [habits] picked at the welcome on [day]. The weekly ones go last, so
     * the keep step is about one that is due every day.
     */
    fun begin(s: GameState, habits: List<Habit>, day: LocalDate): GameState {
        if (s.tour != Tour.Welcome || habits.isEmpty()) return s
        val made = habits.sortedBy { it.schedule != Schedule.Daily }.fold(s) { a, h -> Actions.saveHabit(a, h, day) }
        return next(made)
    }

    /** The building the tour has the player build: the daily defence waits for it ([Defence.blocked]). */
    val BUILD = Kind.Tower

    /** How long the tour's tower takes to build, in milliseconds of real time. */
    const val QUICK_MS = 10_000L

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
     * Moves the tour on for every step whose goal [s] already meets: a habit made, the gift opened, a
     * tower standing. A keep step with no habit to keep is passed over, and so is the build when no
     * tower can be had.
     */
    fun advance(s: GameState): GameState {
        var t = s.tour
        while (true) {
            val next = when (t) {
                Tour.Habit -> if (s.habits.isNotEmpty()) Tour.Keep else t
                Tour.Keep -> if (s.habits.isEmpty()) Tour.Gift else t
                Tour.Gift -> if (s.gifts.waiting == 0) Tour.Build else t
                Tour.Build -> if (towered(s) || noTower(s)) Tour.Farewell else t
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
}
