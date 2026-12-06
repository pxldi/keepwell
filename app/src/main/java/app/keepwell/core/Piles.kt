package app.keepwell.core

/**
 * Food and timber wait in a pile at the farms and the lumber camps until the owner taps one to
 * collect. A kept habit and the day's yield both land there. Nothing in a pile is ever lost: it
 * stays until the next tap, however long that takes. Iron and embers go straight to the store,
 * and so does food or timber while the village has no farm or lumber camp to pile it at.
 */
object Piles {
    /** The building a resource piles up at, or null for one that goes straight to the store. */
    fun yard(r: Res): Kind? = when (r) {
        Res.Food -> Kind.Farm
        Res.Timber -> Kind.Lumber
        else -> null
    }

    /** Puts [income] where it lands: food and timber on their pile when the village has the yard, the rest in the store. */
    fun receive(s: GameState, income: Stock): GameState {
        if (income.isEmpty) return s
        var pile = s.pile
        var store = s.store
        for ((r, n) in income.parts) {
            val yard = yard(r)
            if (yard != null && s.buildings.any { it.kind == yard }) pile += Stock.of(r, n) else store += Stock.of(r, n)
        }
        return s.copy(pile = pile, store = store)
    }

    /** Everything in the piles moves to the store. */
    fun collect(s: GameState): GameState =
        if (s.pile.isEmpty) s else s.copy(store = s.store + s.pile, pile = Stock())

    /** What one building of [kind] shows in its pile: the pile of its resource shared among the yards of that kind. */
    fun at(s: GameState, kind: Kind): Int {
        val r = Res.entries.firstOrNull { yard(it) == kind } ?: return 0
        val yards = s.buildings.count { it.kind == kind }
        return if (yards == 0) 0 else (s.pile[r] + yards - 1) / yards
    }

    /** Whether a building of [kind] has something to collect. */
    fun ready(s: GameState, kind: Kind): Boolean = at(s, kind) > 0
}
