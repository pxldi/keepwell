package app.keepwell.core

/**
 * How much the store holds, as in Clash of Clans. The Hearth holds a little of everything; the
 * granary, the timber yard and the ember chest hold more food, timber and embers, and the forge more
 * iron. Each Hearth level costs more than the level before holds alone, so it waits for storage.
 * Nothing is taken away: whatever does not fit waits in a pile ([Piles]), and a store that was
 * already over its limit (an older save, a refund) keeps all of it.
 */
object Storage {
    /** The building that holds more of [r], or null for iron, which only the Hearth and the forge hold. */
    fun kindOf(r: Res): Kind? = when (r) {
        Res.Food -> Kind.Granary
        Res.Timber -> Kind.TimberYard
        Res.Embers -> Kind.EmberChest
        Res.Iron -> null
    }

    /** The storage buildings, in the order the build sheet lists them. */
    val KINDS = listOf(Kind.Granary, Kind.TimberYard, Kind.EmberChest)

    /** How much of each resource the store holds. A village without a Hearth counts as Hearth 1. */
    fun cap(s: GameState): Stock {
        var total = Kind.Hall.levels[(Village.hearth(s) - 1).coerceIn(0, Kind.Hall.levels.lastIndex)].holds
        for (b in s.buildings) if (b.kind != Kind.Hall) total += b.spec.holds
        return total
    }

    /**
     * What holds [r]: the Hearth first, then each kind of building that holds some, with how many of
     * that kind stand and how much they hold together. The amounts add up to [cap].
     */
    fun holders(s: GameState, r: Res): List<Holder> {
        val hall = Kind.Hall.levels[(Village.hearth(s) - 1).coerceIn(0, Kind.Hall.levels.lastIndex)].holds[r]
        val rest = s.buildings.filter { it.kind != Kind.Hall && it.spec.holds[r] > 0 }.groupBy { it.kind }
            .map { (k, bs) -> Holder(k, bs.size, bs.sumOf { it.spec.holds[r] }) }
        return listOf(Holder(Kind.Hall, 1, hall)) + rest
    }

    /** How much more of each resource fits, never below zero. */
    fun room(s: GameState): Stock {
        val cap = cap(s)
        return Res.entries.fold(Stock()) { a, r -> a + Stock.of(r, (cap[r] - s.store[r]).coerceAtLeast(0)) }
    }

    /** True when [r] fills its store. */
    fun full(s: GameState, r: Res): Boolean = s.store[r] >= cap(s)[r]

    /** The share of the store [r] fills, for the HUD's bars: 1 when full or over. */
    fun fill(s: GameState, r: Res): Float {
        val c = cap(s)[r]
        return if (c <= 0) 1f else (s.store[r].toFloat() / c).coerceIn(0f, 1f)
    }

    /**
     * Why [cost] cannot be paid even with a full store, or null when the store could hold it: the
     * first resource it asks more of than the store holds, with the building that holds more.
     */
    fun tooBig(s: GameState, cost: Stock): String? {
        val cap = cap(s)
        val r = cost.parts.firstOrNull { (r, n) -> n > cap[r] && s.store[r] < n }?.first ?: return null
        val k = kindOf(r)
        return "The store holds only ${cap[r]} ${r.label}. " + if (k == null) "Upgrade the hearth or the forge" else "Build or upgrade ${aOrAn(k.label.lowercase())}"
    }
}

/** [count] buildings of [kind] that hold [amount] of a resource together ([Storage.holders]). */
data class Holder(val kind: Kind, val count: Int, val amount: Int)
