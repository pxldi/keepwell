package app.keepwell.core

import kotlinx.serialization.Serializable

/**
 * A resource. Four, as in Clash of Clans: timber builds (its gold), food feeds the army and the
 * forge (its elixir), iron only comes from war (its dark elixir), and embers come from kept days,
 * focus and timed habits (its gems). Habits pay food or timber. The names are part of the save format.
 * Save version 5 and older had eight: also stone, lore, relics, and work where embers are now ([Save.RESOURCES]).
 */
@Serializable
enum class Res(val label: String) {
    Food("dew"), Timber("gold"), Iron("iron"), Embers("embers");

    companion object {
        /** What a habit can yield. */
        val FromHabits = listOf(Food, Timber)
    }
}

/** An amount of every resource. Used for the store, for costs and for spoils. */
@Serializable
data class Stock(
    val food: Int = 0,
    val timber: Int = 0,
    val iron: Int = 0,
    val embers: Int = 0,
) {
    operator fun get(r: Res): Int = when (r) {
        Res.Food -> food
        Res.Timber -> timber
        Res.Iron -> iron
        Res.Embers -> embers
    }

    operator fun plus(o: Stock) = Stock(food + o.food, timber + o.timber, iron + o.iron, embers + o.embers)
    operator fun minus(o: Stock) = Stock(food - o.food, timber - o.timber, iron - o.iron, embers - o.embers)

    /** [n] times this amount. */
    operator fun times(n: Int) = Stock(food * n, timber * n, iron * n, embers * n)

    /** Every amount scaled and rounded down. */
    fun share(f: Float) = Stock((food * f).toInt(), (timber * f).toInt(), (iron * f).toInt(), (embers * f).toInt())

    fun covers(cost: Stock): Boolean = Res.entries.all { this[it] >= cost[it] }

    /** The resources in this amount that are not zero, in display order. */
    val parts: List<Pair<Res, Int>> get() = Res.entries.map { it to this[it] }.filter { it.second != 0 }

    val isEmpty: Boolean get() = parts.isEmpty()

    companion object {
        fun of(r: Res, n: Int) = when (r) {
            Res.Food -> Stock(food = n)
            Res.Timber -> Stock(timber = n)
            Res.Iron -> Stock(iron = n)
            Res.Embers -> Stock(embers = n)
        }
    }
}

/** "40 gold, 20 dew". */
fun Stock.describe(): String = parts.joinToString(", ") { (r, n) -> "$n ${r.label}" }

/** [word] after "a" or "an", by its first letter: "an ember shrine", "a farm". */
fun aOrAn(word: String): String = (if (word.firstOrNull()?.lowercaseChar() in "aeiou".toSet()) "an " else "a ") + word

/** One level of a building: what it costs to reach and what it gives. */
data class Level(
    val cost: Stock,
    val hp: Int,
    /** What a production building yields on each active day. */
    val yields: Stock = Stock(),
    /** Army space an army camp adds. */
    val space: Int = 0,
    /** A tower's shot. */
    val damage: Int = 0,
    /** A mortar's shot lands on every raider on foot within this many tiles of where it falls. */
    val splash: Float = 0f,
    /** Active days needed before the hall can reach this level. */
    val activeDays: Int = 0,
    /** How long the builders take, in minutes of real time. Focus makes them faster. */
    val minutes: Int = 0,
    /** What the store can hold more because this building stands ([Storage]). */
    val holds: Stock = Stock(),
    /** Clay brutes of a patrol post that walk round it and fight in every defence ([Patrol]). */
    val patrol: Int = 0,
)

/**
 * A kind of building. [size] is its square footprint in tiles. [counts] and [maxLevel] are per Hearth
 * level (index 0 is level 1). The serial names are part of the save format.
 */
