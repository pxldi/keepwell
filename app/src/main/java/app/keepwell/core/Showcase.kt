package app.keepwell.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * Three villages laid out by hand for screenshots: an early, a mid and a late base. Debug builds
 * load them from the debug menu. Each one keeps every rule the game checks (ShowcaseTest), and its
 * habit history ends on the day it is loaded, so the habit screens look lived in too.
 *
 * Tile (15, 15) is the middle of the Hearth. The camera looks along the diagonal, so a layout that
 * mirrors x and z reads as symmetric on screen.
 */
object Showcase {
    enum class Stage(val label: String) { Early("early"), Mid("mid"), Late("late") }

    fun village(stage: Stage, today: LocalDate, now: Long): GameState = when (stage) {
        Stage.Early -> early(today, now)
        Stage.Mid -> mid(today, now)
        Stage.Late -> late(today, now)
    }.let { it.copy(deeds = Deeds.cap(it)) }

    /** Kindling: the Hearth with its first farms, lumber camps and houses, and the first camp behind a palisade. */
    fun early(today: LocalDate, now: Long): GameState {
        val p = Plan()
        p.b(Kind.Hall, 2, 14, 14)
        // Three plots past the Hearth, a lumber camp each side of it, a house each side.
        p.b(Kind.Farm, 2, 8, 8)
        p.b(Kind.Farm, 1, 11, 8)
        p.b(Kind.Farm, 1, 8, 11)
        p.b(Kind.Lumber, 2, 13, 10)
        p.b(Kind.Lumber, 1, 10, 13)
        p.b(Kind.House, 2, 11, 16)
        val house = p.b(Kind.House, 1, 16, 11)
        // The first granary by the fields and the first timber yard by the lumber camps.
        p.b(Kind.Granary, 1, 7, 14)
        p.b(Kind.TimberYard, 1, 14, 7)
        // In front, the first camp between two towers, behind a palisade.
        p.b(Kind.Camp, 2, 18, 18)
        p.b(Kind.Tower, 2, 15, 20)
        p.b(Kind.Tower, 1, 20, 15)
        p.line(1, 15, 22, 22, 22)
        p.line(1, 22, 15, 22, 21)
        p.trap(TrapKind.Spike, 23, 23)

        val habits = listOf(
            Habit("water", "Drink a glass of water", doneOn = kept(today, 24, 1, 92, run = 6, andToday = true), yields = Res.Food),
            Habit("walk", "Walk 10 minutes", doneOn = kept(today, 24, 2, 80, run = 3, andToday = true), yields = Res.Timber),
            Habit("read", "Read 1 page", doneOn = kept(today, 18, 3, 75, run = 2), yields = Res.Food),
            Habit("stretch", "Stretch", Schedule.TimesPerWeek(3), doneOn = weekly(today, 20, 4, setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY)), yields = Res.Timber),
        ).map { it.copy(askedOn = today.minusDays(2)) }

