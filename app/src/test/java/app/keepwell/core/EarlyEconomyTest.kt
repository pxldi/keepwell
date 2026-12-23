package app.keepwell.core

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/**
 * The first days after the tour, for a new player who keeps every habit, one who keeps half
 * and one who keeps one a day. None of them may reach a dead day in the first three: a waking day
 * on which no building is under way and the store pays for nothing at all, be it a building, an
 * upgrade, a tile of wall, a troop or a raid. The Hearth's next level is paid for once its kept
 * days allow it, without focus or timed habits, and the daily defence holds on most of the first week.
 */
class EarlyEconomyTest {
    private val day0 = LocalDate.of(2026, 12, 7)

    /** Four starters from the welcome screen, untimed; the first is the one the tour makes. */
    private val habits = listOf(
        Habit("walk", "Walk", goal = Goal.Exercise),
        Habit("cook", "Cook", goal = Goal.Other),
        Habit("read", "Read", goal = Goal.Study),
        Habit("stretch", "Stretch", goal = Goal.Exercise),
    )

    /**
     * One day of a player: whether the builders were busy all day, what the store could pay for, the
     * Hearth level and the embers of the morning, the morning's defence ([held], [standing]) and how
     * many of [SEEDS] other seeds the same village holds.
     */
    private class Day(
        val n: Int, val busyAllDay: Boolean, val affordable: Set<String>, val hearth: Int, val embers: Int,
        val defended: Boolean, val held: Boolean, val standing: Float, val heldSeeds: Int,
    )

    /** A player's days, and the day Hearth 2 was first paid for and allowed, or null. */
    private class Run(val days: List<Day>, val hearth2: Int?)

    private fun at(d: LocalDate, h: Int) = d.toEpochDay() * DAY + h * HOUR

    /** The first open place of the campaign, as [Playthrough] picks it. */
    private fun target(s: GameState, day: LocalDate) = Campaign.TARGETS.firstOrNull {
        Campaign.open(s, it) && !Campaign.taken(s, it) && !it.repeatable && it.age <= Village.hearth(s) && Gates.blocked(s, it, day) == null
    }

    /** What the player could start now and pay for: builder work needs a free builder and a deed too. */
    private fun affordable(s: GameState, day: LocalDate): Set<String> {
        val out = mutableSetOf<String>()
        if (Kind.entries.any { Village.blockedBuild(s, it) == null && s.store.covers(it.levels[0].cost) } ||
            s.buildings.any { Goals.goalOf(it.kind) == null && Village.blockedUpgrade(s, it) == null && s.store.covers(it.kind.levels[it.level].cost) }
        ) out += "building"
        if (Walls.max(s) > s.walls.size && s.store.covers(Walls.LEVELS[0].cost)) out += "wall"
        if (Training.blocked(s, Troop.Warden) == null) out += "troop"
        if (Deeds.has(s) && Village.used(s) > 0 && target(s, day) != null) out += "raid"
        return out
    }

    /** The tour as the app plays it, at [hour] on day 0: the first habit made and kept, its tower built and the day's defence held. The gift stays closed. */
    private fun tour(hour: Int): GameState {
        val t0 = at(day0, hour)
        var s = Onboarding.next(Onboarding.start())
        s = Onboarding.advance(Actions.saveHabit(s, habits[0], day0))
        s = Onboarding.advance(Actions.checkHabit(s, habits[0].id, day0, LocalTime.of(hour, 0), t0))
        s = Onboarding.next(s)
        val (x, z) = Village.freeSpot(s, Onboarding.BUILD)!!
        s = Onboarding.advance(Actions.advance(Onboarding.quick(Actions.build(s, Onboarding.BUILD, x, z, t0)!!), t0 + Onboarding.QUICK_MS))
        // The day's defence follows once the tour is over.
        s = Onboarding.end(s)
        val b = Campaign.defence(s, seed = 1)
        b.run()
        if (b.holding && !b.retreated) s = Actions.settleDefence(s, day0, b)
        check(s.tour == Tour.Done) { "the tour stopped at ${s.tour}" }
        return s
    }

