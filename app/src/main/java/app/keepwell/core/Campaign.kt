package app.keepwell.core

/**
 * A place on the campaign map. [spoils] is what a full win pays; a partial win pays its share.
 * Taking it (one star or more) adds [tribute] to every active day after. A [repeatable] target is
 * never taken and pays [again] on each later win.
 */
data class Target(
    val id: String,
    val name: String,
    val blurb: String,
    val age: Int,
    val after: String?,
    val sites: List<Site>,
    val posts: List<Post>,
    val spoils: Stock,
    val tribute: Stock = Stock(),
    val repeatable: Boolean = false,
    val again: Stock = Stock(),
    /** Where it sits on the map, in 0..1 of the map's width and height. */
    val mapX: Float,
    val mapY: Float,
    /** What the scouts say about the defence: which troops fit the place. */
    val advice: String = "",
    /** The army that fits: each troop's share of the camp space, in percent. */
    val mix: Map<Troop, Int> = mapOf(Troop.Warden to 60, Troop.Archer to 40),
)

object Campaign {
    private fun hut(x: Float, z: Float) = Site("hut", x, z, 2, 150, label = "Hut")
    private fun tent(x: Float, z: Float) = Site("tent", x, z, 2, 110, label = "Tent")
    private fun palisade(x: Float, z: Float, dmg: Int = 10) = Site("watchtower", x, z, 1, 150, damage = dmg, range = 5f, label = "Watchtower")
    private fun store(x: Float, z: Float) = Site("storehouse", x, z, 2, 200, label = "Storehouse")
    private fun tower(x: Float, z: Float, dmg: Int = 15) = Site("stonetower", x, z, 1, 260, damage = dmg, range = 5.5f, label = "Stone tower")

    /**
     * A square ring of raider wall from tile [lo] to tile [hi] on both axes. Tiles that would touch
     * one of [sites] are left out, so the ring opens where a building stands in it.
     */
    private fun ring(lo: Int, hi: Int, sites: List<Site>): List<Site> =
        (lo..hi).flatMap { x -> (lo..hi).map { x to it } }
            .filter { (x, z) -> x == lo || x == hi || z == lo || z == hi }
            .filter { (x, z) ->
                sites.none { s -> x + 1 > s.x - s.size / 2f && x < s.x + s.size / 2f && z + 1 > s.z - s.size / 2f && z < s.z + s.size / 2f }
            }
            .map { (x, z) -> Site(Models.wall(0), x + 0.5f, z + 0.5f, 1, 300, label = "Wall", wall = true) }

    private fun walled(lo: Int, hi: Int, sites: List<Site>) = sites + ring(lo, hi, sites)
    private fun many(k: UnitKind, vararg at: Pair<Float, Float>) = at.map { Post(k, it.first, it.second) }

