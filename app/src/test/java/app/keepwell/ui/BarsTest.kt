package app.keepwell.ui

import app.keepwell.core.Res
import app.keepwell.core.Stock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BarsTest {
    private val rich = Stock(food = 10, timber = 10, iron = 10, embers = 10)

    @Test fun ironHidesUntilTheStoreHoldsSome() {
        val poor = rich.copy(iron = 0)
        for (on in BarsOn.entries) assertTrue("$on shows iron at 0", Res.Iron !in on.bars(poor, Stock(timber = 5)))
        assertEquals(listOf(Res.Food, Res.Timber, Res.Embers), BarsOn.Village.bars(poor))
    }

    @Test fun ironShowsWhenAPriceNeedsItOrOnceSeen() {
        val poor = rich.copy(iron = 0)
        assertEquals(listOf(Res.Iron, Res.Embers), BarsOn.Placing.bars(poor, Stock(iron = 10, embers = 20)))
        assertEquals(listOf(Res.Food, Res.Timber, Res.Iron, Res.Embers), BarsOn.Village.bars(poor, seen = setOf(Res.Iron)))
    }

    @Test fun onlyIronHasANewMoment() {
        assertEquals(listOf(Res.Iron), Res.entries.filter { Hud.fresh(it, emptySet()) })
        assertTrue(Res.entries.none { Hud.fresh(it, setOf(Res.Iron)) })
        assertTrue(Hud.news(Res.Iron) != null)
    }

    @Test fun eachResourceHasOnePlaceInTheHud() {
        assertEquals(Res.entries.toSet(), (Hud.Primary + Hud.Secondary).toSet())
        assertEquals(4, (Hud.Primary + Hud.Secondary).size)
    }

    @Test fun theArmyCampShowsWhatTroopsCost() {
        assertEquals(listOf(Res.Food, Res.Timber, Res.Iron), BarsOn.Troops.bars(rich))
        assertEquals(listOf(Res.Food, Res.Iron), BarsOn.Forge.bars(rich))
    }

    @Test fun aPricedPlaceShowsItsPriceInHudOrder() {
        assertEquals(listOf(Res.Timber, Res.Embers), BarsOn.Building.bars(rich, Stock(embers = 15, timber = 100)))
        assertEquals(emptyList<Res>(), BarsOn.Building.bars(rich))
    }

    @Test fun sheetsThatSpendNothingShowNoBars() {
        for (on in listOf(BarsOn.Today, BarsOn.Editor, BarsOn.Sound, BarsOn.Site)) assertEquals(emptyList<Res>(), on.bars(rich))
    }
}
