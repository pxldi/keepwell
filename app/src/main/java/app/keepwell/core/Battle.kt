package app.keepwell.core

import java.util.PriorityQueue
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.random.Random

enum class Side { Attack, Defend }

/** A building in a battle. It belongs to the defending side. [x] and [z] are its centre. */
data class Site(
    val model: String,
    val x: Float,
    val z: Float,
    val size: Int,
    val hp: Int,
    val main: Boolean = false,
    val damage: Int = 0,
    val range: Float = 5.5f,
    val cooldown: Float = 1.3f,
    val label: String = "",
    /**
     * A wall tile. Walls block attackers, who walk round or break through, but no one aims for
     * them and they do not count towards what was destroyed.
     */
    val wall: Boolean = false,
    /** A mortar: its shot hurts every attacker on foot within this many tiles of where it lands. */
    val splash: Float = 0f,
    /** A mortar cannot aim at anyone closer than this. */
    val blind: Float = 0f,
    /** An air post: it aims only at fliers. */
    val airOnly: Boolean = false,
    /** A storage, stoneworks or loft: raiders pass it by while any other building stands. */
    val passed: Boolean = false,
)

/** A defender standing at ([x], [z]) when the battle starts. */
data class Post(val kind: UnitKind, val x: Float, val z: Float, val level: Int = 1, val troop: Troop? = null, val boost: Float = 1f)

/** Raiders that arrive at [at] seconds into a defence, fighting at [level]. */
data class Wave(val at: Float, val units: List<UnitKind>, val level: Int = 1)

class Structure(val id: Int, val site: Site) {
    var hp = site.hp
    var timer = 0.8f
    val alive get() = hp > 0
    val radius get() = site.size * 0.45f
    val x get() = site.x
    val z get() = site.z
}

class Fighter(
    val id: Int,
    val side: Side,
    val kind: UnitKind,
    val troop: Troop?,
    level: Int,
    var x: Float,
    var z: Float,
    /** Health on top of the level's, from the village's training yard. */
    tough: Float = 1f,
    /** Health and damage on top of the level's, from the defence ladder ([Defence.strength]). */
    boost: Float = 1f,
) {
    // Raiders grow past the levels the forge can give troops; a troop's level stops at the forge's top.
    // The Keeper grows with steady days and has no top.
    private val mult = if (kind == UnitKind.Keeper) Keeper.mult(level)
    else (if (troop == null) Village.FOE_MULT else Village.LEVEL_MULT).let { it[(level - 1).coerceIn(0, it.lastIndex)] }
    val maxHp = (kind.hp * mult * tough * boost).toInt()
    val damage = (kind.damage * mult * boost).toInt()
    val heal = (kind.heals * mult).toInt()
    var hp = maxHp
    var timer = 0f
    val postX = x
    val postZ = z

    /** Radians around the vertical, 0 facing +z. The scene turns the model to it. */
    var facing = 0f
    var moving = false
    var target: Any? = null
    var retarget = 0f
    val alive get() = hp > 0

    /** Battle time until which a web slows this fighter. */
    var webbedUntil = 0f

    /** Battle time until which a rally speeds this fighter up ([Battle.HASTE]). */
    var hastedUntil = 0f

    /** True for the village's own side that is not a raider: troops and the Keeper. */
    val ours: Boolean get() = troop != null || kind == UnitKind.Keeper

    /** A wall this fighter is breaking because walking round it would take too long. */
    var breach: Structure? = null

    /** Tile centres to walk through round the walls, planned for [routeFor] while the walls were [routeWalls]. */
    var route: MutableList<Pair<Float, Float>>? = null
    var routeFor: Any? = null
    var routeWalls = -1
}

/**
 * Something the scene shows or the speaker plays for a moment: an arrow in flight, a blow, a fall.
 * [Shot.by] and [Blow.by] name the fighter, null for a structure; [Blow.wall] marks a blow on a wall.
 */
sealed interface BattleEvent {
    data class Shot(
        val fromX: Float, val fromZ: Float, val fromY: Float, val toX: Float, val toZ: Float, val tower: Boolean,
        val mortar: Boolean = false, val by: UnitKind? = null,
    ) : BattleEvent
    data class Blow(val x: Float, val z: Float, val by: UnitKind? = null, val wall: Boolean = false) : BattleEvent
    /** A healer mended the allies round it. */
    data class Heal(val x: Float, val z: Float) : BattleEvent
    data class Fell(val id: Int, val side: Side) : BattleEvent
    data class Razed(val id: Int) : BattleEvent
    /** The Keeper's rally, or a rally horn, round ([x], [z]). */
    data class Rallied(val x: Float, val z: Float) : BattleEvent
    /** A spell cast at ([x], [z]). */
    data class Cast(val spell: Spell, val x: Float, val z: Float) : BattleEvent
    /** Trap [index] of the battle's traps went off at ([x], [z]). */
    data class Sprung(val index: Int, val x: Float, val z: Float, val kind: TrapKind) : BattleEvent
}