    /** Defenders fight at the target's level, and its buildings stand longer. */
    val TARGETS = listOf(
        Target(
            "den", "Wolf den", "Fog wolves raid the fields at night. Drive them off.", 1, null,
            listOf(Site("den", 8f, 8f, 2, 220, main = true, label = "Den"), Site("rocks", 10.5f, 6.5f, 1, 60, label = "Rocks")),
            many(UnitKind.Wolf, 7f to 9.5f, 9.5f to 9f, 8.5f to 6.2f, 6.4f to 7.4f),
            Stock(food = 60, timber = 40),
            mapX = 0.2f, mapY = 0.72f,
            advice = "Wolves are quick but weak. Any troops will do.",
            mix = mapOf(Troop.Warden to 100),
        ),
        Target(
            "mill", "Old Mill outpost", "Rot imps hold the old mill on the river. Take it and it grinds for you.", 1, "den",
            listOf(
                Site("mill", 8f, 8f, 2, 300, main = true, label = "Mill"),
                hut(5.5f, 9.5f), hut(10.5f, 6f), palisade(10f, 10f),
            ),
            many(UnitKind.Bandit, 7f to 10f, 9.5f to 8.5f, 6.5f to 6.5f, 11.5f to 8f, 5f to 7.5f),
            Stock(food = 40, timber = 80, iron = 12),
            tribute = Stock(food = 20, timber = 15),
            mapX = 0.42f, mapY = 0.62f,
            advice = "Imps fight up close. Brutes hold them while archers shoot.",
        ),
        Target(
            "camp", "Imp camp", "The imps regroup here. Raid it as often as you like for iron.", 1, "mill",
            listOf(
                Site("bigtent", 8f, 8f, 2, 220, main = true, label = "Chief's tent"),
                tent(5.5f, 7f), tent(10.5f, 9.5f), tent(8f, 11f), palisade(6f, 10f),
            ),
            many(UnitKind.Bandit, 7f to 6f, 10f to 7f, 9.5f to 11.5f, 6f to 8.5f) + many(UnitKind.Bowman, 8.5f to 9.6f, 7f to 9.5f),
            Stock(food = 50, timber = 30, iron = 10),
            repeatable = true, again = Stock(food = 120, iron = 15),
            mapX = 0.38f, mapY = 0.36f,
            advice = "Slingers stand behind the imps. Archers outrange them.",
        ),
        Target(
            "ford", "Ford tower", "A stone tower guards the ford. A relic hangs in its chapel.", 2, "mill",
            listOf(
                Site("fordtower", 8f, 8f, 2, 450, main = true, damage = 24, range = 5.5f, label = "Ford tower"),
                hut(5f, 6f), hut(11f, 10f), tower(4.5f, 10.5f, 24), tower(4.5f, 4f, 24), store(10.5f, 5.5f),
            ),
            many(UnitKind.Guard, 7f to 10f, 10f to 8f, 6.5f to 7.5f, 9f to 6f, 5.5f to 8.5f) + many(UnitKind.Bowman, 8f to 10.5f, 10.5f to 7.5f, 6f to 5f),
            Stock(stone = 120, iron = 15, relics = 1),
            tribute = Stock(food = 20, stone = 15),
            mapX = 0.62f, mapY = 0.78f,
            advice = "The ford tower hits hard. Moss colossi go for towers first.",
            mix = mapOf(Troop.Warden to 30, Troop.Archer to 20, Troop.Rider to 50),
        ),
        Target(
            "hill", "Hill fort", "The fort on the hill watches every road. It keeps a relic in its vault.", 2, "ford",
            walled(
                5, 10,
                listOf(
                    Site("keep", 8f, 8f, 3, 600, main = true, label = "Keep"),
                    tower(5f, 5f), tower(11f, 11f), hut(11f, 5.5f), hut(5f, 10.5f), store(8f, 12f),
                ),
            ),
            many(UnitKind.Guard, 6f to 8f, 10f to 8f, 8f to 6f, 8f to 10.2f, 12f to 8f, 4.5f to 8f) +
                many(UnitKind.Bowman, 6.5f to 6.5f, 9.5f to 9.8f, 9.6f to 6.2f) + many(UnitKind.Bats, 7f to 9.5f, 9f to 7f),
            Stock(iron = 30, lore = 60, relics = 1),
            tribute = Stock(food = 20, stone = 10, lore = 5),
            mapX = 0.7f, mapY = 0.5f,
            advice = "Walls ring the fort and bats roost in it. Archers shoot over the walls and bring the bats down while brutes break through.",
            mix = mapOf(Troop.Warden to 40, Troop.Archer to 50, Troop.Rider to 10),
        ),
        Target(
            "abbey", "Abbey ruins", "Blight champions camp in the ruined abbey and guard its library.", 3, "hill",
            listOf(
                Site("chapel", 8f, 8f, 3, 550, main = true, label = "Chapel"),
                store(5f, 6f), store(11f, 10.5f), tower(11f, 5f), tower(5f, 11f), tower(4f, 8.5f),
            ),
            many(UnitKind.Knight, 6.5f to 9.5f, 9.8f to 6.4f, 10f to 9.5f, 5.5f to 7.5f, 6.5f to 11f) +
                many(UnitKind.Bowman, 7f to 6f, 9.5f to 11f, 6f to 8.2f, 7.5f to 10.5f) +
                many(UnitKind.Spider, 4.5f to 6.5f, 4.5f to 10f, 9f to 4.5f),
            Stock(lore = 120, iron = 20, relics = 1),
            tribute = Stock(food = 20, lore = 10),
            mapX = 0.56f, mapY = 0.22f,
            advice = "Champions hit hard up close and spiders web whoever comes near. Keep archers behind a line of brutes.",
            mix = mapOf(Troop.Warden to 40, Troop.Archer to 40, Troop.Rider to 20),
        ),
        Target(
            "varn", "City of Varn", "The old capital, where the Blight King holds court. Take it and every road pays you.", 3, "abbey",
            walled(
                1, 14,
                listOf(
                    Site("castle", 8f, 8f, 3, 900, main = true, label = "Castle"),
                    tower(4.5f, 4.5f), tower(11.5f, 4.5f), tower(4.5f, 11.5f), tower(11.5f, 11.5f),
                    hut(8f, 4.5f), hut(8f, 11.5f), store(4.5f, 8f), store(11.5f, 8f),
                ),
            ),
            many(UnitKind.BlightKing, 5.9f to 8f) +
                many(UnitKind.Knight, 10f to 6.5f, 10f to 9.5f) +
                many(UnitKind.Guard, 8f to 6f, 8f to 10f, 10f to 8f, 3f to 8f, 13f to 8f) +
                many(UnitKind.Bowman, 7f to 5.5f, 9f to 10.5f, 10.5f to 9f),
            Stock(food = 150, timber = 150, stone = 150, iron = 60, relics = 1),
            tribute = Stock(food = 10, timber = 10, stone = 10, lore = 10, iron = 2),
            mapX = 0.84f, mapY = 0.2f,
            advice = "The Blight King's fog slows everyone near him. Archers can shoot him from outside it; colossi take the towers.",
            mix = mapOf(Troop.Warden to 20, Troop.Archer to 50, Troop.Rider to 30),
        ),
    ).map { t ->
        t.copy(
            posts = t.posts.map { it.copy(level = t.age) },
            sites = t.sites.map { it.copy(hp = it.hp * (6 + 2 * t.age) / 5) },
        )
    }