    /**
     * Days 0 to [last] for a player who keeps the first [keeps] habits each morning. Awake from 8:00 to
     * 22:00 (day 0 from the tour at [hour]), it spends as [Playthrough] does every five minutes,
     * trains, and raids once a day with full camps. No focus session: that is the slowest start.
     */
    private fun play(name: String, keeps: Int, hour: Int, last: Int = 3): Run {
        var s = tour(hour)
        for (h in habits.drop(1)) s = Actions.saveHabit(s, h, day0)
        val builds = mutableListOf<Pair<Long, String>>()
        val days = mutableListOf<Day>()
        var hearth2: Int? = null
        for (n in 0..last) {
            val day = day0.plusDays(n.toLong())
            val wake = at(day, if (n == 0) hour else 8)
            s = Actions.advance(s, wake)
            for (h in habits.take(keeps)) s = Actions.checkHabit(s, h.id, day, LocalTime.of(if (n == 0) hour else 8, 0), wake)
            val defended = Defence.blocked(s) == null
            var outcome = Outcome(false, 0f, false)
            var heldSeeds = 0
            val hearth = Village.hearth(s)
            if (defended) {
                // Small seeds in a row start the random numbers alike, so they are spread out.
                heldSeeds = (1..SEEDS).count { k -> Campaign.defence(s, seed = 7919L * k + n, day = 7919L * k + n).also { it.run() }.holding }
                val b = Campaign.defence(s, seed = day.toEpochDay())
                b.run()
                outcome = Defence.outcome(b)
                s = Actions.settleDefence(s, day, b)
            }
            val morning = Piles.collect(s).store
            val started = mutableListOf<String>()
            val afforded = mutableSetOf<String>()
            var idle = 0
            var busyAllDay = true
            var raided = false
            var t = wake
            while (t < at(day, 22)) {
                s = Piles.collect(Actions.advance(s, t))
                afforded += affordable(s, day)
                if (hearth2 == null && Village.hearth(s) == 1) {
                    val hall = s.buildings.first { it.kind == Kind.Hall }
                    if (s.activeDays.size >= Kind.Hall.levels[1].activeDays && s.store.covers(Kind.Hall.levels[1].cost) || s.sites.any { it.id == hall.id }) hearth2 = n
                }
                val before = s
                s = Playthrough.fill(Playthrough.spend(s, t), target = target(s, day), now = t)
                val tg = target(s, day)
                if (!raided && tg != null && Deeds.has(s) && Village.used(s) >= Village.space(s)) {
                    val army = Troop.entries.associateWith { Village.ready(s, it) }.filterValues { it > 0 }
                    val r = Playthrough.attackWest(tg, army, s.troopLevels, seed = day.toEpochDay())
                    s = Actions.settleRaid(s, tg.id, r)
                    started += "raid ${tg.id}"
                    raided = true
                }
                val had = before.sites.map { it.id to it.level }.toSet()
                for (c in s.sites) if (c.id to c.level !in had) {
                    val what = if (c.upgrade) "${c.kind.label} to level ${c.level}" else c.kind.label
                    started += what
                    builds += t to what
                }
                if (s.walls.size > before.walls.size) started += "${s.walls.size - before.walls.size} wall tiles"
                val queued = Training.queuedSpace(s) + Village.used(s) - Training.queuedSpace(before) - Village.used(before)
                if (queued > 0) started += "$queued troops"
                if (s.sites.isEmpty()) { idle += 5; busyAllDay = false }
                t += 5 * 60_000L
            }
            days += Day(n, busyAllDay, afforded, hearth, morning.embers, defended, outcome.held, outcome.standing, heldSeeds)
            val defence = if (!defended) "no defence" else
                "Hearth $hearth defence ${if (outcome.held) "held" else "lost"} with ${(outcome.standing * 100).toInt()}% standing, held on $heldSeeds of $SEEDS seeds"
            println(
                "$name day $n: $defence; morning ${morning.describe()}; could pay for $afforded; started ${started.ifEmpty { listOf("nothing") }.joinToString()}; " +
                    "builders idle ${idle / 60}h${idle % 60}m of the day; evening ${s.store.describe()}, ${s.deeds} deeds",
            )
        }
        fun clock(t: Long) = "day ${t / DAY - day0.toEpochDay()} %02d:%02d".format((t % DAY) / HOUR, (t % HOUR) / 60_000)
        val waits = builds.zipWithNext { a, b -> b.first - a.first }
        val longest = waits.withIndex().maxByOrNull { it.value }
        println(
            "$name builds: ${builds.joinToString { "${clock(it.first)} ${it.second}" }}; longest wait for the next build " +
                (longest?.let { "${it.value / HOUR}h, before ${clock(builds[it.index + 1].first)}" } ?: "none"),
        )
        println("$name: Hearth 2 first paid for and allowed " + (hearth2?.let { "on day $it" } ?: "not by day $last"))
        return Run(days, hearth2)
    }

