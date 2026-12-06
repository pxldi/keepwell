package app.keepwell.core

import kotlinx.serialization.Serializable

/**
 * A spell, brewed with embers at the ember shrine and used once in an attack (roadmap C2). It turns
 * focus minutes into power on the field and gives embers a use that comes back. The names are part
 * of the save format.
 */
@Serializable
enum class Spell(val label: String, val blurb: String, val cost: Int, val hearth: Int) {
    Rally("Rally horn", "Every troop on the field heals a fifth and moves faster for 6 seconds.", 20, Keeper.HEARTH),
    Burst("Ember burst", "Fire falls where you tap: it hurts every raider and building within 2.5 tiles.", 30, 3),
    Lift("Fog lift", "Clears the blight: bosses lose their fog and webs fall away for 10 seconds.", 40, 4),
}

object Spells {
    const val RALLY_HEAL = 0.2f
    const val RALLY_SECONDS = 6f
    const val BURST_RADIUS = 2.5f
    const val BURST_DAMAGE = 140

    /** Buildings take this share of a burst's damage. */
    const val BURST_ON_BUILDINGS = 0.4f
    const val LIFT_SECONDS = 10f

    /** How many spells the shrine holds at each of its levels. */
    val CAPACITY = listOf(0, 2, 3, 4)

    fun capacity(s: GameState): Int = CAPACITY[Village.level(s, Kind.Shrine).coerceIn(0, CAPACITY.lastIndex)]

    fun held(s: GameState): Int = s.spells.values.sum()

    /** Why [spell] cannot be brewed now, or null. */
    fun blocked(s: GameState, spell: Spell): String? = when {
        Village.level(s, Kind.Shrine) == 0 -> "Build an ember shrine first"
        Village.hearth(s) < spell.hearth -> "Opens at ${Village.hearthTitle(spell.hearth)}"
        held(s) >= capacity(s) -> "The shrine is full. Upgrade it to hold more"
        s.store.embers < spell.cost -> "Needs ${spell.cost - s.store.embers} more embers"
        else -> null
    }

    fun brew(s: GameState, spell: Spell): GameState? {
        if (blocked(s, spell) != null) return null
        return s.copy(store = s.store - Stock(embers = spell.cost), spells = s.spells + (spell to (s.spells[spell] ?: 0) + 1))
    }

    /** After an attack: the spells cast are gone from the shrine. */
    fun spend(s: GameState, cast: Map<Spell, Int>): GameState =
        if (cast.isEmpty()) s else s.copy(spells = Spell.entries.associateWith { ((s.spells[it] ?: 0) - (cast[it] ?: 0)).coerceAtLeast(0) }.filterValues { it > 0 })
}
