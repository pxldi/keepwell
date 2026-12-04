package app.keepwell.core

import java.time.LocalDate

/**
 * A plain player who keeps four habits and holds one 25-minute session a day, builds whatever it
 * can afford, fills its houses and attacks the next target from the west. The tests use it to
 * prove the game can be finished; debug builds use it to start at a later age.
 */
object Playthrough {
    val Habits = listOf(
        Habit("food", "Cook", yields = Res.Food),
        Habit("timber", "Walk", yields = Res.Timber),
        Habit("stone", "Stretch", yields = Res.Stone),
        Habit("lore", "Read", yields = Res.Lore),
    )

    private val Order = listOf(
        Kind.Barracks, Kind.House, Kind.Farm, Kind.Lumber, Kind.Quarry, Kind.Library, Kind.Tower,
        Kind.Forge, Kind.Watermill, Kind.Wonder,
    )

    /** One day of play. Returns the new state and a line for each battle. */
    fun day(start: GameState, day: LocalDate, log: MutableList<String>? = null): GameState {
        // The player is around from 8:00 to 22:00 and puts a builder back to work whenever one is
        // free. Overnight the builders carry on. The focus session does not speed them up here.
        val wake = day.toEpochDay() * DAY + 8 * HOUR
        val sleep = wake + 14 * HOUR
        var s = Actions.advance(start, wake)
        for (h in s.habits) s = Actions.checkHabit(s, h.id, day)
        s = Actions.finishFocus(s, FocusResult(25, 25), day)
        var t = wake
        while (true) {
            s = spend(s, t)
            val next = s.sites.minOfOrNull { it.left } ?: break
            if (t + next > sleep) break
            t += next
            s = Actions.advance(s, t)
        }
        s = fill(s)
        val next = Campaign.TARGETS.firstOrNull { Campaign.open(s, it) && !Campaign.taken(s, it) && !it.repeatable }
        // The camp is for iron: raid it when iron is short, or when the next target is beyond reach.
        val camp = Campaign.target("camp")!!
        val targets = listOfNotNull(next, camp.takeIf { Campaign.open(s, it) && s.store.iron < 60 })
        for (t in targets) {
            if (t.age > Village.age(s)) continue
            val ready = Troop.entries.associateWith { Village.ready(s, it) }.filterValues { it > 0 }
            if (ready.values.sum() == 0) break
            val r = attackWest(t, ready, s.troopLevels, seed = day.toEpochDay())
            log?.add("$day ${t.id}: ${r.stars} stars, ${(r.destroyed * 100).toInt()}%")
            s = Actions.settleRaid(s, t.id, r)
        }
        val b = Battle(Campaign.villageSites(s), Campaign.villagePosts(s), waves = Campaign.waves(Village.age(s)), seed = day.toEpochDay())
        b.run()
        s = Actions.settleDefence(s, day, b.holding)
        return s
    }

    /** Builds and upgrades until nothing more is affordable, the hall first. */
    fun spend(start: GameState, now: Long): GameState {
        var s = start
        var changed = true
        while (changed) {
            changed = false
            val hall = s.buildings.first { it.kind == Kind.Hall }
            val up = Actions.upgrade(s, hall.id, now)
            if (up != null) { s = up; changed = true; continue }
            // Saving for the next age comes before anything else once the days allow it.
            val nextHall = hall.kind.levels.getOrNull(hall.level)
            val saving = nextHall != null && s.activeDays.size >= nextHall.activeDays
            for (k in Order) {
                if (saving && k != Kind.Barracks && Village.count(s, k) > 0) continue
                val spot = Village.freeSpot(s, k) ?: continue
                val built = Actions.build(s, k, spot.first, spot.second, now)
                if (built != null) { s = built; changed = true; break }
            }
            if (changed || saving) continue
            for (t in Troop.entries) Actions.research(s, t)?.let { s = it; changed = true }
            if (changed) continue
            for (b in s.buildings.sortedBy { it.level }) {
                val next = Actions.upgrade(s, b.id, now)
                if (next != null) { s = next; changed = true; break }
            }
        }
        return s
    }

    /** Trains until the houses are full: a third of the room for riders when it can, then archers, then wardens. */
    fun fill(start: GameState): GameState {
        var s = start
        while (true) {
            val room = Village.space(s)
            val want = when {
                Actions.blockedTrain(s, Troop.Rider) == null && (s.army[Troop.Rider] ?: 0) * 2 < room / 3 -> Troop.Rider
                Actions.blockedTrain(s, Troop.Archer) == null && (s.army[Troop.Archer] ?: 0) < room * 2 / 5 -> Troop.Archer
                else -> Troop.Warden
            }
            s = Actions.train(s, want) ?: Actions.train(s, Troop.Warden) ?: return s
        }
    }

    /** Deploys the whole army on the west side at once. */
    fun attackWest(t: Target, army: Map<Troop, Int>, levels: Map<Troop, Int>, seed: Long): BattleResult {
        val b = Battle(t.sites, t.posts, army, levels, seed = seed)
        var i = 0
        for ((troop, n) in army) repeat(n) {
            b.deploy(troop, -1f, 8f + ((i % 7) - 3) * 0.8f)
            i++
        }
        return b.run()
    }

    fun start(): GameState = Start.village().copy(habits = Habits)

    private const val HOUR = 3_600_000L
    private const val DAY = 24 * HOUR

    /** The village of this player on the first day it reaches [age]. */
    fun villageAt(age: Int, from: LocalDate = LocalDate.of(2026, 1, 1)): GameState {
        var s = start()
        var d = from
        while (Village.age(s) < age) {
            s = day(s, d)
            d = d.plusDays(1)
            check(d.isBefore(from.plusDays(400))) { "never reached age $age" }
        }
        return s
    }
}
