package app.keepwell.ui

import app.keepwell.core.GameState
import app.keepwell.core.Res
import app.keepwell.core.Res.Embers
import app.keepwell.core.Res.Food
import app.keepwell.core.Res.Iron
import app.keepwell.core.Res.Timber
import app.keepwell.core.Stock

/**
 * Every screen and sheet that can have storage chips over it, with the resources something on it
 * costs or pays. A [priced] place shows the resources of the one price it is about, such as a
 * building's next level. The table in docs/UI.md lists the same; a new screen gets a line here.
 */
enum class BarsOn(private val fixed: List<Res>, val priced: Boolean = false) {
    /** The village with nothing open: habits and buildings pay food, timber and embers, raids pay iron. */
    Village(listOf(Food, Timber, Iron, Embers)),
    /** Today and the editor spend nothing, and the owner wants the list uncluttered. */
    Today(emptyList()),
    Editor(emptyList()),
    Sound(emptyList()),
    /** The weekly chronicle looks back and spends nothing. */
    Chronicle(emptyList()),
    /** The evening close looks back on the day and spends nothing. */
    Evening(emptyList()),
    /** The build list, whose buildings cost all four. */
    Build(listOf(Food, Timber, Iron, Embers)),
    /** The walls tab and laying a wall: tiles cost timber, and iron from the third level. */
    Walls(listOf(Timber, Iron)),
    /** Placing a new building: what it costs. */
    Placing(emptyList(), priced = true),
    /** A building's sheet: what its next level costs. */
    Building(emptyList(), priced = true),
    /** A building still going up: nothing to pay. */
    Site(emptyList()),
    /** A goal building is raised with embers. */
    Goal(listOf(Embers)),
    /** A wall tile's upgrades cost timber and iron. */
    Wall(listOf(Timber, Iron)),
    /** The trader takes food and timber and sells food and iron. */
    Trader(listOf(Food, Timber, Iron)),
    /** Saying yes to a harder habit pays embers. */
    Growth(listOf(Embers)),
    /** The army camp: troops cost food, and some timber and iron. */
    Troops(listOf(Food, Timber, Iron)),
    /** The forge's research costs food and iron. */
    Forge(listOf(Food, Iron)),
    /** The ember shrine brews spells from embers. */
    Shrine(listOf(Embers)),
    ;

    /**
     * The chips to draw here, in the HUD's order. Iron stays hidden until the store holds some or a
     * price here needs it, so a new owner meets it with their first raid or the forge. Once seen it
     * stays, even at nothing ([Hud.out]).
     */
    fun bars(store: Stock, price: Stock = Stock(), seen: Set<Res> = emptySet()): List<Res> {
        val wanted = if (priced) price.parts.map { it.first } else fixed
        return Res.entries.filter { it in wanted && Hud.out(it, store, price, seen) }
    }

    fun bars(s: GameState, price: Stock = Stock()): List<Res> = bars(s.store, price, s.seen)
}

/** Where each resource sits in the HUD, when it first shows, and what its first showing says. */
object Hud {
    /** Habits pay food and timber from the first day, and every building costs embers, so these three show from the start. */
    val FromStart = setOf(Food, Timber, Embers)

    /** The large chips with a full-panel storage bar, ordered top-to-bottom: gold (timber), dew (food), iron. */
    val Primary = listOf(Timber, Food, Iron)

    /** The compact chip at the bottom: embers. */
    val Secondary = listOf(Embers)

    /** How long a resource met for the first time keeps its gold rim and banner, in milliseconds. */
    const val FRESH_MS = 5_000L

    fun out(r: Res, store: Stock, price: Stock, seen: Set<Res>): Boolean =
        r in FromStart || r in seen || store[r] > 0 || price[r] > 0

    /** Whether showing [r] now is the owner's first sight of it. */
    fun fresh(r: Res, seen: Set<Res>): Boolean = r !in FromStart && r !in seen

    /** The banner for a resource's first showing: a title and where it comes from. */
    fun news(r: Res): Pair<String, String>? = when (r) {
        Iron -> "New: iron" to "Attacks and defences pay it. The forge and higher building levels use it."
        else -> null
    }
}