@Serializable
enum class Kind(
    val label: String,
    val size: Int,
    val counts: List<Int>,
    val maxLevel: List<Int>,
    val levels: List<Level>,
    val blurb: String,
) {
    Hall(
        "Hearth", 3, listOf(1, 1, 1, 1, 1), listOf(1, 2, 3, 4, 5),
        // The Hearth holds a little of everything; storages hold the rest ([Storage]). From Flame on, a
        // level costs more than the level before holds alone, so that Hearth upgrade waits for storage.
        listOf(
            Level(Stock(), 500, holds = Stock(food = 200, timber = 200, iron = 20, embers = 60)),
            Level(Stock(timber = 200, embers = 25), 700, activeDays = 6, minutes = 240, holds = Stock(food = 250, timber = 250, iron = 40, embers = 80)),
            Level(Stock(timber = 340, embers = 35), 900, activeDays = 18, minutes = 480, holds = Stock(food = 280, timber = 280, iron = 60, embers = 100)),
            Level(Stock(timber = 520, iron = 35, embers = 50), 1100, activeDays = 45, minutes = 720, holds = Stock(food = 300, timber = 300, iron = 80, embers = 120)),
            // Blaze, the second content drop (docs/CONTENT.md).
            Level(Stock(timber = 780, iron = 70, embers = 65), 1300, activeDays = 72, minutes = 960, holds = Stock(food = 320, timber = 320, iron = 100, embers = 150)),
        ),
        "Each level opens new buildings and holds more of every resource.",
    ),
    House(
        "House", 2, listOf(1, 2, 3, 4, 4), listOf(1, 2, 3, 4, 4),
        listOf(
            Level(Stock(embers = 30), 120, minutes = 10),
            Level(Stock(embers = 60), 160, minutes = 60),
            Level(Stock(embers = 100), 200, minutes = 180),
            Level(Stock(embers = 150), 240, minutes = 300),
        ),
        "Each house gives one builder. Each level makes every builder faster.",
    ),
    Camp(
        "Army camp", 3, listOf(1, 2, 3, 4, 4), listOf(1, 2, 3, 3, 3),
        listOf(
            Level(Stock(food = 35), 160, space = 6, minutes = 10),
            Level(Stock(food = 220), 220, space = 8, minutes = 60),
            Level(Stock(food = 500), 280, space = 10, minutes = 180),
        ),
        "Holds the army. Troops you train wait here until you send them out.",
    ),
    Farm(
        "Dew catcher", 2, listOf(2, 3, 4, 4, 4), listOf(1, 2, 3, 3, 4),
        listOf(
            Level(Stock(timber = 45), 100, yields = Stock(food = 12), minutes = 5),
            Level(Stock(timber = 170), 130, yields = Stock(food = 20), minutes = 45),
            Level(Stock(timber = 400), 160, yields = Stock(food = 30), minutes = 150),
            Level(Stock(timber = 620), 190, yields = Stock(food = 42), minutes = 480),
        ),
        "Adds dew to each day's harvest.",
    ),
    Lumber(
        "Gold mine", 2, listOf(2, 3, 5, 5, 5), listOf(1, 2, 3, 3, 4),
        listOf(
            Level(Stock(food = 45), 100, yields = Stock(timber = 18), minutes = 5),
            Level(Stock(food = 170), 130, yields = Stock(timber = 30), minutes = 45),
            Level(Stock(food = 400), 160, yields = Stock(timber = 45), minutes = 150),
            Level(Stock(food = 620), 190, yields = Stock(timber = 62), minutes = 480),
        ),
        "Adds gold to each day's harvest.",
    ),
    Barracks(
        "Workshop", 2, listOf(1, 1, 1, 1, 1), listOf(1, 2, 3, 3, 3),
        listOf(
            Level(Stock(food = 30), 150, minutes = 10),
            Level(Stock(food = 240), 200, minutes = 60),
            Level(Stock(food = 460), 240, minutes = 180),
        ),
        "Trains clay brutes and wicker archers. Bark shields at level 2, slingers at level 3.",
    ),
    Tower(
        "Tower", 1, listOf(1, 2, 4, 5, 6), listOf(1, 2, 3, 4, 4),
        listOf(
            Level(Stock(timber = 130), 150, damage = 10, minutes = 15),
            Level(Stock(timber = 230), 200, damage = 14, minutes = 60),
            Level(Stock(timber = 440), 260, damage = 18, minutes = 180),
            Level(Stock(timber = 580), 320, damage = 22, minutes = 300),
        ),
        "Shoots raiders when you defend.",
    ),
    Mortar(
        "Ember mortar", 2, listOf(0, 0, 0, 0, 1), listOf(0, 0, 0, 0, 1),
        listOf(Level(Stock(timber = 360, iron = 40), 400, damage = 26, splash = 1.2f, minutes = 720)),
        "Fires embers a long way. Each hits every raider on foot where it lands, but not close by.",
    ),
    AirPost(
        "Air post", 1, listOf(0, 1, 1, 2, 2), listOf(0, 1, 2, 3, 3),
        listOf(
            Level(Stock(timber = 160), 160, damage = 16, minutes = 30),
            Level(Stock(timber = 340), 210, damage = 22, minutes = 120),
            Level(Stock(timber = 540), 270, damage = 28, minutes = 240),
        ),
        "A big crossbow. It shoots only fliers, further and faster than a tower.",
    ),
    // Opens at Flame, once the defence brings hurlers that outrange the towers. Its troops are its
    // own, not the camps' ([Patrol]): a clay brute and a wicker archer, stronger at each level.
    PatrolPost(
        "Patrol post", 2, listOf(0, 0, 0, 1, 1), listOf(0, 0, 0, 2, 3),
        listOf(
            Level(Stock(food = 420, iron = 15), 240, patrol = 2, minutes = 240),
            Level(Stock(food = 620, iron = 30), 300, patrol = 2, minutes = 420),
            Level(Stock(food = 820, iron = 50), 360, patrol = 2, minutes = 720),
        ),
        "A clay brute and a wicker archer walk round it and fight in every defence. They are back after each one, held or lost. Each level makes them stronger.",
    ),
    Forge(
        "Forge", 2, listOf(0, 1, 1, 1, 1), listOf(0, 1, 2, 2, 2),
        listOf(
            Level(Stock(food = 200), 180, minutes = 90, holds = Stock(iron = 30)),
            Level(Stock(food = 400), 220, minutes = 180, holds = Stock(iron = 60)),
        ),
        "Opens troop research, paid in iron. It holds iron too.",
    ),
    Watermill(
        "Watermill", 2, listOf(0, 1, 1, 1, 1), listOf(0, 1, 1, 1, 1),
        listOf(Level(Stock(food = 180, iron = 20), 160, minutes = 120)),
        "Dew catchers make 50% more dew.",
    ),
    Shrine(
        "Ember shrine", 2, listOf(0, 1, 1, 1, 1), listOf(0, 1, 2, 3, 3),
        listOf(
            Level(Stock(food = 200), 150, minutes = 60),
            Level(Stock(food = 380), 190, minutes = 180),
            Level(Stock(food = 580), 230, minutes = 360),
        ),
        "Brews spells from embers: a rally horn, an ember burst at level 2, a fog lift at level 3. Each is used once.",
    ),
    Stoneworks(
        "Stoneworks", 2, listOf(0, 1, 1, 1, 1), listOf(0, 1, 1, 1, 2),
        listOf(
            Level(Stock(food = 240, iron = 10), 200, minutes = 90),
            Level(Stock(food = 620, iron = 45), 260, minutes = 480),
        ),
        "Trains moss colossi, and stone rams at level 2.",
    ),
    Loft(
        "Lantern loft", 2, listOf(0, 0, 0, 1, 1), listOf(0, 0, 0, 1, 1),
        listOf(Level(Stock(food = 580, iron = 65), 200, minutes = 240)),
        "Trains lantern wisps, fliers that heal troops near them.",
    ),
    Granary(
        "Dew basin", 2, listOf(1, 1, 1, 2, 2), listOf(1, 2, 3, 4, 4),
        listOf(
            Level(Stock(timber = 60), 140, minutes = 5, holds = Stock(food = 150)),
            Level(Stock(timber = 150), 180, minutes = 45, holds = Stock(food = 300)),
            Level(Stock(timber = 260), 220, minutes = 150, holds = Stock(food = 500)),
            Level(Stock(timber = 420), 260, minutes = 360, holds = Stock(food = 750)),
        ),
        "Holds more dew.",
    ),
    TimberYard(
        "Gold vault", 2, listOf(1, 1, 1, 2, 2), listOf(1, 2, 3, 4, 4),
        listOf(
            Level(Stock(food = 60), 140, minutes = 5, holds = Stock(timber = 150)),
            Level(Stock(food = 150), 180, minutes = 45, holds = Stock(timber = 300)),
            Level(Stock(food = 260), 220, minutes = 150, holds = Stock(timber = 500)),
            Level(Stock(food = 420), 260, minutes = 360, holds = Stock(timber = 750)),
        ),
        "Holds more gold.",
    ),
    EmberChest(
        "Ember chest", 1, listOf(0, 1, 1, 1, 1), listOf(0, 1, 2, 3, 4),
        listOf(
            Level(Stock(timber = 100), 120, minutes = 20, holds = Stock(embers = 60)),
            Level(Stock(timber = 200), 150, minutes = 90, holds = Stock(embers = 120)),
            Level(Stock(timber = 320), 180, minutes = 240, holds = Stock(embers = 200)),
            Level(Stock(timber = 450), 210, minutes = 480, holds = Stock(embers = 300)),
        ),
        "Holds more embers.",
    ),

    // Goal buildings come with a habit's goal, not from the build list ([Goals]). Their cost is in
    // embers and is only paid when a timed habit serves the goal; otherwise they level by days kept.
    BellTower(
        "Bell tower", 2, listOf(1, 1, 1, 1, 1), Goals.MAX_LEVEL,
        listOf(Level(Stock(), 160), Level(Stock(embers = 36), 200), Level(Stock(embers = 90), 240), Level(Stock(embers = 150), 280), Level(Stock(embers = 230), 320)),
        "Grows with your sleep habit. Towers hit harder in a defence.",
    ),
    TrainingYard(
        "Training yard", 2, listOf(1, 1, 1, 1, 1), Goals.MAX_LEVEL,
        listOf(Level(Stock(), 150), Level(Stock(embers = 36), 190), Level(Stock(embers = 90), 230), Level(Stock(embers = 150), 270), Level(Stock(embers = 230), 310)),
        "Grows with your exercise habit. Troops get more health.",
    ),
    Scriptorium(
        "Scriptorium", 2, listOf(1, 1, 1, 1, 1), Goals.MAX_LEVEL,
        listOf(Level(Stock(), 140), Level(Stock(embers = 36), 170), Level(Stock(embers = 90), 200), Level(Stock(embers = 150), 230), Level(Stock(embers = 230), 260)),
        "Grows with your study habit. Forge research costs less.",
    ),
    StandingStone(
        "Standing stone", 1, listOf(1, 1, 1, 1, 1), Goals.MAX_LEVEL,
        listOf(Level(Stock(), 200), Level(Stock(embers = 36), 260), Level(Stock(embers = 90), 320), Level(Stock(embers = 150), 380), Level(Stock(embers = 230), 440)),
        "Grows with a habit of any other goal. Harvest and tribute are bigger.",
    ),
}