data class BattleResult(
    /** Share of the defending buildings destroyed, 0..1. */
    val destroyed: Float,
    val mainDown: Boolean,
    /** Every troop sent onto the field, by kind, standing or fallen. They do not come back. */
    val spent: Map<Troop, Int>,
    val foesFallen: Int,
    val seconds: Int,
    /** Spells cast in the attack. They are used up. */
    val cast: Map<Spell, Int> = emptyMap(),
) {
    /** One for half the buildings, one for the main building, one for all of them. */
    val stars: Int get() = (if (destroyed >= 0.5f) 1 else 0) + (if (mainDown) 1 else 0) + (if (destroyed >= 0.999f) 1 else 0)
}

/**
 * One battle, stepped in fixed ticks of [DT] seconds so the same seed and the same deploys always
 * play out the same way. The attacking side is the player in a campaign and raiders in a defence;
 * the structures always belong to the defending side.
 */
class Battle(
    sites: List<Site>,
    posts: List<Post>,
    /** Troops the player can still deploy. Empty in a defence. */
    reserve: Map<Troop, Int> = emptyMap(),
    private val levels: Map<Troop, Int> = emptyMap(),
    val waves: List<Wave> = emptyList(),
    seed: Long = 1,
    val limit: Float = 90f,
    /** The side of the square field in tiles: [Village.SIZE] in a defence, [Campaign.FIELD] in an attack. */
    val field: Int = Village.SIZE,
    /** Tiles of fog on each side of the field. Raiders come out of it at the edge of the open ground. */
    val ring: Int = 0,
    /** How much more health the village's own troops have, from its training yard ([Goals.toughness]). */
    private val toughness: Float = 1f,
    /** The Keeper's level when he joins the attack with the first troop sent in, or 0. */
    private val keeper: Int = 0,
    /** The Keeper's iron gear rank ([Keeper.GEAR_STEP] health and damage per rank). */
    private val keeperGear: Int = 0,
    /** Spells the player can cast. */
    spells: Map<Spell, Int> = emptyMap(),
    /** Armed traps of the defending village ([Traps]). No one sees them; a raider on foot sets one off. */
    val traps: List<Trap> = emptyList(),
    /**
     * The sides of the field the raiders come from, 0 to 3, all at once with every wave split
     * between them. Empty: each wave comes from one side the seed picks, as at an outpost.
     */
    val edges: List<Int> = emptyList(),
    /** How much stronger every raider is than its level makes it ([Defence.strength]). */
    private val strength: Float = 1f,
    /** Where along each of [edges] the raiders gather, in tiles from its start; null picks a place at random. */
    private val along: Float? = null,
) {
    private val rng = Random(seed)
    val structures = sites.mapIndexed { i, s -> Structure(i, s) }
    private val walls: Map<Pair<Int, Int>, Structure> =
        structures.filter { it.site.wall }.associateBy { floor(it.x).toInt() to floor(it.z).toInt() }

    /** Goes up by one each time a wall falls, so planned routes know to look again. */
    private var wallsDown = 0
    val fighters = mutableListOf<Fighter>()
    private var nextId = 1000
    var time = 0f
        private set
    var ended = false
        private set
    /** True when the owner called the fight off before it ended by itself. */
    var retreated = false
        private set
    private var wavesSent = 0
    val reserve: MutableMap<Troop, Int> = reserve.filterValues { it > 0 }.toMutableMap()
    val events = mutableListOf<BattleEvent>()
    val isDefence = waves.isNotEmpty()
    private var deployed = 0
    val spells: MutableMap<Spell, Int> = spells.filterValues { it > 0 }.toMutableMap()
    private val cast = mutableMapOf<Spell, Int>()

    /** Indexes into [traps] of the ones that went off. */
    val sprung = mutableSetOf<Int>()

    /** Battle time until which a fog lift clears bosses' fog and webs. */
    var liftedUntil = 0f
        private set

    /** True once the Keeper has come onto the field. */
    var keeperOut = false
        private set

    /** Fighters whose fog slows their foes, gathered once a tick. */
    private var auras: List<Fighter> = emptyList()

    init {
        for (p in posts) fighters += Fighter(nextId++, Side.Defend, p.kind, p.troop, p.level, p.x, p.z, if (p.troop != null) toughness else 1f, p.boost).also { it.timer = rng.nextFloat() * 0.5f }
    }

    /** True while the player may drop a troop at ([x], [z]): on the field, off the walls and clear of every standing building. */
    fun canDeploy(x: Float, z: Float): Boolean {
        if (isDefence || ended) return false
        if (x < -1.5f || z < -1.5f || x > field + 1.5f || z > field + 1.5f) return false
        if (wallAt(x, z) != null) return false
        return structures.none { it.alive && !it.site.wall && hypot(it.x - x, it.z - z) - it.radius < DEPLOY_CLEARANCE }
    }

    /** The standing wall on the tile under ([x], [z]), if any. */
    fun wallAt(x: Float, z: Float): Structure? = walls[floor(x).toInt() to floor(z).toInt()]?.takeIf { it.alive }

    fun deploy(t: Troop, x: Float, z: Float): Boolean {
        val left = reserve[t] ?: 0
        if (left <= 0 || !canDeploy(x, z)) return false
        reserve[t] = left - 1
        // A small scatter, so a row of taps on one spot does not stack the troops.
        val jx = (rng.nextFloat() - 0.5f) * 0.3f
        val jz = (rng.nextFloat() - 0.5f) * 0.3f
        fighters += Fighter(nextId++, Side.Attack, t.unit, t, levels[t] ?: 1, x + jx, z + jz, toughness).also { it.timer = rng.nextFloat() * 0.4f }
        deployed++
        // The Keeper comes with the first troop, a step behind it.
        if (keeper > 0 && !keeperOut) {
            keeperOut = true
            fighters += Fighter(nextId++, Side.Attack, UnitKind.Keeper, null, keeper, x - jx, z - jz - 0.4f, boost = Keeper.gearMult(keeperGear))
        }
        return true
    }

    /** True while [spell] can be cast at ([x], [z]): one is left and the point is on the field. */
    fun canCast(spell: Spell, x: Float, z: Float): Boolean =
        !isDefence && !ended && (spells[spell] ?: 0) > 0 && x >= -1.5f && z >= -1.5f && x <= field + 1.5f && z <= field + 1.5f

    /** Casts [spell] at ([x], [z]). A rally horn and a fog lift work on the whole field; the burst falls where it is cast. */
    fun cast(spell: Spell, x: Float, z: Float): Boolean {
        if (!canCast(spell, x, z)) return false
        spells[spell] = (spells[spell] ?: 0) - 1
        cast[spell] = (cast[spell] ?: 0) + 1
        events += BattleEvent.Cast(spell, x, z)
        when (spell) {
            Spell.Rally -> for (f in fighters) if (f.alive && f.side == Side.Attack && f.ours) {
                f.hp = minOf(f.maxHp, f.hp + (f.maxHp * Spells.RALLY_HEAL).toInt())
                f.hastedUntil = time + Spells.RALLY_SECONDS
            }
            Spell.Burst -> {
                for (f in fighters.toList()) if (f.alive && f.side != Side.Attack && hypot(f.x - x, f.z - z) <= Spells.BURST_RADIUS) hurt(f, Spells.BURST_DAMAGE)
                for (st in structures) if (st.alive && !st.site.wall && hypot(st.x - x, st.z - z) - st.radius <= Spells.BURST_RADIUS) {
                    st.hp -= (Spells.BURST_DAMAGE * Spells.BURST_ON_BUILDINGS).toInt()
                    if (!st.alive) events += BattleEvent.Razed(st.id)
                }
            }
            Spell.Lift -> {
                liftedUntil = time + Spells.LIFT_SECONDS
                for (f in fighters) if (f.side == Side.Attack) f.webbedUntil = 0f
            }
        }
        return true
    }

    /** The player called the troops back. The battle ends with what was destroyed so far. */
    fun retreat() {
        retreated = true
        ended = true
    }

    fun step() {
        if (ended) return
        events.clear()
        time += DT
        sendWaves()
        auras = if (time < liftedUntil) emptyList() else fighters.filter { it.alive && it.kind.aura > 0f }
        rally()
        for (f in fighters.toList()) if (f.alive) { if (f.kind.heals > 0) tend(f) else act(f) }
        brood()
        for (s in structures) if (s.alive && s.site.damage > 0) shoot(s)
        spring()
        separate()
        checkEnd()
    }

    /** Sets off every armed trap a raider on foot stands on: a spike pit hurts that raider, a fire jar every one round it. */
    private fun spring() {
        if (traps.isEmpty()) return
        for ((i, t) in traps.withIndex()) {
            if (i in sprung) continue
            val cx = t.x + 0.5f
            val cz = t.z + 0.5f
            val on = fighters.filter { it.alive && it.side == Side.Attack && !it.kind.flies && hypot(it.x - cx, it.z - cz) <= Traps.TRIGGER }
                .minByOrNull { hypot(it.x - cx, it.z - cz) } ?: continue
            sprung += i
            events += BattleEvent.Sprung(i, cx, cz, t.kind)
            if (t.kind.radius <= 0f) hurt(on, t.kind.damage)
            else for (f in fighters.toList()) if (f.alive && f.side == Side.Attack && !f.kind.flies && hypot(f.x - cx, f.z - cz) <= t.kind.radius) hurt(f, t.kind.damage)
        }
    }

    /** Runs to the end. For tests and for a defence nobody is watching. */
    fun run(): BattleResult {
        while (!ended) step()
        return result()
    }

    fun result(): BattleResult {
        val counted = structures.filter { it.site.hp > 0 && !it.site.wall }
        val down = counted.count { !it.alive }
        val spent = fighters.filter { it.side == Side.Attack && it.troop != null }
            .groupingBy { it.troop!! }.eachCount()
        return BattleResult(
            destroyed = if (counted.isEmpty()) 0f else down.toFloat() / counted.size,
            mainDown = structures.any { it.site.main && !it.alive },
            spent = spent,
            foesFallen = fighters.count { it.side == Side.Attack && !it.alive && !it.ours } +
                fighters.count { it.side == Side.Defend && !it.alive && it.kind != UnitKind.Keeper },
            seconds = time.toInt(),
            cast = cast.toMap(),
        )
    }

    /** In a defence: true while the main building stands. */
    val holding: Boolean get() = structures.none { it.site.main && !it.alive }

    /** Where along each of [edges] the raiders gather, as an offset from the middle of the side. */
    private val gathers = edges.map {
        // The draw is made either way, so a battle with no set place plays as it always did.
        val drawn = (rng.nextFloat() - 0.5f) * (field - 2 * ring) * 0.5f
        along?.let { a -> a.coerceIn(ring + 1f, field - ring - 1f) - field / 2f } ?: drawn
    }

    private fun sendWaves() {
        while (wavesSent < waves.size && time >= waves[wavesSent].at) {
            val w = waves[wavesSent++]
            if (edges.isEmpty()) {
                // Each wave comes from one side of the village, chosen by the seed.
                val edge = rng.nextInt(4)
                w.units.forEachIndexed { i, k -> arrive(k, w.level, edge, field / 2f + (i - w.units.size / 2f) * 0.9f + rng.nextFloat() * 0.4f) }
            } else {
                // Dealt out in turn, so every side gets some of each kind the wave brings.
                val groups = w.units.withIndex().groupBy { it.index % edges.size }
                for ((side, group) in groups) {
                    group.forEachIndexed { i, (_, k) ->
                        arrive(k, w.level, edges[side], field / 2f + gathers[side] + (i - group.size / 2f) * 0.9f + rng.nextFloat() * 0.4f)
                    }
                }
            }
        }
    }

    /** One raider steps out of the fog at [along] on [edge]. */
    private fun arrive(k: UnitKind, level: Int, edge: Int, along: Float) {
        val (x, z) = when (edge) {
            0 -> ring - 1.5f to along
            1 -> field - ring + 1.5f to along
            2 -> along to ring - 1.5f
            else -> along to field - ring + 1.5f
        }
        fighters += Fighter(nextId++, Side.Attack, k, null, level, x, z, boost = strength).also { it.timer = rng.nextFloat() * 0.6f }
    }

    /** A healer stays by the hurt ally nearest it, or the nearest one, and mends every ally in reach. */
    private fun tend(f: Fighter) {
        f.timer -= DT
        val allies = fighters.filter { it.alive && it.side == f.side && it.kind.heals == 0 }
        val ward = allies.filter { it.hp < it.maxHp }.minByOrNull { dist(f, it.x, it.z) } ?: allies.minByOrNull { dist(f, it.x, it.z) }
        if (ward == null) { f.moving = false; return }
        val d = dist(f, ward.x, ward.z)
        if (d > f.kind.range * 0.5f) walk(f, ward.x, ward.z, d) else { f.moving = false; f.facing = atan2(ward.x - f.x, ward.z - f.z) }
        if (f.timer > 0f) return
        f.timer = f.kind.cooldown * if (slowed(f)) FOG_SLOW else 1f
        val mended = allies.filter { dist(f, it.x, it.z) <= f.kind.range && it.hp < it.maxHp }
        for (a in mended) a.hp = minOf(a.maxHp, a.hp + f.heal)
        if (mended.isNotEmpty()) events += BattleEvent.Heal(f.x, f.z)
    }

    /** On every [RALLY_EVERY] beat, a rallying fighter heals and speeds up the allies round it. */
    private fun rally() {
        val beat = (time / RALLY_EVERY).toInt() != ((time - DT) / RALLY_EVERY).toInt()
        if (!beat) return
        for (r in fighters.filter { it.alive && it.kind.rally > 0f }) {
            for (a in fighters) if (a.alive && a.side == r.side && dist(r, a.x, a.z) <= r.kind.rally) {
                a.hp = minOf(a.maxHp, a.hp + (a.maxHp * RALLY_HEAL).toInt())
                a.hastedUntil = time + RALLY_SECONDS
            }
            events += BattleEvent.Rallied(r.x, r.z)
        }
    }

    /** Broods spawned so far, against [BROOD_MAX]. */
    private var hatched = 0

    /** A brood mother calls up small spiders round her on a fixed beat, up to a hard cap per battle. */
    private fun brood() {
        val beat = (time / BROOD_EVERY).toInt() != ((time - DT) / BROOD_EVERY).toInt()
        if (!beat) return
        for (m in fighters.filter { it.alive && it.kind.brood > 0 }) {
            repeat(m.kind.brood) { i ->
                if (hatched >= BROOD_MAX) return
                val a = (hatched * 2.4f) + i
                val x = m.x + cos(a) * (m.kind.girth + 0.3f)
                val z = m.z + sin(a) * (m.kind.girth + 0.3f)
                fighters += Fighter(nextId++, m.side, UnitKind.Spiderling, null, 1, x, z)
                hatched++
            }
        }
    }

    private fun act(f: Fighter) {
        f.retarget -= DT
        if (f.retarget <= 0f || !targetAlive(f.target)) {
            f.target = pick(f)
            f.retarget = 0.5f
        }
        f.timer -= DT
        var t = f.target
        if (t == null) {
            // A defender with nobody near walks back to its post.
            val d = hypot(f.postX - f.x, f.postZ - f.z)
            if (f.side == Side.Defend && d > 0.15f) walk(f, f.postX, f.postZ, d) else f.moving = false
            return
        }
        // A ram aimed at a wall breaks the first wall on its way there, which is usually that wall.
        if (t is Structure && t.site.wall && f.breach == null) f.breach = firstWall(f.x, f.z, t.x, t.z) ?: t
        // A wall in the way is broken before anything else.
        val wall = f.breach
        if (wall != null) { if (wall.alive) t = wall else f.breach = null }
        val (tx, tz, tr) = when (t) {
            is Fighter -> Triple(t.x, t.z, t.kind.girth)
            is Structure -> Triple(t.x, t.z, t.radius)
            else -> return
        }
        val centre = hypot(tx - f.x, tz - f.z)
        val gap = centre - tr - 0.25f
        if (gap > f.kind.range) {
            if (f.side == Side.Attack && !f.kind.flies && f.breach == null && walls.isNotEmpty() && !clear(f.x, f.z, tx, tz)) {
                detour(f, t, tx, tz, tr + 0.25f + f.kind.range)
            } else {
                walk(f, tx, tz, centre)
            }
            return
        }
        f.moving = false
        f.facing = atan2(tx - f.x, tz - f.z)
        if (f.timer > 0f) return
        f.timer = f.kind.cooldown * if (slowed(f)) FOG_SLOW else 1f
        if (f.kind.ranged) events += BattleEvent.Shot(f.x, f.z, 0.5f, tx, tz, tower = false, by = f.kind)
        else events += BattleEvent.Blow((f.x + tx) / 2, (f.z + tz) / 2, by = f.kind, wall = t is Structure && t.site.wall)
        when (t) {
            is Fighter -> {
                hurt(t, if (t.kind.flies) (f.damage * f.kind.vsAir).toInt() else f.damage)
                if (f.kind.web > 0f) t.webbedUntil = time + f.kind.web
                // A sweeping blow also hits the closest others standing by the target.
                if (f.kind.cleave > 1) {
                    fighters.filter { it !== t && it.alive && it.side == t.side && hypot(it.x - t.x, it.z - t.z) < CLEAVE_REACH }
                        .sortedBy { hypot(it.x - t.x, it.z - t.z) }.take(f.kind.cleave - 1).forEach { hurt(it, f.damage) }
                }
            }
            is Structure -> if (t.site.wall && f.kind.bursts > 0f) burst(f, t) else {
                t.hp -= if (t.site.wall && f.kind.rams) f.damage * RAM_WALL else f.damage
                if (!t.alive) {
                    events += BattleEvent.Razed(t.id)
                    if (t.site.wall) wallsDown++
                }
            }
        }
    }

    /** A sapper blows itself up on [wall]: every wall tile within its reach takes the blast, and it falls. */
    private fun burst(f: Fighter, wall: Structure) {
        for (w in walls.values) if (w.alive && hypot(w.x - wall.x, w.z - wall.z) <= f.kind.bursts) {
            w.hp -= f.damage * BURST_WALL
            if (!w.alive) { events += BattleEvent.Razed(w.id); wallsDown++ }
        }
        hurt(f, f.hp)
    }

    /** True when nothing but open ground lies on the straight line between the two points. */
    private fun clear(x0: Float, z0: Float, x1: Float, z1: Float): Boolean = firstWall(x0, z0, x1, z1) == null

    /** The first standing wall on the straight line from the first point to the second. */
    private fun firstWall(x0: Float, z0: Float, x1: Float, z1: Float): Structure? {
        val n = (hypot(x1 - x0, z1 - z0) / 0.2f).toInt() + 1
        for (i in 1..n) {
            val k = i.toFloat() / n
            wallAt(x0 + (x1 - x0) * k, z0 + (z1 - z0) * k)?.let { return it }
        }
        return null
    }

    /**
     * Walls stand between [f] and its target at ([tx], [tz]). It walks round when the way round is
     * at most [DETOUR] tiles longer than straight through, and breaks the first wall otherwise.
     */
    private fun detour(f: Fighter, target: Any, tx: Float, tz: Float, reach: Float) {
        if (f.routeFor !== target || f.routeWalls != wallsDown) {
            f.route = plan(f.x, f.z, tx, tz, reach)
            f.routeFor = target
            f.routeWalls = wallsDown
        }
        val r = f.route
        if (r == null) {
            f.breach = firstWall(f.x, f.z, tx, tz)
            f.routeWalls = wallsDown
            return
        }
        // Head for the furthest point of the route in plain sight, so the walk does not zigzag tile by tile.
        while (r.size > 1 && clear(f.x, f.z, r[1].first, r[1].second)) r.removeAt(0)
        if (r.isEmpty()) {
            if (!walk(f, tx, tz, hypot(tx - f.x, tz - f.z))) f.breach = firstWall(f.x, f.z, tx, tz)
            return
        }
        val (wx, wz) = r[0]
        val d = hypot(wx - f.x, wz - f.z)
        if (d < 0.15f) r.removeAt(0) else walk(f, wx, wz, d)
    }

    /**
     * The tile centres from ([x], [z]) to a tile within [reach] of ([tx], [tz]), round the standing
     * walls; null when the way round is too long or there is none.
     */
    private fun plan(x: Float, z: Float, tx: Float, tz: Float, reach: Float): MutableList<Pair<Float, Float>>? {
        val lo = -3
        val hi = field + 3
        val start = floor(x).toInt() to floor(z).toInt()
        fun goal(t: Pair<Int, Int>) = hypot(t.first + 0.5f - tx, t.second + 0.5f - tz) <= reach
        fun h(t: Pair<Int, Int>) = maxOf(0f, hypot(t.first + 0.5f - tx, t.second + 0.5f - tz) - reach)
        val cost = HashMap<Pair<Int, Int>, Float>()
        val back = HashMap<Pair<Int, Int>, Pair<Int, Int>>()
        val open = PriorityQueue<Pair<Float, Pair<Int, Int>>>(compareBy { it.first })
        cost[start] = 0f
        open += h(start) to start
        val limit = hypot(tx - x, tz - z) + DETOUR
        while (open.isNotEmpty()) {
            val (_, t) = open.poll() ?: break
            val c = cost[t] ?: continue
            if (c > limit) return null
            if (goal(t)) {
                val path = mutableListOf<Pair<Float, Float>>()
                var at: Pair<Int, Int>? = t
                while (at != null && at != start) { path += at.first + 0.5f to at.second + 0.5f; at = back[at] }
                path.reverse()
                return path
            }
            for ((dx, dz) in STEPS) {
                val n = t.first + dx to t.second + dz
                if (n.first !in lo..hi || n.second !in lo..hi || walls[n]?.alive == true) continue
                // A diagonal step may not cut the corner of a wall.
                if (dx != 0 && dz != 0 && (walls[t.first + dx to t.second]?.alive == true || walls[t.first to t.second + dz]?.alive == true)) continue
                val nc = c + if (dx != 0 && dz != 0) 1.414f else 1f
                if (nc < (cost[n] ?: Float.MAX_VALUE)) {
                    cost[n] = nc
                    back[n] = t
                    open += nc + h(n) to n
                }
            }
        }
        return null
    }

    /** True while [f] stands in the fog of a foe with an aura. */
    fun fogged(f: Fighter): Boolean = auras.any { it.side != f.side && it.alive && dist(f, it.x, it.z) <= it.kind.aura }

    /** True while [f] is in a foe's fog or caught in a web. */
    fun slowed(f: Fighter): Boolean = (time < f.webbedUntil && time >= liftedUntil) || fogged(f)

    private fun walk(f: Fighter, tx: Float, tz: Float, d: Float): Boolean {
        if (d < 1e-4f) return true
        val haste = if (time < f.hastedUntil) HASTE else 1f
        val stepLen = minOf(f.kind.speed * haste * DT / if (slowed(f)) FOG_SLOW else 1f, d)
        val nx = f.x + (tx - f.x) / d * stepLen
        val nz = f.z + (tz - f.z) / d * stepLen
        f.facing = atan2(tx - f.x, tz - f.z)
        // Attackers cannot step onto a standing wall; flyers pass over it.
        if (f.side == Side.Attack && !f.kind.flies && wallAt(nx, nz) != null) { f.moving = false; return false }
        f.x = nx
        f.z = nz
        f.moving = true
        return true
    }

    private fun hurt(t: Fighter, dmg: Int) {
        if (!t.alive) return
        t.hp -= dmg
        if (!t.alive) events += BattleEvent.Fell(t.id, t.side)
    }

    private fun targetAlive(t: Any?) = when (t) {
        is Fighter -> t.alive
        is Structure -> t.alive
        else -> false
    }

    /** Whether [f] can strike [foe]: a flyer is out of reach of anything that fights on foot up close. */
    private fun reaches(f: Fighter, foe: Fighter) = !foe.kind.flies || f.kind.ranged || f.kind.flies

    private fun pick(f: Fighter): Any? {
        val foes = fighters.filter { it.alive && it.side != f.side && reaches(f, it) }
        if (f.side == Side.Defend) {
            // Guards leave their post for anything that comes near it, and give up the chase further out.
            return foes.filter { hypot(it.x - f.postX, it.z - f.postZ) < GUARD_REACH }.minByOrNull { dist(f, it.x, it.z) }
        }
        // A ram walks past troops to the nearest standing wall, and fights like any other once none is left.
        if (f.kind.rams) structures.filter { it.alive && it.site.wall }.minByOrNull { dist(f, it.x, it.z) }?.let { return it }
        foes.filter { dist(f, it.x, it.z) < AGGRO }.minByOrNull { dist(f, it.x, it.z) }?.let { return it }
        // The storages and the training buildings came after the daily defence was balanced
        // (DefenceBalanceTest), so a raid does not stall on them and a bigger village holds no more often.
        val standing = structures.filter { it.alive && it.site.hp > 0 && !it.site.wall }.let { all -> all.filter { !it.site.passed }.ifEmpty { all } }
        if (f.kind.prefersDefence) {
            standing.filter { it.site.damage > 0 }.minByOrNull { dist(f, it.x, it.z) - it.radius }?.let { return it }
        }
        standing.minByOrNull { dist(f, it.x, it.z) - it.radius }?.let { return it }
        // Raiders in a defence with every building down still fight the defenders.
        return foes.minByOrNull { dist(f, it.x, it.z) }
    }

    private fun shoot(s: Structure) {
        s.timer -= DT
        if (s.timer > 0f) return
        val mortar = s.site.splash > 0f
        // A mortar lobs over the near ground and cannot reach anything in the air.
        // A shield-bearer in reach takes the tower's aim before anything nearer; an air post sees only fliers.
        val t = fighters.filter { it.alive && it.side == Side.Attack && dist2(s, it) <= s.site.range && (!mortar || (!it.kind.flies && dist2(s, it) >= s.site.blind)) && (!s.site.airOnly || it.kind.flies) }
            .minWithOrNull(compareBy<Fighter>({ !it.kind.draws }, { dist2(s, it) })) ?: return
        s.timer = s.site.cooldown
        events += BattleEvent.Shot(s.x, s.z, 1.6f, t.x, t.z, tower = true, mortar = mortar)
        if (!mortar) return hurt(t, s.site.damage)
        events += BattleEvent.Blow(t.x, t.z)
        for (o in fighters.filter { it.alive && it.side == Side.Attack && !it.kind.flies && hypot(it.x - t.x, it.z - t.z) <= s.site.splash }) hurt(o, s.site.damage)
    }

    /** Pushes apart fighters of one side that stand on each other. */
    private fun separate() {
        val alive = fighters.filter { it.alive }
        for (i in alive.indices) for (j in i + 1 until alive.size) {
            val a = alive[i]
            val b = alive[j]
            val dx = b.x - a.x
            val dz = b.z - a.z
            val d = hypot(dx, dz)
            // Big bodies keep others further off.
            val room = SPACING + (a.kind.girth - 0.25f) + (b.kind.girth - 0.25f)
            if (d >= room) continue
            val push = (room - d) / 2
            val (nx, nz) = if (d < 1e-4f) (if (a.id < b.id) 1f to 0f else -1f to 0f) else dx / d to dz / d
            // Nobody is pushed onto a standing wall.
            if (a.side == Side.Defend || a.kind.flies || wallAt(a.x - nx * push, a.z - nz * push) == null) { a.x -= nx * push; a.z -= nz * push }
            if (b.side == Side.Defend || b.kind.flies || wallAt(b.x + nx * push, b.z + nz * push) == null) { b.x += nx * push; b.z += nz * push }
        }
    }

    private fun checkEnd() {
        // Healers alone take nothing down, so a field of only healers counts as empty.
        val attackers = fighters.count { it.alive && it.side == Side.Attack && it.kind.heals == 0 }
        ended = when {
            time >= limit -> true
            isDefence -> !holding || (wavesSent == waves.size && attackers == 0)
            structures.none { it.alive && it.site.hp > 0 && !it.site.wall } -> true
            // All troops sent and all of them down.
            deployed > 0 && attackers == 0 && reserve.values.sum() == 0 -> true
            else -> false
        }
    }

    private fun dist(f: Fighter, x: Float, z: Float) = hypot(x - f.x, z - f.z)
    private fun dist2(s: Structure, f: Fighter) = hypot(f.x - s.x, f.z - s.z)

    companion object {
        const val DT = 0.1f

        /** Seconds between a brood mother's calls, and the most small spiders one battle hatches. */
        const val BROOD_EVERY = 8f
        const val BROOD_MAX = 12

        /** A ram's blow on a wall counts this many times over. */
        const val RAM_WALL = 5

        /** A sapper's blast counts this many times its damage on every wall tile in its reach. */
        const val BURST_WALL = 30
        const val AGGRO = 2.2f
        const val GUARD_REACH = 4.5f
        const val SPACING = 0.42f
        const val DEPLOY_CLEARANCE = 1.3f

        /** In a foe's fog or a web, a fighter walks this many times slower and waits this many times longer between blows. */
        const val FOG_SLOW = 2f

        /** Seconds between rallies, the share of health a rally heals, how long its speed lasts and how much faster. */
        const val RALLY_EVERY = 8f
        const val RALLY_HEAL = 0.12f
        const val RALLY_SECONDS = 3f
        const val HASTE = 1.35f

        /** How close to a blow's target others stand to be hit by a cleaving blow. */
        const val CLEAVE_REACH = 0.7f

        /** How many tiles longer than the straight line a walk round walls may be before troops break through. */
        const val DETOUR = 7f

        private val STEPS = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1, 1 to 1, 1 to -1, -1 to 1, -1 to -1)
    }
}

/**
 * Troops sent one after another while the owner holds a finger on the field: one as the hold
 * starts, then one every [every] seconds. The screen feeds it frame times, and each troop it
 * asks for goes through [Battle.deploy] like a tap, so the battle stays as deterministic as
 * its deploys.
 */
class DeployStream(private val every: Float = EVERY) {
    private var owed = 0f

    var on = false
        private set

    /** The hold began: the first troop is due at once. */
    fun start() {
        on = true
        owed = every
    }

    fun stop() {
        on = false
        owed = 0f
    }

    /** How many troops are due after [dt] more seconds of holding. */
    fun due(dt: Float): Int {
        if (!on) return 0
        owed += dt
        val n = (owed / every).toInt()
        owed -= n * every
        return n
    }

    companion object {
        /** Seconds between two troops of a stream: 44 troops take about five seconds. */
        const val EVERY = 0.12f
    }
}
