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
        for (on in BarsOn.entries) assertTrue("$on shows iron at 0", Res.Iron !in on.bars(poor, Stock(iron = 5, timber = 5)))
        assertEquals(listOf(Res.Food, Res.Timber, Res.Embers), BarsOn.Village.bars(poor))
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
