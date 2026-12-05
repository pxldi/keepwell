package app.keepwell.core

import java.time.LocalDate
import java.time.LocalTime

/**
 * A plain player who keeps four habits and holds one 25-minute session a day, builds whatever it
 * can afford, fills its camps and, once they are full, attacks the next target from the west.
 * Every troop it sends in is spent. The tests use it to
 * prove the campaign can be won; debug builds use it to start at a later Hearth level.
 */
object Playthrough {
    val Habits = listOf(
        Habit("food", "Cook", yields = Res.Food),
        Habit("timber", "Walk", yields = Res.Timber),
        Habit("stone", "Stretch", yields = Res.Stone),
        Habit("lore", "Read", yields = Res.Lore),
    )

    /**
     * The same player with a routine: a timed wake-up habit for sleep and waking, kept at 8:00 every
     * day, whose embers raise the bell tower, and reading set to the study goal. It takes every
     * harder version the game suggests that it can name.
     */
    fun routineStart(): GameState {
        var s = start()
        s = Actions.saveHabit(s, s.habits.first { it.id == "lore" }.copy(name = "Read 1 page", goal = Goal.Study))
        return Actions.saveHabit(s, Habit("wake", "Get up", window = Window(LocalTime.of(8, 0)), goal = Goal.Sleep, yields = Res.Food))
    }

    private val Order = listOf(
        Kind.Barracks, Kind.House, Kind.Farm, Kind.Lumber, Kind.Quarry, Kind.Library, Kind.Tower,
        Kind.Forge, Kind.Watermill,
    )

    /** One day of play. Returns the new state and a line for each battle. */
    fun day(start: GameState, day: LocalDate, log: MutableList<String>? = null): GameState {
        // The player is around from 8:00 to 22:00 and puts a builder back to work whenever one is
        // free. Overnight the builders carry on. The focus session does not speed them up here.
        val wake = day.toEpochDay() * DAY + 8 * HOUR
        val sleep = wake + 14 * HOUR
        var s = Actions.advance(start, wake)
        for (h in s.habits) s = Actions.checkHabit(s, h.id, day, h.window?.at, wake)
        s = tend(s, day, wake)
        s = Actions.finishFocus(s, FocusResult(25, 25), day)
        var t = wake
        while (true) {
            s = spend(s, t)
            val next = s.sites.minOfOrNull { it.left } ?: break
            if (t + next > sleep) break
            t += next
            s = Actions.advance(s, t)
        }
        s = fill(s, reserve(s))
        val next = Campaign.TARGETS.firstOrNull { Campaign.open(s, it) && !Campaign.taken(s, it) && !it.repeatable && it.age <= Village.hearth(s) }
        // The camp is for iron: raid it first while the next Hearth level is short of iron.
        val hall = s.buildings.first { it.kind == Kind.Hall }
        val ironNeed = hall.kind.levels.getOrNull(hall.level)?.cost?.iron ?: 0
        val camp = Campaign.target("camp")!!.takeIf { Campaign.open(s, it) && s.store.iron < ironNeed }
        val target = camp ?: next
        // One attack a day, and only with full camps: a half army is spent for nothing.
        if (target != null && Village.used(s) >= Village.space(s)) {
            val ready = Troop.entries.associateWith { Village.ready(s, it) }.filterValues { it > 0 }
            val r = attackWest(target, ready, s.troopLevels, seed = day.toEpochDay())
            log?.add("$day ${target.id}: ${r.stars} stars, ${(r.destroyed * 100).toInt()}%")
            s = Actions.settleRaid(s, target.id, r)
        }
        val b = Campaign.defence(s, seed = day.toEpochDay())
        b.run()
        s = Actions.settleDefence(s, day, b.holding)
        return s
    }

    /** Buys the embers the next goal-building level still needs, in spare work first, and spends them on it. */
    private fun tend(start: GameState, day: LocalDate, now: Long): GameState {
        val at = start.habits.firstNotNullOfOrNull { it.window?.at } ?: return start
        val need = Goal.entries.filter { Goals.timed(start, it) }.sumOf { g ->
            Goals.building(start, g)?.let { g.kind.levels.getOrNull(it.level)?.cost?.embers } ?: 0
        } - start.store.embers
        // Work first, but only the work the next Hearth level does not need, as a player saving for it would; food for the rest.
        val hall = start.buildings.first { it.kind == Kind.Hall }
        val keep = hall.kind.levels.getOrNull(hall.level)?.cost?.work ?: 0
        val spare = ((start.store.work - keep) / Trader.EMBER_WORK.work).coerceAtLeast(0)
        var s = if (need > 0 && spare > 0) Trader.buyEmbers(start, day, at, n = minOf(need, spare), price = Trader.EMBER_WORK) ?: start else start
        val rest = need - (s.store.embers - start.store.embers)
        if (rest > 0) s = Trader.buyEmbers(s, day, at, n = rest) ?: s
        Growth.first(s, day)?.let { g -> s = if (g.next != null) Growth.accept(s, g.habitId, day, g.next) else Growth.decline(s, g.habitId, day) }
        for (g in Goal.entries) {
            if (!Goals.timed(s, g)) continue
            val b = Goals.building(s, g) ?: continue
            Actions.upgrade(s, b.id, now)?.let { s = it }
        }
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
            // Saving for the next Hearth level comes before anything else once the days allow it.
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

    /** The food the next hall level needs, once the days allow it, so training does not eat it. */
    private fun reserve(s: GameState): Int {
        val hall = s.buildings.first { it.kind == Kind.Hall }
        val next = hall.kind.levels.getOrNull(hall.level) ?: return 0
        return if (s.activeDays.size >= next.activeDays) next.cost.food else 0
    }

    /**
     * Trains until the houses are full, keeping [keepFood] in store: a third of the room for moss
     * colossi when it can, then wicker archers, then clay brutes.
     */
    fun fill(start: GameState, keepFood: Int = 0): GameState {
        var s = start
        while (true) {
            val room = Village.space(s)
            val want = when {
                Actions.blockedTrain(s, Troop.Rider) == null && (s.army[Troop.Rider] ?: 0) * 2 < room / 3 -> Troop.Rider
                Actions.blockedTrain(s, Troop.Archer) == null && (s.army[Troop.Archer] ?: 0) < room * 2 / 5 -> Troop.Archer
                else -> Troop.Warden
            }
            val next = Actions.train(s, want) ?: Actions.train(s, Troop.Warden) ?: return s
            if (next.store.food < keepFood) return s
            s = next
        }
    }

    /** Deploys the whole army on the west side at once. */
    fun attackWest(t: Target, army: Map<Troop, Int>, levels: Map<Troop, Int>, seed: Long): BattleResult {
        val b = Battle(t.sites, t.posts, army, levels, seed = seed, field = Campaign.FIELD)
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

    /** The village of this player on the first day its Hearth reaches [age]. */
    fun villageAt(age: Int, from: LocalDate = LocalDate.of(2026, 1, 1)): GameState {
        var s = start()
        var d = from
        while (Village.hearth(s) < age) {
            s = day(s, d)
            d = d.plusDays(1)
            check(d.isBefore(from.plusDays(400))) { "never reached Hearth $age" }
        }
        return s
    }
}