    fun target(id: String) = TARGETS.firstOrNull { it.id == id }

    /** The army that fits [t] in [room] places: [Target.mix] rounded down, the rest filled with clay brutes. */
    fun fitArmy(t: Target, room: Int): Map<Troop, Int> {
        val out = t.mix.mapValues { (troop, share) -> room * share / 100 / troop.space }.toMutableMap()
        val left = room - out.entries.sumOf { (troop, n) -> troop.space * n }
        out[Troop.Warden] = (out[Troop.Warden] ?: 0) + left
        return out.filterValues { it > 0 }
    }

    /** Open targets are the ones whose predecessor is taken (or won once, for the repeatable camp). */
    fun open(s: GameState, t: Target): Boolean = t.after == null || t.after in s.taken || (s.stars[t.after] ?: 0) > 0

    fun taken(s: GameState, t: Target): Boolean = !t.repeatable && t.id in s.taken

    /**
     * What a battle with [r] pays at [t]: the destroyed share of the spoils, and the relic only
     * when the target is taken. A target already taken pays nothing; the camp pays [Target.again].
     */
    fun spoils(s: GameState, t: Target, r: BattleResult): Stock {
        if (taken(s, t)) return Stock()
        val won = (s.stars[t.id] ?: 0) > 0
        val base = if (t.repeatable && won) t.again else t.spoils
        val relics = if (r.stars > 0 && !won) base.relics else 0
        return base.share(r.destroyed) + Stock(relics = relics)
    }

    // Defence: raiders come for your own village.

    private fun n(count: Int, k: UnitKind) = List(count) { k }

    /**
     * The defence waves for each Hearth level, index 0 for level 1. A level past the table fights the
     * last entry until a content drop adds its own.
     */
    val WAVES: List<List<Wave>> = listOf(
        listOf(
            Wave(1f, n(3, UnitKind.Wolf)),
            Wave(16f, n(2, UnitKind.Bandit) + n(1, UnitKind.Wolf)),
            Wave(32f, n(2, UnitKind.Bandit) + n(2, UnitKind.Bowman)),
        ),
        listOf(
            Wave(1f, n(4, UnitKind.Wolf) + n(2, UnitKind.Bandit)),
            Wave(16f, n(3, UnitKind.Bandit) + n(2, UnitKind.Bowman) + n(2, UnitKind.Bats)),
            Wave(32f, n(4, UnitKind.Guard) + n(3, UnitKind.Bowman) + n(2, UnitKind.Wolf), level = 2),
        ),
        listOf(
            Wave(1f, n(5, UnitKind.Wolf) + n(3, UnitKind.Spider), level = 2),
            Wave(16f, n(4, UnitKind.Guard) + n(3, UnitKind.Bowman) + n(3, UnitKind.Bats), level = 2),
            Wave(32f, n(2, UnitKind.Knight) + n(4, UnitKind.Guard) + n(2, UnitKind.Spider) + n(3, UnitKind.Bowman), level = 2),
        ),
    )

    /** The waves raiders come in at Hearth [level]. */
    fun waves(level: Int): List<Wave> = WAVES[(level - 1).coerceIn(0, WAVES.lastIndex)]

    /** What holding a defence pays, once a day: iron by Hearth level, and a banner. */
    fun defenceReward(age: Int) = Stock(iron = 4 * age, food = 20 * age)

    /** Campaign targets are laid out on a square field of this many tiles. */
    const val FIELD = 16

    /** A defence of [s]: its buildings and ready troops against the waves of its Hearth level, out of the fog. */
    fun defence(s: GameState, seed: Long): Battle {
        val level = Village.hearth(s)
        return Battle(villageSites(s), villagePosts(s), waves = waves(level), seed = seed, field = Village.SIZE, ring = Village.openStart(level))
    }

    /** Your buildings as battle sites. The hall is the one that must stand. */
    fun villageSites(s: GameState): List<Site> = s.buildings.map { b ->
        Site(
            model = Models.building(b), x = b.cx, z = b.cz, size = b.kind.size, hp = b.spec.hp,
            main = b.kind == Kind.Hall, damage = b.spec.damage, range = 5.5f, label = b.kind.label,
        )
    } + s.walls.map { w -> Site(Models.wall(w.level), w.x + 0.5f, w.z + 0.5f, 1, Walls.LEVELS[w.level - 1].hp, label = "Wall", wall = true) }

