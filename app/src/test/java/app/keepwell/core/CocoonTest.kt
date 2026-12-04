package app.keepwell.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class CocoonTest {
    private val today = LocalDate.of(2026, 12, 4)
    private fun days(n: Int) = (1..n).map { today.minusDays(it.toLong()) }.toSet()

    @Test fun aCocoonForEverySevenActiveDays() {
        assertEquals(0, Rules.cocoonsWaiting(GameState(activeDays = days(6))))
        assertEquals(1, Rules.cocoonsWaiting(GameState(activeDays = days(7))))
        assertEquals(2, Rules.cocoonsWaiting(GameState(activeDays = days(15))))
        assertEquals(1, Rules.cocoonsWaiting(GameState(activeDays = days(15), hatched = 1)))
    }

    @Test fun hatchingKeepsTheCritterAndUsesOneCocoon() {
        val s = Actions.hatch(GameState(activeDays = days(7)), Critter("snail", 1))
        assertEquals(listOf(Critter("isopod"), Critter("snail", 1)), s.critters)
        assertEquals(0, Rules.cocoonsWaiting(s))
    }

    @Test fun noCocoonNoHatch() {
        val s = GameState(activeDays = days(6))
        assertSame(s, Actions.hatch(s, Critter("newt")))
    }

    @Test fun theRollFollowsTheWeights() {
        // Weights 45, 35, 15, 5 out of 100.
        assertEquals("isopod", Rules.hatch(emptyList(), 0.0).species)
        assertEquals("isopod", Rules.hatch(emptyList(), 0.449).species)
        assertEquals("snail", Rules.hatch(emptyList(), 0.45).species)
        assertEquals("newt", Rules.hatch(emptyList(), 0.85).species)
        assertEquals("firefly", Rules.hatch(emptyList(), 0.99).species)
        assertEquals("firefly", Rules.hatch(emptyList(), 1.0).species)
    }

    @Test fun aDuplicateComesInTheNextColour() {
        assertEquals(Critter("isopod", 1), Rules.hatch(listOf(Critter("isopod")), 0.0))
        assertEquals(Critter("isopod", 0), Rules.hatch(listOf(Critter("isopod", 1)), 0.0))
    }

    @Test fun aSpeciesWithEveryColourKeptLeavesTheDraw() {
        val isopods = (0..2).map { Critter("isopod", it) }
        // 0.0 would be an isopod; with all three kept the draw starts at the snail.
        assertEquals(Critter("snail", 0), Rules.hatch(isopods, 0.0))
    }

    @Test fun withEverythingKeptAnySpeciesComesAgain() {
        val all = Rules.SPECIES.flatMap { sp -> sp.colours.indices.map { Critter(sp.id, it) } }
        val c = Rules.hatch(all, 0.0)
        assertEquals("isopod", c.species)
        assertTrue(c.variant in 0..2)
    }

    @Test fun anOldSaveKeepsItsIsopodAndOwesItsCocoons() {
        val v1 = """{"version":1,"state":{"balance":5,"activeDays":[${days(8).joinToString { "\"$it\"" }}]}}"""
        val s = Save.decode(v1)
        assertEquals(listOf(Critter("isopod")), s.critters)
        assertEquals(1, Rules.cocoonsWaiting(s))
    }

    @Test fun crittersSurviveASave() {
        val s = Actions.hatch(GameState(activeDays = days(7)), Critter("firefly", 2))
        assertEquals(s, Save.decode(Save.encode(s)))
    }

    @Test fun describeUsesTheRightArticle() {
        assertEquals("An amber isopod", Rules.describe(Critter("isopod", 1)))
        assertEquals("A slate isopod", Rules.describe(Critter("isopod")))
        assertEquals("An ember newt", Rules.describe(Critter("newt")))
        assertEquals("A companion", Rules.describe(Critter("axolotl")))
    }
}
