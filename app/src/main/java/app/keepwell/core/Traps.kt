package app.keepwell.core

import kotlinx.serialization.Serializable

/** A kind of trap. The names are part of the save format. */
@Serializable
enum class TrapKind(
    val label: String,
    val blurb: String,
    val cost: Stock,
    /** What putting it back costs after a raider set it off. */
    val rearm: Stock,
    val hearth: Int,
    val damage: Int,
    /** 0 hurts the one raider who stepped on it; more hurts every raider on foot within that many tiles. */
    val radius: Float,
    val model: String,
) {
    Spike("Spike pit", "Stakes under a mat of leaves. The raider who steps on it takes a heavy blow.", Stock(timber = 40), Stock(timber = 10), 2, 200, 0f, "trap_spike"),
    Fire("Fire jar", "A buried jar of pitch. It bursts into flame round the raider who treads on it.", Stock(timber = 60, embers = 5), Stock(timber = 15, embers = 2), 3, 90, 1.6f, "trap_fire"),
    ;

    val sprungModel: String get() = "${model}_sprung"
}

/** One trap on tile ([x], [z]). A sprung trap stays where it is and does nothing until re-armed. */
@Serializable
data class Trap(val x: Int, val z: Int, val kind: TrapKind, val armed: Boolean = true)

/**
 * Roadmap C5: hidden traps. They are cheap, raiders never see them (they are no battle site, so no
 * raider walks round or aims at one), and they fire once when a raider on foot steps on their tile.
 * One tap re-arms every sprung trap. Layout starts to matter: traps go where raiders walk.
 */
object Traps {
    /** How close to a trap's centre a raider has to come to set it off. */
    const val TRIGGER = 0.45f

    /** How many traps of [k] the village may have at Hearth [hearth]. */
    fun limit(k: TrapKind, hearth: Int): Int = if (hearth < k.hearth) 0 else when (k) {
        TrapKind.Spike -> hearth
        TrapKind.Fire -> hearth - 2
    }

    fun count(s: GameState, k: TrapKind) = s.traps.count { it.kind == k }

    fun at(s: GameState, x: Int, z: Int): Trap? = s.traps.firstOrNull { it.x == x && it.z == z }

    /** Why a trap of [k] cannot be set now, or null. */
    fun blocked(s: GameState, k: TrapKind): String? {
        val h = Village.hearth(s)
        return when {
            h < k.hearth -> "Opens at ${Village.hearthTitle(k.hearth)}"
            count(s, k) >= limit(k, h) -> "All ${limit(k, h)} are set. The next Hearth level allows more"
            !s.store.covers(k.cost) -> "Needs ${short(s.store, k.cost).describe()} more"
            else -> null
        }
    }

    private fun short(have: Stock, need: Stock) = Stock(
        maxOf(0, need.food - have.food), maxOf(0, need.timber - have.timber), maxOf(0, need.iron - have.iron), maxOf(0, need.embers - have.embers),
    )

    /** Whether tile ([x], [z]) is free for a trap: open ground inside the fog, with nothing on it ([Village.fits] counts traps). */
    fun fits(s: GameState, x: Int, z: Int): Boolean = Village.fits(s, 1, x, z)

    fun place(s: GameState, k: TrapKind, x: Int, z: Int): GameState? {
        if (blocked(s, k) != null || !fits(s, x, z)) return null
        return s.copy(store = s.store - k.cost, traps = s.traps + Trap(x, z, k))
    }

    /**
     * Moves the trap on ([x], [z]) to ([toX], [toZ]) for nothing, set or sprung as it was. Null when
     * there is no trap there or the new tile is taken.
     */
    fun move(s: GameState, x: Int, z: Int, toX: Int, toZ: Int): GameState? {
        val t = at(s, x, z) ?: return null
        val rest = s.traps - t
        if (!fits(s.copy(traps = rest), toX, toZ)) return null
        return s.copy(traps = rest + t.copy(x = toX, z = toZ))
    }

    /** Takes a trap up. Nothing it cost comes back, as with a wall taken down. */
    fun remove(s: GameState, x: Int, z: Int): GameState = s.copy(traps = s.traps.filterNot { it.x == x && it.z == z })

    fun sprung(s: GameState): List<Trap> = s.traps.filter { !it.armed }

    /** What re-arming every sprung trap costs. */
    fun rearmCost(s: GameState): Stock = sprung(s).fold(Stock()) { a, t -> a + t.kind.rearm }

    /** Re-arms every sprung trap in one go, or null when there is none or the store is short. */
    fun rearm(s: GameState): GameState? {
        val cost = rearmCost(s)
        if (sprung(s).isEmpty() || !s.store.covers(cost)) return null
        return s.copy(store = s.store - cost, traps = s.traps.map { it.copy(armed = true) })
    }

    /** After a defence: the traps at [fired] (indexes into the armed traps the battle was given) are sprung. */
    fun spend(s: GameState, fired: Set<Int>): GameState {
        if (fired.isEmpty()) return s
        val armed = s.traps.withIndex().filter { it.value.armed }.map { it.index }
        val hit = fired.mapNotNull { armed.getOrNull(it) }.toSet()
        return s.copy(traps = s.traps.mapIndexed { i, t -> if (i in hit) t.copy(armed = false) else t })
    }

    /** The armed traps, as the battle takes them. */
    fun armed(s: GameState): List<Trap> = s.traps.filter { it.armed }
}