    @Test fun nobodyHasADeadDayInTheFirstThreeDays() {
        val dead = mutableListOf<String>()
        for (hour in listOf(8, 19)) for ((name, keeps) in listOf("all" to 4, "half" to 2, "one" to 1)) {
            for (d in play("$name from $hour:00", keeps, hour).days) {
                if (d.affordable.isEmpty() && !d.busyAllDay) dead += "$name from $hour:00, day ${d.n}"
            }
        }
        assertTrue("dead days: $dead", dead.isEmpty())
    }

    @Test fun theTourLeavesEnoughForTheFirstDewCatcher() {
        // The tower takes 130 of the 160 gold; the kept habit's harvest has to cover the rest.
        val s = tour(8)
        val cost = Kind.Farm.levels[0].cost
        assertTrue("after the tour ${s.store.describe()}, a dew catcher costs ${cost.describe()}", s.store.covers(cost))
        assertTrue("and a deed is left for it", Village.blockedBuild(s, Kind.Farm) == null)
    }

    @Test fun theDefenceHoldsOnMostOfTheFirstDays() {
        for ((name, keeps) in listOf("all" to 4, "half" to 2, "one" to 1)) {
            val days = play(name, keeps, 8, last = 6).days
            // The share of seeds held, so one day's seed does not decide it; the ladder each day is the one played.
            val first = days.filter { it.defended && it.hearth == 1 }
            val share = first.sumOf { it.heldSeeds } * 100 / (first.size * SEEDS)
            println("$name: held on ${days.count { it.held }} of ${days.size} days; at Hearth 1 the village holds $share% of seeds")
            assertTrue("$name: every day from day 0 has a defence", days.all { it.defended })
            assertTrue("$name: the first defence after the tour holds on ${days[0].heldSeeds} of $SEEDS seeds", days[0].heldSeeds >= SEEDS * 5 / 6)
            assertTrue("$name: the first village holds $share% of its defences", share >= 60)
        }
    }

    @Test fun aPlayerWithPlainHabitsCanPayForKindlingWhenItsDaysAllowIt() {
        // The tour's day is the first kept day, so the Hearth's gate opens on the morning of day 5.
        val gate = Kind.Hall.levels[1].activeDays - 1
        val runs = listOf("all" to 4, "half" to 2, "one" to 1).associate { (name, keeps) -> name to play(name, keeps, 8, last = gate + 4) }
        for ((name, r) in runs) {
            val embers = r.days[gate].embers
            assertTrue("$name: $embers embers on day $gate, Kindling costs ${Kind.Hall.levels[1].cost.embers}", embers >= Kind.Hall.levels[1].cost.embers)
        }
        val all = runs.getValue("all").hearth2
        val half = runs.getValue("half").hearth2
        assertTrue("keeping every habit, Kindling is paid for on day $all, its gate opens on day $gate", all == gate)
        // Half the habits bring in half the gold, so the Hearth waits a few days for it; the embers are there on the day.
        assertTrue("keeping half the habits, Kindling is paid for on day $half", half != null && half <= gate + 4)
    }

    private companion object {
        const val HOUR = 3_600_000L
        const val DAY = 24 * HOUR

        /** Seeds tried for each day's village besides the day's own. */
        const val SEEDS = 24
    }
}