/**
 * Building work in progress. A new building stands as a site at [x], [z] and does nothing until it
 * is done; an upgrade ([upgrade] true, [id] the building's) leaves the building working at its old
 * level. [left] is build time still to go, in milliseconds.
 */
@Serializable
data class Construction(
    val id: Int,
    val kind: Kind,
    val level: Int,
    val x: Int,
    val z: Int,
    val left: Long,
    val upgrade: Boolean = false,
    /** Build time in milliseconds when it differs from the level's, as for the tour's quick first build. */
    val length: Long? = null,
) {
    val total: Long get() = length ?: (kind.levels[level - 1].minutes * 60_000L)
    val progress: Float get() = if (total <= 0L) 1f else (1f - left.toFloat() / total).coerceIn(0f, 1f)
}

/** A placed building. [x] and [z] are its corner tile; it covers [Kind.size] tiles each way. */
@Serializable
data class Building(val id: Int, val kind: Kind, val level: Int, val x: Int, val z: Int) {
    val cx: Float get() = x + kind.size / 2f
    val cz: Float get() = z + kind.size / 2f
    val spec: Level get() = kind.levels[level - 1]
}

/** One tile of wall. A wall joins its neighbours into a line; [level] is its material. */
@Serializable
data class Wall(val x: Int, val z: Int, val level: Int = 1)