    /** Every troop in the camps stands in a ring around the hall. */
    fun villagePosts(s: GameState): List<Post> {
        val hall = s.buildings.firstOrNull { it.kind == Kind.Hall }
        val cx = hall?.cx ?: (Village.SIZE / 2f)
        val cz = hall?.cz ?: (Village.SIZE / 2f)
        val units = Troop.entries.flatMap { t -> List(Village.ready(s, t)) { t } }
        return units.mapIndexed { i, t ->
            val ring = 2.6f + (i / 12) * 0.8f
            val a = (i % 12) / 12f * 2 * Math.PI.toFloat() + (i / 12) * 0.26f
            Post(t.unit, cx + kotlin.math.cos(a) * ring, cz + kotlin.math.sin(a) * ring, Village.troopLevel(s, t), t)
        }
    }
}

/** Model file names, shared by the scene and the battle. */
object Models {
    /** The fog round an open square [open] tiles across, or null when nothing is left under fog. */
    fun fog(open: Int): String? = if (open < Village.SIZE) "fog_$open" else null

    fun fogModels(): List<String> = Village.OPEN.mapNotNull(::fog)

    fun building(b: Building): String = look(model(b.kind, b.level), b.id)

    /** A building that upgrades has a model per level, <kind>_<level>; one with a single level has one. */
    fun model(kind: Kind, level: Int): String {
        val name = kind.name.lowercase()
        return if (kind.levels.size > 1) "${name}_${level.coerceIn(1, kind.levels.size)}" else name
    }

    /** How many looks a model has. A village or a camp shows these more than once. */
    private val LOOKS: Map<String, Int> = buildMap {
        for (level in 1..3) {
            put("house_$level", 3); put("farm_$level", 3); put("lumber_$level", 2); put("quarry_$level", 2)
            put("tower_$level", 2)
        }
        putAll(mapOf("hut" to 3, "tent" to 3, "watchtower" to 2, "storehouse" to 3, "stonetower" to 2, "rocks" to 2))
    }

    /** Every model name [building] and [look] can return for a village building, for the asset test. */
    fun buildingModels(): List<String> = Kind.entries.flatMap { k ->
        (1..k.levels.size).map { model(k, it) }.distinct().flatMap { m -> (0 until (LOOKS[m] ?: 1)).map { look(m, it) } }
    }

    /** One of [model]'s looks, the same for the same [key]: plain, mirrored (_b) or recoloured (_c). */
    fun look(model: String, key: Int): String {
        val n = LOOKS[model] ?: return model
        return when (Math.floorMod(key, n)) {
            0 -> model
            1 -> model + "_b"
            else -> model + "_c"
        }
    }

    /** A wall post of [level]; [wallLink] pieces join neighbouring posts. Raider walls are level 0. */
    fun wall(level: Int): String = if (level <= 0) "rotwall" else "wall_${level.coerceIn(1, Walls.LEVELS.size)}"

    /** The piece that joins a [post] to the next post in +x, or in +z. Each has its own light baked in. */
    fun wallLink(post: String, alongX: Boolean): String = post + if (alongX) "_x" else "_z"

    /** Every wall model, for the asset test. */
    fun wallModels(): List<String> = (0..Walls.LEVELS.size).map { wall(it) }.flatMap { listOf(it, wallLink(it, true), wallLink(it, false)) }

    fun unit(k: UnitKind): String = when (k) {
        UnitKind.Warden -> "clay_brute"
        UnitKind.Archer -> "wicker_archer"
        UnitKind.Rider -> "moss_colossus"
        UnitKind.Wolf -> "fog_wolf"
        UnitKind.Bandit -> "rot_imp"
        UnitKind.Bowman -> "bog_slinger"
        UnitKind.Guard -> "mire_troll"
        UnitKind.Knight -> "blight_champion"
        UnitKind.BlightKing -> "blight_king"
        UnitKind.Spider -> "bog_spider"
        UnitKind.Bats -> "bat_swarm"
    }

    /** How tall a unit's model stands, in tiles; its health bar floats above. */
    fun height(k: UnitKind): Float = when (k) {
        UnitKind.Warden -> 0.68f
        UnitKind.Archer -> 0.75f
        UnitKind.Rider -> 0.56f
        UnitKind.Wolf -> 0.3f
        UnitKind.Bandit -> 0.5f
        UnitKind.Bowman -> 0.53f
        UnitKind.Guard -> 0.85f
        UnitKind.Knight -> 0.95f
        UnitKind.BlightKing -> 1.5f
        UnitKind.Spider -> 0.32f
        UnitKind.Bats -> 0.8f
    }
}
