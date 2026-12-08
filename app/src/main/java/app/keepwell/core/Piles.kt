package app.keepwell.core

/**
 * What came in and is not in the store yet waits in piles until the owner taps one to collect.
 * Food and timber pile up at the farms and the lumber camps: kept habits bring in the day's harvest
 * there. Anything else that does not fit the store ([Storage]) piles up too: food and timber at the
 * granary or timber yard, embers at the ember chest, iron at the forge, or by the Hearth while the
 * village has none of them. Nothing in a pile is ever lost; a tap takes what fits and the rest
 * stays for the next one, however long that takes.
 */
object Piles {
    /** The yard a resource piles up at whether or not the store has room, or null for one that goes to the store while it fits. */
    fun yard(r: Res): Kind? = when (r) {
        Res.Food -> Kind.Farm
        Res.Timber -> Kind.Lumber
        else -> null
    }

    /** Where the pile of [r] shows: its yard, else its storage, else the Hearth. */
    fun spot(s: GameState, r: Res): Kind {
        val choices = listOfNotNull(yard(r), Storage.kindOf(r))
        return choices.firstOrNull { k -> s.buildings.any { it.kind == k } } ?: Kind.Hall
    }

    /**
     * Puts [income] where it lands: food and timber on their pile when the village has the yard;
     * everything else in the store as far as it fits and on its pile beyond that.
     */
    fun receive(s: GameState, income: Stock): GameState {
        if (income.isEmpty) return s
        var pile = s.pile
        var store = s.store
        val room = Storage.room(s)
        for ((r, n) in income.parts) {
            if (n < 0) { store += Stock.of(r, n); continue }
            val yard = yard(r)
            val fits = if (yard != null && s.buildings.any { it.kind == yard }) 0 else minOf(n, room[r])
            store += Stock.of(r, fits)
            pile += Stock.of(r, n - fits)
        }
        return s.copy(pile = pile, store = store)
    }

    /**
     * Puts [amount] in the store as far as it fits, regardless of yards, and puts only what
     * overflows on its pile. Used for refunds of resources that came out of the store, and for
     * what a cleared find gives ([Wilds.clear]), which the owner already tapped for.
     */
    fun refund(s: GameState, amount: Stock): GameState {
        if (amount.isEmpty) return s
        var pile = s.pile
        var store = s.store
        val room = Storage.room(s)
        for ((r, n) in amount.parts) {
            if (n < 0) { store += Stock.of(r, n); continue }
            val fits = minOf(n, room[r])
            store += Stock.of(r, fits)
            pile += Stock.of(r, n - fits)
        }
        return s.copy(pile = pile, store = store)
    }

    /**
     * Everything that came in between [before] and [after], in the store and in the piles alike.
     * A result screen shows this: the store alone misses food and timber, which go to their yards.
     */
    fun gained(before: GameState, after: GameState): Stock =
        ((after.store + after.pile) - (before.store + before.pile)).let { d -> Res.entries.fold(Stock()) { a, r -> a + Stock.of(r, d[r].coerceAtLeast(0)) } }

    /** What came in between [before] and [after] and waits in a pile to be collected. */
    fun piled(before: GameState, after: GameState): Stock =
        (after.pile - before.pile).let { d -> Res.entries.fold(Stock()) { a, r -> a + Stock.of(r, d[r].coerceAtLeast(0)) } }

    /** What a collect would move to the store now: each pile as far as the store has room for it. */
    fun takes(s: GameState): Stock {
        val room = Storage.room(s)
        return Res.entries.fold(Stock()) { a, r -> a + Stock.of(r, minOf(s.pile[r], room[r]).coerceAtLeast(0)) }
    }

    /** Moves the piles to the store as far as it has room. What does not fit stays piled. */
    fun collect(s: GameState): GameState {
        val got = takes(s)
        return if (got.isEmpty) s else s.copy(store = s.store + got, pile = s.pile - got)
    }

    /** What one building of [kind] shows of [r]'s pile: the pile shared among the buildings it shows at. */
    fun at(s: GameState, kind: Kind, r: Res): Int {
        if (spot(s, r) != kind) return 0
        val n = s.buildings.count { it.kind == kind }
        return if (n == 0) 0 else (s.pile[r] + n - 1) / n
    }

    /** What one building of [kind] shows in its piles, every resource together. */
    fun at(s: GameState, kind: Kind): Int = Res.entries.sumOf { at(s, kind, it) }

    /** Whether a building of [kind] has something to collect. */
    fun ready(s: GameState, kind: Kind): Boolean = at(s, kind) > 0
}