/** What one level of wall is called, costs per tile and how much it takes to break. */
data class WallLevel(val label: String, val cost: Stock, val hp: Int)

/**
 * Walls as in Clash of Clans: laid a tile at a time in lines, built at once without builders, and
 * upgraded tile by tile or a whole row at a time. Raiders walk round them or break through.
 */
object Walls {
    val LEVELS = listOf(
        WallLevel("Timber palisade", Stock(timber = 6), 260),
        WallLevel("Stone wall", Stock(timber = 12), 520),
        WallLevel("Dressed stone wall", Stock(timber = 20, iron = 1), 900),
        WallLevel("Marble wall", Stock(timber = 30, iron = 2), 1300),
    )

    /** How many tiles of wall each Hearth level allows. */
    val COUNTS = listOf(16, 36, 60, 80, 100)

    /** The best wall level each Hearth level allows. */
    val MAX_LEVEL = listOf(1, 2, 3, 4, 4)

    fun max(s: GameState) = COUNTS[(Village.hearth(s) - 1).coerceIn(0, COUNTS.lastIndex)]

    fun maxLevel(s: GameState) = MAX_LEVEL[(Village.hearth(s) - 1).coerceIn(0, MAX_LEVEL.lastIndex)]

    fun at(s: GameState, x: Int, z: Int): Wall? = s.walls.firstOrNull { it.x == x && it.z == z }

    /** The tiles from [a] to [b] in a straight line along whichever axis they are further apart on. */
    fun line(a: Pair<Int, Int>, b: Pair<Int, Int>): List<Pair<Int, Int>> {
        val (ax, az) = a
        val (bx, bz) = b
        return if (kotlin.math.abs(bx - ax) >= kotlin.math.abs(bz - az)) {
            (if (ax <= bx) ax..bx else ax downTo bx).map { it to az }
        } else {
            (if (az <= bz) az..bz else az downTo bz).map { ax to it }
        }
    }

    /** True when a wall could stand on ([x], [z]): on open ground and clear of everything. */
    fun free(s: GameState, x: Int, z: Int): Boolean = Village.fits(s, 1, x, z)

    /** What new wall on [tiles] costs: every tile not yet walled, at level 1. */
    fun cost(s: GameState, tiles: List<Pair<Int, Int>>): Stock {
        var total = Stock()
        repeat(tiles.count { (x, z) -> at(s, x, z) == null }) { total += LEVELS[0].cost }
        return total
    }

    /** Why wall cannot go on [tiles], or null when it can. Tiles that already have wall are skipped. */
    fun blockedLine(s: GameState, tiles: List<Pair<Int, Int>>): String? {
        val new = tiles.filter { (x, z) -> at(s, x, z) == null }
        return when {
            new.isEmpty() -> "There is wall there already"
            new.any { (x, z) -> !free(s, x, z) } -> "Something is in the way"
            s.walls.size + new.size > max(s) -> {
                val left = max(s) - s.walls.size
                if (left <= 0) "All ${max(s)} wall tiles laid for now" else "Only $left more wall tiles for now"
            }
            !s.store.covers(cost(s, tiles)) -> "Not enough for ${new.size} tiles"
            else -> null
        }
    }

    /**
     * The straight run of wall through ([x], [z]) at that tile's level, along x and along z. Upgrading
     * a row upgrades these.
     */
    fun row(s: GameState, x: Int, z: Int): List<Wall> {
        val w = at(s, x, z) ?: return emptyList()
        val run = mutableListOf(w)
        for ((dx, dz) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
            var i = 1
            while (true) {
                val n = at(s, x + dx * i, z + dz * i) ?: break
                if (n.level != w.level) break
                run += n
                i++
            }
        }
        return run
    }

    /** Why [walls] cannot go up a level now, or null. Costs are checked apart. */
    fun blockedUpgrade(s: GameState, walls: List<Wall>): String? = when {
        walls.isEmpty() -> "No wall there"
        walls.any { it.level >= LEVELS.size } -> "Highest level"
        walls.any { it.level >= maxLevel(s) } -> "Upgrade the Hearth first"
        else -> null
    }

