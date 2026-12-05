package app.keepwell.core

import kotlin.math.atan2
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
)

/** A defender standing at ([x], [z]) when the battle starts. */
data class Post(val kind: UnitKind, val x: Float, val z: Float, val level: Int = 1, val troop: Troop? = null)

/** Raiders that arrive at [at] seconds into a defence. */
data class Wave(val at: Float, val units: List<UnitKind>)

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
) {
    val maxHp = (kind.hp * Village.LEVEL_MULT[level - 1]).toInt()
    val damage = (kind.damage * Village.LEVEL_MULT[level - 1]).toInt()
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
}

/** Something the scene shows for a moment: an arrow in flight, a blow, a fall. */
sealed interface BattleEvent {
    data class Shot(val fromX: Float, val fromZ: Float, val fromY: Float, val toX: Float, val toZ: Float, val tower: Boolean) : BattleEvent
    data class Blow(val x: Float, val z: Float) : BattleEvent
    data class Fell(val id: Int, val side: Side) : BattleEvent
    data class Razed(val id: Int) : BattleEvent
}

data class BattleResult(
    /** Share of the defending buildings destroyed, 0..1. */
    val destroyed: Float,
    val mainDown: Boolean,
    /** Every troop sent onto the field, by kind, standing or fallen. They do not come back. */
    val spent: Map<Troop, Int>,
    val foesFallen: Int,
    val seconds: Int,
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
    private val waves: List<Wave> = emptyList(),
    seed: Long = 1,
    val limit: Float = 90f,
    /** The side of the square field in tiles: [Village.SIZE] in a defence, [Campaign.FIELD] in an attack. */
    val field: Int = Village.SIZE,
) {
    private val rng = Random(seed)
    val structures = sites.mapIndexed { i, s -> Structure(i, s) }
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

    init {
        for (p in posts) fighters += Fighter(nextId++, Side.Defend, p.kind, p.troop, p.level, p.x, p.z).also { it.timer = rng.nextFloat() * 0.5f }
    }

    /** True while the player may drop a troop at ([x], [z]): on the field and clear of every standing building. */
    fun canDeploy(x: Float, z: Float): Boolean {
        if (isDefence || ended) return false
        if (x < -1.5f || z < -1.5f || x > field + 1.5f || z > field + 1.5f) return false
        return structures.none { it.alive && hypot(it.x - x, it.z - z) - it.radius < DEPLOY_CLEARANCE }
    }

    fun deploy(t: Troop, x: Float, z: Float): Boolean {
        val left = reserve[t] ?: 0
        if (left <= 0 || !canDeploy(x, z)) return false
        reserve[t] = left - 1
        // A small scatter, so a row of taps on one spot does not stack the troops.
        val jx = (rng.nextFloat() - 0.5f) * 0.3f
        val jz = (rng.nextFloat() - 0.5f) * 0.3f
        fighters += Fighter(nextId++, Side.Attack, t.unit, t, levels[t] ?: 1, x + jx, z + jz).also { it.timer = rng.nextFloat() * 0.4f }
        deployed++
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
        for (f in fighters) if (f.alive) act(f)
        for (s in structures) if (s.alive && s.site.damage > 0) shoot(s)
        separate()
        checkEnd()
    }

    /** Runs to the end. For tests and for a defence nobody is watching. */
    fun run(): BattleResult {
        while (!ended) step()
        return result()
    }

    fun result(): BattleResult {
        val counted = structures.filter { it.site.hp > 0 }
        val down = counted.count { !it.alive }
        val spent = fighters.filter { it.side == Side.Attack && it.troop != null }
            .groupingBy { it.troop!! }.eachCount()
        return BattleResult(
            destroyed = if (counted.isEmpty()) 0f else down.toFloat() / counted.size,
            mainDown = structures.any { it.site.main && !it.alive },
            spent = spent,
            foesFallen = fighters.count { it.side == Side.Attack && !it.alive && it.troop == null } +
                fighters.count { it.side == Side.Defend && !it.alive },
            seconds = time.toInt(),
        )
    }

    /** In a defence: true while the main building stands. */
    val holding: Boolean get() = structures.none { it.site.main && !it.alive }

    private fun sendWaves() {
        while (wavesSent < waves.size && time >= waves[wavesSent].at) {
            val w = waves[wavesSent++]
            // Each wave comes from one side of the village, chosen by the seed.
            val edge = rng.nextInt(4)
            w.units.forEachIndexed { i, k ->
                val along = field / 2f + (i - w.units.size / 2f) * 0.9f + rng.nextFloat() * 0.4f
                val (x, z) = when (edge) {
                    0 -> -1.5f to along
                    1 -> field + 1.5f to along
                    2 -> along to -1.5f
                    else -> along to field + 1.5f
                }
                fighters += Fighter(nextId++, Side.Attack, k, null, 1, x, z).also { it.timer = rng.nextFloat() * 0.6f }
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
        val t = f.target
        if (t == null) {
            // A defender with nobody near walks back to its post.
            val d = hypot(f.postX - f.x, f.postZ - f.z)
            if (f.side == Side.Defend && d > 0.15f) walk(f, f.postX, f.postZ, d) else f.moving = false
            return
        }
        val (tx, tz, tr) = when (t) {
            is Fighter -> Triple(t.x, t.z, 0.25f)
            is Structure -> Triple(t.x, t.z, t.radius)
            else -> return
        }
        val centre = hypot(tx - f.x, tz - f.z)
        val gap = centre - tr - 0.25f
        if (gap > f.kind.range) {
            walk(f, tx, tz, centre)
            return
        }
        f.moving = false
        f.facing = atan2(tx - f.x, tz - f.z)
        if (f.timer > 0f) return
        f.timer = f.kind.cooldown
        if (f.kind.ranged) events += BattleEvent.Shot(f.x, f.z, 0.5f, tx, tz, tower = false)
        else events += BattleEvent.Blow((f.x + tx) / 2, (f.z + tz) / 2)
        when (t) {
            is Fighter -> hurt(t, f.damage)
            is Structure -> {
                t.hp -= f.damage
                if (!t.alive) events += BattleEvent.Razed(t.id)
            }
        }
    }

    private fun walk(f: Fighter, tx: Float, tz: Float, d: Float) {
        if (d < 1e-4f) return
        val stepLen = minOf(f.kind.speed * DT, d)
        f.x += (tx - f.x) / d * stepLen
        f.z += (tz - f.z) / d * stepLen
        f.facing = atan2(tx - f.x, tz - f.z)
        f.moving = true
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

    private fun pick(f: Fighter): Any? {
        val foes = fighters.filter { it.alive && it.side != f.side }
        if (f.side == Side.Defend) {
            // Guards leave their post for anything that comes near it, and give up the chase further out.
            return foes.filter { hypot(it.x - f.postX, it.z - f.postZ) < GUARD_REACH }.minByOrNull { dist(f, it.x, it.z) }
        }
        foes.filter { dist(f, it.x, it.z) < AGGRO }.minByOrNull { dist(f, it.x, it.z) }?.let { return it }
        val standing = structures.filter { it.alive && it.site.hp > 0 }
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
        val t = fighters.filter { it.alive && it.side == Side.Attack && dist2(s, it) <= s.site.range }
            .minByOrNull { dist2(s, it) } ?: return
        s.timer = s.site.cooldown
        events += BattleEvent.Shot(s.x, s.z, 1.6f, t.x, t.z, tower = true)
        hurt(t, s.site.damage)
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
            if (d >= SPACING) continue
            val push = (SPACING - d) / 2
            val (nx, nz) = if (d < 1e-4f) (if (a.id < b.id) 1f to 0f else -1f to 0f) else dx / d to dz / d
            a.x -= nx * push; a.z -= nz * push
            b.x += nx * push; b.z += nz * push
        }
    }

    private fun checkEnd() {
        val attackers = fighters.count { it.alive && it.side == Side.Attack }
        ended = when {
            time >= limit -> true
            isDefence -> !holding || (wavesSent == waves.size && attackers == 0)
            structures.none { it.alive && it.site.hp > 0 } -> true
            // All troops sent and all of them down.
            deployed > 0 && attackers == 0 && reserve.values.sum() == 0 -> true
            else -> false
        }
    }

    private fun dist(f: Fighter, x: Float, z: Float) = hypot(x - f.x, z - f.z)
    private fun dist2(s: Structure, f: Fighter) = hypot(f.x - s.x, f.z - s.z)

    companion object {
        const val DT = 0.1f
        const val AGGRO = 2.2f
        const val GUARD_REACH = 4.5f
        const val SPACING = 0.42f
        const val DEPLOY_CLEARANCE = 1.3f
    }
}
