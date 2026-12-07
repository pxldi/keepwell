package app.keepwell.core

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/**
 * The first three days after the tour, for a new player who keeps every habit, one who keeps half
 * and one who keeps one a day. None of them may reach a dead day: a waking day on which nothing is
 * under way and nothing can be started, or a hint the store cannot pay for.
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

    private class Day(val n: Int, val started: List<String>, val busyAllDay: Boolean, val unpaid: List<String>)

    private fun at(d: LocalDate, h: Int) = d.toEpochDay() * DAY + h * HOUR

    /** The first open place of the campaign, as [Playthrough] picks it. */
    private fun target(s: GameState, day: LocalDate) = Campaign.TARGETS.firstOrNull {
        Campaign.open(s, it) && !Campaign.taken(s, it) && !it.repeatable && it.age <= Village.hearth(s) && Gates.blocked(s, it, day) == null
    }

    /** New buildings and upgrades the store covers that only builders or deeds hold back, by name. */
    private fun payable(s: GameState): List<String> {
        val waits = setOf(null, "All builders busy", Deeds.NONE)
        val out = mutableListOf<String>()
        for (k in Kind.entries) if (Village.blockedBuild(s, k) in waits && s.store.covers(k.levels[0].cost)) out += k.label
        for (b in s.buildings) if (Goals.goalOf(b.kind) == null && Village.blockedUpgrade(s, b) in waits && s.store.covers(b.kind.levels[b.level].cost)) out += "${b.kind.label} level ${b.level + 1}"
        return out
    }

    /** The tour as the app plays it, at [hour] on day 0: the first habit made and kept, its tower built, its defence held. */
    private fun tour(hour: Int): GameState {
        val t0 = at(day0, hour)
        var s = Onboarding.next(Onboarding.start())
        s = Onboarding.advance(Actions.saveHabit(s, habits[0], day0))
        s = Onboarding.advance(Actions.checkHabit(s, habits[0].id, day0, LocalTime.of(hour, 0), t0))
        s = Onboarding.next(s)
        val (x, z) = Village.freeSpot(s, Onboarding.BUILD)!!
        s = Onboarding.advance(Actions.advance(Onboarding.quick(Actions.build(s, Onboarding.BUILD, x, z, t0)!!), t0 + Onboarding.QUICK_MS))
        val b = Onboarding.defence(s, 1)
        b.run()
        s = Onboarding.advance(Onboarding.defended(s, b.holding && !b.retreated))
        s = Onboarding.next(Onboarding.next(s))
        check(s.tour == Tour.Done) { "the tour stopped at ${s.tour}" }
        return s
    }

    /**
     * Days 0 to 3 for a player who keeps the first [keeps] habits each morning. Awake from 8:00 to
     * 22:00 (day 0 from the tour at [hour]), it spends as [Playthrough] does every five minutes,
     * trains, and raids once a day with full camps. No focus session: that is the slowest start.
     */
    private fun play(name: String, keeps: Int, hour: Int): List<Day> {
        var s = tour(hour)
        for (h in habits.drop(1)) s = Actions.saveHabit(s, h, day0)
        val builds = mutableListOf<Pair<Long, String>>()
        val days = mutableListOf<Day>()
        for (n in 0..3) {
            val day = day0.plusDays(n.toLong())
            val wake = at(day, if (n == 0) hour else 8)
            s = Actions.advance(s, wake)
            for (h in habits.take(keeps)) s = Actions.checkHabit(s, h.id, day, LocalTime.of(if (n == 0) hour else 8, 0), wake)
            if (Defence.blocked(s) == null) {
                val b = Campaign.defence(s, seed = day.toEpochDay())
                b.run()
                s = Actions.settleDefence(s, day, b)
            }
            val morning = Piles.collect(s).store
            val started = mutableListOf<String>()
            val unpaid = mutableListOf<String>()
            var idle = 0
            var busyAllDay = true
            var raided = false
            var t = wake
            while (t < at(day, 22)) {
                s = Piles.collect(Actions.advance(s, t))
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
                // The full-store hint asks for storage, so the storage has to be there to pay for.
                for (r in Res.entries) if (Storage.cap(s)[r] > 0 && Storage.full(s, r)) {
                    val k = Storage.kindOf(r)
                    if (k == null || !payable(s).any { it.startsWith(k.label) }) unpaid += "full of ${r.label}"
                }
                Hints.due(s, day)?.let { s = Hints.seen(s, it) }
                t += 5 * 60_000L
            }
            days += Day(n, started, busyAllDay, unpaid.distinct())
            println(
                "$name day $n: morning ${morning.describe()}; started ${started.ifEmpty { listOf("nothing") }.joinToString()}; " +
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
        return days
    }

    @Test fun nobodyHasADeadDayInTheFirstThreeDays() {
        val dead = mutableListOf<String>()
        for (hour in listOf(8, 19)) for ((name, keeps) in listOf("all" to 4, "half" to 2, "one" to 1)) {
            for (d in play("$name from $hour:00", keeps, hour)) {
                if (d.started.isEmpty() && !d.busyAllDay) dead += "$name from $hour:00, day ${d.n}: nothing to start"
                for (u in d.unpaid) dead += "$name from $hour:00, day ${d.n}: $u with no storage to pay for"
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

    private companion object {
        const val HOUR = 3_600_000L
        const val DAY = 24 * HOUR
    }
}