    fun upgradeCost(walls: List<Wall>): Stock {
        var total = Stock()
        for (w in walls) if (w.level < LEVELS.size) total += LEVELS[w.level].cost
        return total
    }
}

/** Forge research for the troops the campaign was paced with: food and iron to reach levels 2, 3 and 4. */
val BASE_RESEARCH = listOf(Stock(food = 40, iron = 20), Stock(food = 80, iron = 40), Stock(food = 130, iron = 50))

/**
 * A troop, trained at its [building] once that building reaches [level]. The serial names are part
 * of the save format. [research] is what the forge asks to take it to levels 2, 3 and 4. The troops
 * the campaign was paced with share one ladder; the shield and the slinger come later and lean on
 * timber, so they leave the campaign's iron. [seconds] is how long one takes to train ([Training]).
 */
@Serializable
enum class Troop(
    val label: String,
    val plural: String,
    val unit: UnitKind,
    val cost: Stock,
    val space: Int,
    val building: Kind,
    val level: Int,
    val seconds: Int,
    val research: List<Stock> = BASE_RESEARCH,
) {
    Warden("clay brute", "clay brutes", UnitKind.Warden, Stock(food = 12), 1, Kind.Barracks, 1, 300),
    Archer("wicker archer", "wicker archers", UnitKind.Archer, Stock(food = 12, timber = 6), 1, Kind.Barracks, 1, 360),
    Shield(
        "bark shield", "bark shields", UnitKind.Shield, Stock(food = 22, timber = 8), 2, Kind.Barracks, 2, 600,
        research = listOf(Stock(food = 30, timber = 30, iron = 8), Stock(food = 60, timber = 60, iron = 20), Stock(food = 100, timber = 90, iron = 35)),
    ),
    Slinger(
        "wicker slinger", "wicker slingers", UnitKind.Slinger, Stock(food = 14, timber = 10), 1, Kind.Barracks, 3, 420,
        research = listOf(Stock(food = 25, timber = 40, iron = 10), Stock(food = 50, timber = 70, iron = 22), Stock(food = 90, timber = 100, iron = 38)),
    ),
    Rider("moss colossus", "moss colossi", UnitKind.Rider, Stock(food = 25, iron = 2), 2, Kind.Stoneworks, 1, 900),
    Wisp("lantern wisp", "lantern wisps", UnitKind.Wisp, Stock(food = 28), 2, Kind.Loft, 1, 1080),
    Ram("stone ram", "stone rams", UnitKind.Ram, Stock(food = 30, timber = 20, iron = 2), 3, Kind.Stoneworks, 2, 1320);

    /** The first Hearth level at which [building] may reach [level]. */
    val hearth: Int get() = building.maxLevel.indexOfFirst { it >= level } + 1
}

/**
 * What fights, on either side. [range] is from the edge of the target; [speed] is tiles per second.
 * [prefersDefence] units go for towers first.
 */
