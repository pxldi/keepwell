package app.keepwell.ui

import app.keepwell.core.Res
import app.keepwell.core.Res.Embers
import app.keepwell.core.Res.Food
import app.keepwell.core.Res.Iron
import app.keepwell.core.Res.Timber
import app.keepwell.core.Stock

/**
 * Every screen and sheet that can have storage bars over it, with the resources something on it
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
    /** Raids and defences pay food, timber and iron. */
    Battle(listOf(Food, Timber, Iron)),
    /** The army camp: troops cost food, and some timber and iron. */
    Troops(listOf(Food, Timber, Iron)),
    /** The forge's research costs food and iron. */
    Forge(listOf(Food, Iron)),
    /** The ember shrine brews spells from embers. */
    Shrine(listOf(Embers)),
    ;

    /**
     * The bars to draw here, in the HUD's order. Iron stays hidden until the store holds some, so
     * a new owner meets it with their first raid; costs in red already say when it is missing.
     */
    fun bars(store: Stock, price: Stock = Stock()): List<Res> {
        val wanted = if (priced) price.parts.map { it.first } else fixed
        return Res.entries.filter { it in wanted && (it != Iron || store.iron > 0) }
    }
}
