package app.keepwell.core

/**
 * Deeds are what the village can do today. Each habit kept while it is due, and each focus
 * session held to the end, gives one; starting a building or an upgrade, building an outpost and
 * launching an attack each take one. Resources say what you can afford, deeds say how much you
 * can do, so a skipped habit shows up as a thing left undone that evening.
 *
 * Unspent deeds carry over up to [cap], so a missed day still leaves something to do (PRODUCT.md:
 * a missed day costs momentum, never the village). Training, walls, traps, keepsakes, research,
 * moving and the daily defence take none.
 */
object Deeds {
    /** A new village, and a save from before deeds, starts with this many so nothing is blocked on day one. */
    const val START = 5

    /**
     * The most deeds the village holds: [BASE] plus [PER_LEVEL] per Hearth level. A steady player
     * uses one or two a day but saves up for a burst of building after a storage or a Hearth level,
     * up to 16 in a day in PlaythroughTest, so the cap stays well above the daily need.
     */
    const val BASE = 6
    const val PER_LEVEL = 2

    fun cap(s: GameState): Int = BASE + PER_LEVEL * Village.hearth(s)

    fun has(s: GameState): Boolean = s.deeds > 0

    /** Adds [n] deeds up to the cap. Deeds past the cap are never earned, so none is taken away. */
    fun gain(s: GameState, n: Int = 1): GameState = s.copy(deeds = (s.deeds + n).coerceAtMost(maxOf(cap(s), s.deeds)))

    fun spend(s: GameState): GameState = s.copy(deeds = (s.deeds - 1).coerceAtLeast(0))

    /** Why nothing can be started for lack of deeds, or null. */
    fun blocked(s: GameState): String? = if (has(s)) null else NONE

    const val NONE = "Needs a deed"
}