enum class UnitKind(
    val label: String,
    val plural: String,
    val hp: Int,
    val damage: Int,
    val range: Float,
    val cooldown: Float,
    val speed: Float,
    val ranged: Boolean = false,
    val prefersDefence: Boolean = false,
    /** How far the body reaches from its centre; a blow lands from that far out. */
    val girth: Float = 0.25f,
    /** Foes within this many tiles stand in its fog, which slows them ([Battle.FOG_SLOW]). */
    val aura: Float = 0f,
    /** One of a kind, at the end of a campaign. */
    val boss: Boolean = false,
    /** How many foes one blow hits: the target and others standing close to it. */
    val cleave: Int = 1,
    /** Flies: walls do not stop it, and only ranged fighters and towers can hit it. */
    val flies: Boolean = false,
    /** Seconds a hit of its web slows the foe it lands on ([Battle.FOG_SLOW]). */
    val web: Float = 0f,
    /** Instead of fighting, it mends allies within [range] by this much on every beat of [cooldown]. */
    val heals: Int = 0,
    /** Every [Battle.BROOD_EVERY] seconds it calls up this many [Spiderling]s round it. */
    val brood: Int = 0,
    /** Goes for the nearest wall first and hits walls [Battle.RAM_WALL] times as hard. */
    val rams: Boolean = false,
    /** Every [Battle.RALLY_EVERY] seconds it heals and speeds up the allies within this many tiles. */
    val rally: Float = 0f,
    /** Towers in reach aim at it before anything else, so it soaks their fire for the troops behind. */
    val draws: Boolean = false,
    /** Its blows on fliers do this many times their damage. */
    val vsAir: Float = 1f,
    /**
     * Blows itself up on the first wall it reaches: every wall tile within this many tiles takes
     * [Battle.BURST_WALL] times its damage, and it falls.
     */
    val bursts: Float = 0f,
) {
    Warden("Clay brute", "clay brutes", 120, 9, 0.6f, 1.0f, 1.3f),
    Archer("Wicker archer", "wicker archers", 64, 8, 3.8f, 1.1f, 1.3f, ranged = true),
    Rider("Moss colossus", "moss colossi", 300, 20, 0.7f, 1.2f, 2.6f, prefersDefence = true),
    Wolf("Fog wolf", "fog wolves", 60, 9, 0.5f, 0.8f, 2.2f),
    Bandit("Rot imp", "rot imps", 100, 12, 0.6f, 1.0f, 1.3f),
    Bowman("Bog slinger", "bog slingers", 56, 10, 3.6f, 1.2f, 1.2f, ranged = true),
    Guard("Mire troll", "mire trolls", 180, 14, 0.6f, 1.0f, 1.1f),
    // Knight's label was "Blight king" until the Blight King became the boss; enum names are kept.
    Knight("Blight champion", "blight champions", 320, 22, 0.7f, 1.2f, 1.5f, cleave = 3),
    BlightKing("the Blight King", "Blight Kings", 800, 36, 0.9f, 1.6f, 0.9f, girth = 0.55f, aura = 2.6f, boss = true, cleave = 4),
    Spider("Bog spider", "bog spiders", 90, 6, 2.2f, 1.4f, 1.8f, ranged = true, web = 3f),
    Bats("Bat swarm", "bat swarms", 70, 7, 0.4f, 0.7f, 2.4f, flies = true),
    Wisp("Lantern wisp", "lantern wisps", 110, 0, 1.6f, 1.0f, 1.4f, flies = true, heals = 10),
    Spiderling("Bog spiderling", "bog spiderlings", 40, 5, 0.4f, 0.8f, 2.0f, girth = 0.18f),
    MireMother("the Mire Mother", "Mire Mothers", 1100, 22, 2.4f, 1.5f, 0.7f, ranged = true, web = 3f, girth = 0.6f, boss = true, brood = 2),
    Ram("Stone ram", "stone rams", 480, 16, 0.6f, 1.5f, 1.1f, girth = 0.35f, rams = true),
    /** The hero ([Keeper]). He grows with steady days, never with resources. */
    Keeper("the Keeper", "Keepers", 300, 15, 0.6f, 1.0f, 1.4f, girth = 0.3f, rally = 3f),
    Shield("Bark shield", "bark shields", 340, 7, 0.6f, 1.1f, 1.15f, girth = 0.3f, draws = true),
    Slinger("Wicker slinger", "wicker slingers", 70, 11, 4.4f, 1.3f, 1.3f, ranged = true, vsAir = 2f),
    // The daily defence's answers to a village that leans on one kind of defence: sappers open the
    // walls and are best met by traps and the mortar; hurlers outrange towers.
    Sapper("Rot sapper", "rot sappers", 80, 20, 0.4f, 1.0f, 1.9f, rams = true, bursts = 1.1f),
    Hurler("Bog hurler", "bog hurlers", 150, 26, 6.2f, 2.6f, 0.9f, ranged = true, prefersDefence = true, girth = 0.3f),
}

/** The numbers for the village. Pure, so they can be tuned and tested without a device. */
object Village {
    /**
     * The village is a square of this many tiles. It is far bigger than the buildings need, so they
     * stand apart on open grass as in Clash of Clans. The blight fog covers the edge of it, and each
     * Hearth level pushes the fog back ([OPEN]). Save version 1 used 16 and versions 2 and 3 used 24.
     */
    const val SIZE = 32

    /** How many tiles across the fog leaves open at each Hearth level. Later levels add to the list, up to [SIZE]. */
    val OPEN = listOf(20, 22, 24, 24, 24)

    fun open(level: Int) = OPEN[(level - 1).coerceIn(0, OPEN.lastIndex)]

    /** The first open tile on each axis at [level]; the open square ends before [openEnd]. */
    fun openStart(level: Int) = (SIZE - open(level)) / 2

    fun openEnd(level: Int) = openStart(level) + open(level)

    /** True when a [size] square at ([x], [z]) lies wholly on open ground, out of the fog. */
    fun inOpen(s: GameState, size: Int, x: Int, z: Int): Boolean {
        val lo = openStart(hearth(s))
        val hi = openEnd(hearth(s))
        return x >= lo && z >= lo && x + size <= hi && z + size <= hi
    }

    /** Tiles of grass [freeSpot] tries to leave between a new building and its neighbours. */
    const val GAP = 1

    /** Army space before any camp: a few troops can stand round the Hearth. */
    const val BASE_SPACE = 4

    /** How much faster every builder works for each house level above the first, in percent. */
    const val HOUSE_SPEED = 5

    /** Hit points and damage for troop levels 1 to 3. */
    val LEVEL_MULT = listOf(1f, 1.3f, 1.6f, 1.9f)

    /** Hit points and damage for raiders by level. Level 4 raiders guard the Drowned Marsh. */
    val FOE_MULT = listOf(1f, 1.3f, 1.6f, 2.5f)

    /** What the forge asks to take troop [t] from level [now] to the next, before the scriptorium's share. */
    fun research(t: Troop, now: Int): Stock = t.research[now - 1]

    /** What the forge asks [s] to take troop [t] from level [now] to the next: the cost less what the scriptorium takes off ([Goals.research]). */
    fun research(s: GameState, t: Troop, now: Int): Stock = Goals.research(s, research(t, now))

