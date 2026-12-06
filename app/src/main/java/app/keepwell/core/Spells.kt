package app.keepwell.core

import kotlinx.serialization.Serializable

/**
 * A spell, brewed with embers at the ember shrine and used once in an attack (roadmap C2). It turns
 * focus minutes into power on the field and gives embers a use that comes back. The names are part
 * of the save format. [shrine] is the shrine level that opens it and [seconds] its brew time.
 */
@Serializable
enum class Spell(val label: String, val blurb: String, val cost: Int, val shrine: Int, val seconds: Int) {
    Rally("Rally horn", "Every troop on the field heals a fifth and moves faster for 6 seconds.", 20, 1, 120),
    Burst("Ember burst", "Fire falls where you tap: it hurts every raider and building within 2.5 tiles.", 30, 2, 180),
    Lift("Fog lift", "Clears the blight: bosses lose their fog and webs fall away for 10 seconds.", 40, 3, 240);

    /** The first Hearth level at which the shrine may reach [shrine]. */
    val hearth: Int get() = Kind.Shrine.maxLevel.indexOfFirst { it >= shrine } + 1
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

    /** Why [spell] cannot be brewed now, or null. Spells still brewing count against the shrine's room. */
    fun blocked(s: GameState, spell: Spell): String? = when {
        Village.level(s, Kind.Shrine) == 0 -> "Build an ember shrine first"
        Village.level(s, Kind.Shrine) < spell.shrine -> "Needs ember shrine level ${spell.shrine}"
        held(s) + Training.queuedSpells(s) >= capacity(s) -> "The shrine is full. Upgrade it to hold more"
        s.store.embers < spell.cost -> "Needs ${spell.cost - s.store.embers} more embers"
        else -> null
    }

    /** Pays for [spell] and puts it in the shrine's queue ([Training]); it is ready after its brew time. */
    fun brew(s: GameState, spell: Spell, now: Long): GameState? {
        if (blocked(s, spell) != null) return null
        return Training.brew(s, spell, now)
    }

    /** After an attack: the spells cast are gone from the shrine. */
    fun spend(s: GameState, cast: Map<Spell, Int>): GameState =
        if (cast.isEmpty()) s else s.copy(spells = Spell.entries.associateWith { ((s.spells[it] ?: 0) - (cast[it] ?: 0)).coerceAtLeast(0) }.filterValues { it > 0 })
}