        return finish(
            p, today, now, habits,
            store = Stock(food = 145, timber = 230, iron = 6, embers = 38),
            army = mapOf(Troop.Warden to 10),
            troopLevels = emptyMap(),
            taken = setOf("den", "mill"),
            stars = mapOf("den" to 3, "mill" to 2, "camp" to 1),
            banners = 5,
            sites = listOf(Construction(house.id, Kind.House, 2, house.x, house.z, 38 * 60_000L, upgrade = true)),
        )
    }

    /** Ember: a walled core with the Hearth's crafts round it, the farms and the lumber yard grouped outside. */
    fun mid(today: LocalDate, now: Long): GameState {
        val p = Plan()
        p.b(Kind.Hall, 3, 14, 14)
        // Inside the ring: the crafts on the corners, four towers in a cross, the air post by the Hearth.
        p.b(Kind.Forge, 2, 11, 11)
        p.b(Kind.Shrine, 2, 18, 18)
        p.b(Kind.Barracks, 3, 11, 18)
        p.b(Kind.EmberChest, 2, 12, 16)
        p.b(Kind.Tower, 3, 12, 15)
        p.b(Kind.Tower, 3, 15, 12)
        p.b(Kind.Tower, 3, 18, 15)
        p.b(Kind.Tower, 2, 15, 18)
        p.b(Kind.AirPost, 2, 13, 13)
        // Outside: the fields and the watermill past the far corner, the camp and the lumber yard in front.
        p.b(Kind.Farm, 3, 5, 5)
        p.b(Kind.Farm, 3, 8, 5)
        p.b(Kind.Farm, 2, 5, 8)
        val farm = p.b(Kind.Farm, 2, 8, 8)
        p.b(Kind.Watermill, 1, 5, 11)
        p.b(Kind.House, 3, 11, 5)
        p.b(Kind.Camp, 3, 22, 22)
        p.b(Kind.Lumber, 3, 18, 22)
        p.b(Kind.Lumber, 3, 22, 18)
        p.b(Kind.Lumber, 2, 20, 25)
        p.b(Kind.Lumber, 2, 25, 20)
        p.b(Kind.Camp, 2, 23, 11)
        p.b(Kind.House, 3, 12, 23)
        p.b(Kind.House, 2, 24, 7)
        p.b(Kind.Granary, 2, 5, 14)
        p.b(Kind.TimberYard, 2, 14, 25)
        p.b(Kind.Stoneworks, 1, 8, 23)
        val bell = p.b(Kind.BellTower, 1, 18, 11)
        // The first full ring, stone, with the near side already dressed.
        p.ring(2, 10, 20)
        p.line(3, 10, 20, 20, 20)
        p.line(3, 20, 10, 20, 20)
        p.trap(TrapKind.Spike, 15, 21)
        p.trap(TrapKind.Spike, 21, 15)
        p.trap(TrapKind.Fire, 21, 21)

        val habits = listOf(
            Habit("wake", "Get up", window = Window(LocalTime.of(7, 0)), goal = Goal.Sleep, routine = "Morning", yields = Res.Food, doneOn = kept(today, 52, 11, 86, run = 9, andToday = true)),
            Habit("water", "Drink a glass of water", routine = "Morning", yields = Res.Food, doneOn = kept(today, 64, 12, 94, run = 14, andToday = true)),
            Habit("walk", "Walk 20 minutes", yields = Res.Timber, grown = 1, doneOn = kept(today, 64, 13, 84, run = 5)),
            Habit("read", "Read 5 pages", yields = Res.Food, grown = 1, doneOn = kept(today, 60, 14, 80, run = 4)),
            Habit("cook", "Cook at home", Schedule.TimesPerWeek(4), yields = Res.Food, doneOn = weekly(today, 50, 15, setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SUNDAY))),
        ).map { it.copy(askedOn = today.minusDays(4)) }

        return finish(
            p, today, now, habits,
            store = Stock(food = 410, timber = 520, iron = 38, embers = 96),
            army = mapOf(Troop.Warden to 6, Troop.Archer to 8, Troop.Shield to 2, Troop.Slinger to 2),
            // Two more brutes in the workshop and a rally horn at the shrine, so the queues show.
            queues = mapOf(Kind.Barracks to Queue(troops = listOf(Troop.Warden, Troop.Warden), left = 70_000L), Kind.Shrine to Queue(spells = listOf(Spell.Rally), left = 50_000L)),
            troopLevels = mapOf(Troop.Warden to 3, Troop.Archer to 3, Troop.Shield to 2),
            taken = setOf("den", "mill", "ford", "hill"),
            stars = mapOf("den" to 3, "mill" to 3, "camp" to 3, "ford" to 3, "hill" to 2),
            banners = 23,
            spells = mapOf(Spell.Rally to 1, Spell.Burst to 1),
            levels = mapOf(bell.id to 3),
            sites = listOf(Construction(farm.id, Kind.Farm, 3, farm.x, farm.z, 95 * 60_000L, upgrade = true)),
        )
    }

    /**
     * Blaze: everything the Hearth allows, at its best. The Hearth sits in a marble core with the
     * mortar, an air post and two towers. Spokes split the band between the core and the outer ring
     * into four compartments, each held by a tower in its corner, with the fire jars inside. Camps
     * and yards ring the outside as a buffer, with spike pits in the lanes between them.
     */
    fun late(today: LocalDate, now: Long): GameState {
        val p = Plan()
        p.b(Kind.Hall, 5, 14, 14)
        // The core.
        p.b(Kind.Mortar, 1, 12, 12)
        p.b(Kind.AirPost, 3, 17, 17)
        p.b(Kind.Tower, 4, 13, 17)
        p.b(Kind.Tower, 4, 17, 13)
        // The far compartment.
        p.b(Kind.Tower, 4, 9, 9)
        p.b(Kind.Forge, 2, 11, 9)
        p.b(Kind.Shrine, 3, 9, 11)
        p.b(Kind.House, 4, 13, 9)
        p.b(Kind.House, 4, 9, 13)
        // The near compartment.
        p.b(Kind.Tower, 4, 21, 21)
        val bell = p.b(Kind.BellTower, 1, 16, 20)
        p.b(Kind.TrainingYard, 1, 20, 16)
        p.b(Kind.House, 4, 18, 20)
        p.b(Kind.House, 4, 20, 18)
        // The right compartment.
        p.b(Kind.Tower, 4, 21, 9)
        p.b(Kind.Barracks, 3, 16, 9)
        p.b(Kind.EmberChest, 4, 14, 12)
        p.b(Kind.AirPost, 3, 20, 11)
        p.b(Kind.Scriptorium, 1, 20, 13)
        // The left compartment.
        p.b(Kind.Tower, 4, 9, 21)
        p.b(Kind.Watermill, 1, 9, 16)
        p.b(Kind.StandingStone, 1, 11, 20)
        // Outside: a camp on each corner, farms on the far sides, the lumber yards on the near ones.
        p.b(Kind.Camp, 3, 5, 5)
        p.b(Kind.Camp, 3, 24, 24)
        p.b(Kind.Camp, 3, 24, 5)
        p.b(Kind.Camp, 3, 5, 24)
        p.b(Kind.Farm, 4, 12, 5)
        p.b(Kind.Farm, 4, 17, 5)
        p.b(Kind.Farm, 4, 5, 12)
        p.b(Kind.Farm, 4, 5, 17)
        p.b(Kind.Lumber, 4, 24, 12)
        p.b(Kind.Lumber, 4, 24, 17)
        p.b(Kind.Lumber, 4, 12, 24)
        p.b(Kind.Lumber, 4, 17, 24)
        p.b(Kind.Lumber, 3, 20, 24)
        // Storage on the far sides and the near ones, by the fields and the lumber yards; the heavy
        // troops and the wisps train on the flanks.
        p.b(Kind.Granary, 4, 9, 5)
        p.b(Kind.Granary, 4, 5, 9)
        p.b(Kind.TimberYard, 4, 24, 9)
        p.b(Kind.TimberYard, 4, 9, 24)
        p.b(Kind.Stoneworks, 2, 24, 20)
        p.b(Kind.Loft, 1, 5, 20)
        // Marble round the core and on the spokes, marble on the outer ring.
        p.ring(4, 11, 19)
        p.ring(4, 8, 22)
        for (i in listOf(9, 10, 20, 21)) {
            p.wall(4, 15, i)
            p.wall(4, i, 15)
        }
        p.trap(TrapKind.Fire, 18, 10)
        p.trap(TrapKind.Fire, 10, 18)
        p.trap(TrapKind.Fire, 13, 20)
        p.trap(TrapKind.Spike, 15, 6)
        p.trap(TrapKind.Spike, 6, 15)
        p.trap(TrapKind.Spike, 24, 15)
        p.trap(TrapKind.Spike, 15, 24)
        p.trap(TrapKind.Spike, 23, 23)

        val start = 150
        val habits = listOf(
            Habit("wake", "Up at 6:45", window = Window(LocalTime.of(6, 45)), goal = Goal.Sleep, routine = "Morning", grown = 2, yields = Res.Food, doneOn = kept(today, start, 21, 90, run = 23, andToday = true)),
            Habit("water", "Drink a glass of water", routine = "Morning", yields = Res.Food, doneOn = kept(today, start, 22, 96, run = 41, andToday = true)),
            Habit("stretch", "Stretch 10 minutes", routine = "Morning", goal = Goal.Exercise, grown = 1, yields = Res.Timber, doneOn = kept(today, start, 23, 92, run = 17, andToday = true)),
            Habit("run", "Run", Schedule.TimesPerWeek(3), goal = Goal.Exercise, yields = Res.Timber, doneOn = weekly(today, 120, 24, setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY))),
            Habit("read", "Read 20 pages", goal = Goal.Study, grown = 3, yields = Res.Food, doneOn = kept(today, start, 25, 90, run = 12)),
            Habit("journal", "Write three lines", Schedule.TimesPerWeek(4), goal = Goal.Other, yields = Res.Food, doneOn = weekly(today, 100, 26, setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY, DayOfWeek.SUNDAY))),
            Habit("cook", "Cook at home", Schedule.TimesPerWeek(5), yields = Res.Food, grown = 1, doneOn = weekly(today, 130, 27, setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.SUNDAY))),
            Habit("screens", "No screens after 22:00", yields = Res.Timber, doneOn = kept(today, 90, 28, 78, run = 3)),
        ).map { it.copy(askedOn = today.minusDays(6)) }

        val all = setOf("den", "mill", "ford", "hill", "abbey", "varn", "reeds", "farmstead", "causeway", "chapel", "stilts", "nest")
        return finish(
            p, today, now, habits,
            store = Stock(food = 1240, timber = 1700, iron = 146, embers = 212),
            army = mapOf(
                Troop.Warden to 8, Troop.Archer to 8, Troop.Shield to 2, Troop.Slinger to 4,
                Troop.Rider to 4, Troop.Wisp to 3, Troop.Ram to 2,
            ),
            troopLevels = mapOf(
                Troop.Warden to 4, Troop.Archer to 4, Troop.Rider to 4, Troop.Wisp to 3,
                Troop.Ram to 2, Troop.Shield to 3, Troop.Slinger to 3,
            ),
            taken = all,
            stars = all.associateWith { 3 } + mapOf("varn" to 2, "nest" to 2, "camp" to 3, "bogcamp" to 3),
            outposts = setOf("varn", "stilts"),
            banners = 71,
            spells = mapOf(Spell.Rally to 1, Spell.Burst to 2, Spell.Lift to 1),
            levels = mapOf(bell.id to 5),
            raised = mapOf(Goal.Sleep to 2, Goal.Exercise to 1, Goal.Study to 3),
        )
    }

    /** Buildings, walls and traps, in the order they are laid. */
    private class Plan {
        val buildings = mutableListOf<Building>()
        val walls = LinkedHashMap<Pair<Int, Int>, Wall>()
        val traps = mutableListOf<Trap>()

        fun b(kind: Kind, level: Int, x: Int, z: Int): Building = Building(buildings.size + 1, kind, level, x, z).also { buildings += it }

        /** A tile of wall; a later call on the same tile sets its level. */
        fun wall(level: Int, x: Int, z: Int) { walls[x to z] = Wall(x, z, level) }

        fun line(level: Int, x0: Int, z0: Int, x1: Int, z1: Int) {
            for ((x, z) in Walls.line(x0 to z0, x1 to z1)) wall(level, x, z)
        }

        /** The square of wall from [lo] to [hi] on both axes. */
        fun ring(level: Int, lo: Int, hi: Int) {
            line(level, lo, lo, hi, lo)
            line(level, lo, hi, hi, hi)
            line(level, lo, lo, lo, hi)
            line(level, hi, lo, hi, hi)
        }

        fun trap(kind: TrapKind, x: Int, z: Int) { traps += Trap(x, z, kind) }
    }

    /**
     * The village round [p] with its habits and their history. Goal buildings that level by days
     * kept take the level their days give; [levels] sets the rest, such as one raised with embers.
     */
    private fun finish(
        p: Plan,
        today: LocalDate,
        now: Long,
        habits: List<Habit>,
        store: Stock,
        army: Map<Troop, Int>,
        troopLevels: Map<Troop, Int>,
        taken: Set<String>,
        stars: Map<String, Int>,
        banners: Int,
        outposts: Set<String> = emptySet(),
        spells: Map<Spell, Int> = emptyMap(),
        levels: Map<Int, Int> = emptyMap(),
        raised: Map<Goal, Int> = emptyMap(),
        sites: List<Construction> = emptyList(),
        queues: Map<Kind, Queue> = emptyMap(),
    ): GameState {
        val days = habits.flatMap { it.doneOn }.toSortedSet()
        val goals = Goal.entries.mapNotNull { g ->
            val kept = habits.filter { it.goal == g }.flatMap { it.doneOn }.toSet()
            if (kept.isEmpty()) null else g to GoalDays(kept.size, kept.max(), raised[g] ?: 0)
        }.toMap()
        val buildings = p.buildings.map { b -> levels[b.id]?.let { b.copy(level = it) } ?: b }
        val s = GameState(
            habits = habits,
            activeDays = days,
            store = store,
            buildings = buildings,
            army = army,
            troopLevels = troopLevels,
            taken = taken,
            outposts = outposts,
            stars = stars,
            goals = goals,
            defendedOn = today.minusDays(1),
            banners = banners,
            nextId = buildings.size + 1,
            sites = sites,
            clock = now,
            walls = p.walls.values.toList(),
            spells = spells,
            traps = p.traps.toList(),
            hints = Hint.entries.toSet(),
            queues = queues,
            trainedAt = now,
        )
        val steady = days.filter { Keeper.steady(s, it) }
        return Goals.levelUp(s).copy(
            steady = Steady(steady.size, steady.maxOrNull()),
            // One gift per full day, all opened, so the animals they brought walk about.
            gifts = Gifts(steady.size, steady.size, steady.maxOrNull()),
            // This week's chronicle counts as read, so no card covers the village.
            ledger = Ledger(Chronicle.mondayOf(today), buildings.associate { it.id to it.level }, taken, banners),
        )
    }

    /** A number from 0 to 99 that stays the same for the same habit and day. */
    private fun roll(seed: Int, back: Int): Int = Math.floorMod((seed * 73_856_093) xor (back * 19_349_663) xor (seed * back * 83_492_791), 100)

    /**
     * Days a daily habit was kept over the [span] days before [today]: the last [run] all kept, the
     * rest on about [percent] in a hundred. [andToday] keeps today too.
     */
    private fun kept(today: LocalDate, span: Int, seed: Int, percent: Int, run: Int, andToday: Boolean = false): Set<LocalDate> =
        (1..span).filter { it <= run || roll(seed, it) < percent }.map { today.minusDays(it.toLong()) }.toSet() +
            if (andToday) setOf(today) else emptySet()

    /** Days a weekly habit was kept over the [span] days before today: on its [days], now and then missing one. */
    private fun weekly(today: LocalDate, span: Int, seed: Int, days: Set<DayOfWeek>): Set<LocalDate> =
        (1..span).map { today.minusDays(it.toLong()) }.filter { it.dayOfWeek in days && roll(seed, it.dayOfYear) < 88 }.toSet()
}