    /**
     * What stops research of troop [t] beyond level [now] other than its cost, or null. A level 2
     * forge teaches up to level 3; level 4 needs no new forge but opens at Flame, so the marsh has
     * a goal on the way.
     */
    fun researchGate(s: GameState, t: Troop, now: Int): String? {
        val forge = level(s, Kind.Forge)
        return when {
            now >= LEVEL_MULT.size -> "Highest level"
            hearth(s) < t.hearth -> "Opens at ${hearthTitle(t.hearth)}"
            forge < minOf(now, 2) -> if (forge == 0) "Build a forge first" else "Needs forge level ${minOf(now, 2)}"
            now >= 3 && hearth(s) < 4 -> "Level 4 opens at ${hearthTitle(4)}"
            else -> null
        }
    }

    /** One name per Hearth level. Each content drop adds a level and its name. */
    val HEARTH_NAMES = listOf("Spark", "Kindling", "Ember", "Flame", "Blaze", "Bonfire", "Beacon", "Pyre", "Furnace", "Hearthfire", "Sunfire", "Starfire")

    /** The Hearth's level, which sets what the village may build. */
    fun hearth(s: GameState): Int = s.buildings.firstOrNull { it.kind == Kind.Hall }?.level ?: 1

    fun hearthName(level: Int) = HEARTH_NAMES[(level - 1).coerceIn(0, HEARTH_NAMES.lastIndex)]

    /** "Hearth 3 · Ember". */
    fun hearthTitle(level: Int) = "Hearth $level · ${hearthName(level)}"

    /** Buildings of [k], sites of new ones included. */
    fun count(s: GameState, k: Kind) = s.buildings.count { it.kind == k } + s.sites.count { it.kind == k && !it.upgrade }

    /** Builders work this many times faster while a focus session runs. */
    const val FOCUS_BUILD_SPEED = 5

    /**
     * How many buildings can be under way at once: one per house, and the village's first builder
     * before any house stands. The first house is that builder's home, so it adds none; each house
     * after it brings one more. Houses past what the Hearth level allows (old saves had up to six)
     * give no builder.
     */
    fun builders(s: GameState): Int = maxOf(1, minOf(s.buildings.count { it.kind == Kind.House }, maxCount(s, Kind.House)))

    /**
     * How fast the builders work, in percent of real time before focus: each house level above the
     * first adds [HOUSE_SPEED], counting only the houses that give a builder.
     */
    fun buildPercent(s: GameState): Int = 100 + HOUSE_SPEED *
        s.buildings.filter { it.kind == Kind.House }.map { it.level - 1 }.sortedDescending().take(maxCount(s, Kind.House)).sum()

    /** True once the map has something for the owner: a tower to defend with, troops to send, or a place taken. */
    fun meetsRaiders(s: GameState): Boolean = Defence.blocked(s) == null || s.army.isNotEmpty() || s.stars.isNotEmpty() || s.taken.isNotEmpty()

    /** True once the village has a place for troops. */
    fun meetsArmy(s: GameState): Boolean = s.army.isNotEmpty() || count(s, Kind.Camp) > 0 || count(s, Kind.Barracks) > 0

    fun buildersFree(s: GameState): Int = builders(s) - s.sites.size

    private fun busy(s: GameState) = if (buildersFree(s) <= 0) "All builders busy" else null

    /** Tables per Hearth level end where a kind stops growing; later levels keep the last entry. */
    fun maxCount(s: GameState, k: Kind) = k.counts[(hearth(s) - 1).coerceIn(0, k.counts.lastIndex)]

    fun maxLevel(s: GameState, k: Kind) = k.maxLevel[(hearth(s) - 1).coerceIn(0, k.maxLevel.lastIndex)]

    fun level(s: GameState, k: Kind) = s.buildings.filter { it.kind == k }.maxOfOrNull { it.level } ?: 0

    fun space(s: GameState): Int = BASE_SPACE + s.buildings.filter { it.kind == Kind.Camp }.sumOf { it.spec.space }

    fun used(s: GameState): Int = Troop.entries.sumOf { (s.army[it] ?: 0) * it.space }

    fun ready(s: GameState, t: Troop): Int = s.army[t] ?: 0

    fun troopLevel(s: GameState, t: Troop): Int = s.troopLevels[t] ?: 1

    /** Why the next level of [k] cannot be built or reached, or null when it can. Costs are checked apart. */
    fun blockedBuild(s: GameState, k: Kind): String? = when {
        Goals.goalOf(k) != null -> "Comes with a habit's goal"
        k.counts.all { it == 0 } -> "Not available"
        maxCount(s, k) == 0 -> "Opens at ${hearthTitle(k.counts.indexOfFirst { it > 0 } + 1)}"
        count(s, k) >= maxCount(s, k) -> {
            val next = k.counts.indexOfFirst { it > count(s, k) }
            if (next < 0) "All built" else "More at ${hearthTitle(next + 1)}"
        }
        else -> busy(s) ?: Deeds.blocked(s)
    }

    fun blockedUpgrade(s: GameState, b: Building): String? {
        if (b.level >= b.kind.levels.size) return "Highest level"
        if (s.sites.any { it.upgrade && it.id == b.id }) return "Upgrading"
        if (b.kind == Kind.Hall) {
            val need = b.kind.levels[b.level].activeDays
            if (s.activeDays.size < need) return "Needs $need kept days (${s.activeDays.size})"
            Goals.blockedHearth(s, b.level + 1)?.let { return it }
            // A cost bigger than the store holds could never be saved for, so it names the storage to build.
            Storage.tooBig(s, b.kind.levels[b.level].cost)?.let { return it }
            return busy(s) ?: Deeds.blocked(s)
        }
        Goals.goalOf(b.kind)?.let { return Goals.blockedUpgrade(s, b, it) }
        if (b.level >= maxLevel(s, b.kind)) return "Upgrade the Hearth first"
        Storage.tooBig(s, b.kind.levels[b.level].cost)?.let { return it }
        return busy(s) ?: Deeds.blocked(s)
    }

    /**
     * True when every tile of a [size] square at ([x], [z]) is on open ground and free, ignoring
     * [except]. Buildings that stood before the fog came keep standing; only new spots must be open.
     * With [traps] false a trap does not count, because a patrol walks over one ([Patrol]).
     */
    fun fits(s: GameState, size: Int, x: Int, z: Int, except: Int? = null, traps: Boolean = true): Boolean {
        if (!inOpen(s, size, x, z)) return false
        fun clear(id: Int, bx: Int, bz: Int, bs: Int) = id == except || !(x < bx + bs && bx < x + size && z < bz + bs && bz < z + size)
        return s.buildings.all { clear(it.id, it.x, it.z, it.kind.size) } &&
            s.sites.filter { !it.upgrade }.all { clear(it.id, it.x, it.z, it.kind.size) } &&
            s.walls.none { it.x in x until x + size && it.z in z until z + size } &&
            (!traps || s.traps.none { it.x in x until x + size && it.z in z until z + size }) &&
            s.keepsakes.none { k ->
                val kx = k.x ?: return@none false
                val kz = k.z ?: return@none false
                x < kx + k.kind.size && kx < x + size && z < kz + k.kind.size && kz < z + size
            } &&
            s.cairns.none { c -> x < c.x + Cairns.SIZE && c.x < x + size && z < c.z + Cairns.SIZE && c.z < z + size }
    }

    /** True when a [size] square at ([x], [z]) has [GAP] free tiles round it, the village edge aside. */
    fun roomy(s: GameState, size: Int, x: Int, z: Int): Boolean {
        fun apart(bx: Int, bz: Int, bs: Int) = !(x - GAP < bx + bs && bx < x + size + GAP && z - GAP < bz + bs && bz < z + size + GAP)
        return s.buildings.all { apart(it.x, it.z, it.kind.size) } && s.sites.filter { !it.upgrade }.all { apart(it.x, it.z, it.kind.size) }
    }

    /**
     * The free spot for a new [k] closest to the hall, or null when the village is full. A spot with
     * grass round it wins over a tighter one that is closer.
     */
    fun freeSpot(s: GameState, k: Kind): Pair<Int, Int>? {
        val c = (SIZE - k.size) / 2f
        val lo = openStart(hearth(s))
        val hi = openEnd(hearth(s)) - k.size
        val free = (lo..hi).flatMap { x -> (lo..hi).map { z -> x to z } }
            .filter { (x, z) -> fits(s, k.size, x, z) }
        fun near(p: Pair<Int, Int>) = (p.first - c) * (p.first - c) + (p.second - c) * (p.second - c) + p.first * 0.001f
        return free.filter { (x, z) -> roomy(s, k.size, x, z) }.minByOrNull(::near) ?: free.minByOrNull(::near)
    }

    /**
     * What the Hearth's own garden adds to every day's harvest, so a village with no farm or lumber
     * camp yet, as on the tour, still has income.
     */
    val BASE_HARVEST = Stock(food = 25, timber = 25)

    /**
     * The day's harvest: what the farms, lumber camps and other production buildings yield, the
     * watermill's share and the Hearth's garden. Kept habits bring it in ([Rules.harvestShare]), so
     * every yard built or upgraded raises what each habit brings.
     */
    fun harvest(s: GameState): Stock {
        var total = BASE_HARVEST
        for (b in s.buildings) total += b.spec.yields
        if (s.buildings.any { it.kind == Kind.Watermill }) {
            val food = s.buildings.filter { it.kind == Kind.Farm }.sumOf { it.spec.yields.food }
            total += Stock(food = food / 2)
        }
        return total + total.share(Goals.boost(s))
    }

    /** Tribute from taken places and outposts. It comes in on every active day, habits or not. */
    fun tribute(s: GameState): Stock {
        var total = Stock()
        for (id in s.taken) Campaign.target(id)?.let { total += it.tribute }
        total += Outposts.tribute(s)
        return total + total.share(Goals.boost(s))
    }

    /** What the village yields on a day every habit is kept: the harvest and the tribute. */
    fun dailyYield(s: GameState): Stock = harvest(s) + tribute(s)
}
