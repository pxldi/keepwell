package app.keepwell.ui

import androidx.compose.ui.unit.IntSize
import app.keepwell.core.Building
import app.keepwell.core.Campaign
import app.keepwell.core.GameState
import app.keepwell.core.Kind
import java.io.File
import java.time.LocalDate
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CampaignMapTest {
    private val dir = File("src/main/assets/models")

    @Test fun everyPlaceHasASpotOnItsMap() {
        for (t in Campaign.TARGETS) {
            assertTrue("${t.id} has no spot", t.id in CampaignMap.board(t.campaign).spots)
        }
    }

    @Test fun everyPlaceAndMapHasItsModels() {
        val names = Campaign.TARGETS.map { "lm_${it.id}" } + listOf("lm_ring", "lm_flag", "map_puff") +
            listOf("leaf_a", "leaf_b", "leaf_c", "pine_a", "pine_b").map { "map_tree_$it" } +
            listOf(CampaignMap.VALE, CampaignMap.MARSH).flatMap { b -> listOf("ground", "trees", "clouds").map { "${b.name}_$it" } }
        val missing = names.filterNot { File(dir, "$it.glb").exists() }
        assertTrue("missing: $missing", missing.isEmpty())
    }

    @Test fun everyModelOfTheHearthAndTheRaiderCampExists() {
        for (map in Campaign.CAMPAIGNS.keys) for (siege in Siege.entries) {
            val names = campaignScene(GameState(), map, Campaign.of(map).first().id, siege = siege).items.mapNotNull { it.m }
            val missing = names.filterNot { File(dir, "$it.glb").exists() }
            assertTrue("map $map, $siege: missing $missing", missing.isEmpty())
        }
    }

    /** The camp stands outside the Hearth's ring and clear of every place and fog-edge camp. */
    @Test fun theRaiderCampStandsClearOfHomeAndEveryPlace() {
        for (b in listOf(CampaignMap.VALE, CampaignMap.MARSH)) {
            val c = b.siege
            assertTrue("${b.name}: camp too near home", hypot(c.x - b.home.first, c.z - b.home.third) >= 4.5f)
            for (p in b.spots.values + b.edges) {
                assertTrue("${b.name}: camp too near ${p.x}, ${p.z}", hypot(c.x - p.x, c.z - p.z) >= 5.5f)
            }
            assertEquals(c, b.spot(CampaignMap.SIEGE))
        }
    }

    @Test fun theCampFollowsTheDefence() {
        val today = LocalDate.of(2026, 12, 6)
        val towered = GameState(buildings = listOf(Building(1, Kind.Tower, 1, 4, 4)))
        assertEquals("no tower, no defence on offer", Siege.Waiting, Siege.of(GameState(), today))
        assertEquals(Siege.Camp, Siege.of(towered, today))
        assertEquals(Siege.Ash, Siege.of(towered.copy(defendedOn = today), today))
    }

    @Test fun aMapPreloadsEveryModelItCanComeToShow() {
        val day = LocalDate.of(2026, 12, 7)
        val all = Campaign.TARGETS.map { it.id }
        val states = listOf(GameState(), GameState(taken = all.toSet(), stars = all.associateWith { 3 }))
        for (map in listOf(1, 2)) {
            val preload = preload(map)
            for (s in states) for (siege in Siege.entries) {
                // The land, woods, cloud and the Hearth are in the scene from the first time it shows.
                val shown = campaignScene(s, map, all.first(), day, siege).items.filterNot { it.k in setOf("board", "trees", "clouds", "home.hearth") }
                val missing = shown.mapNotNull { it.m }.filterNot { it in preload }
                assertTrue("map $map does not preload $missing", missing.isEmpty())
            }
            val absent = preload.filterNot { File(dir, "$it.glb").exists() }
            assertTrue("no model for $absent", absent.isEmpty())
        }
    }

    @Test fun aCampRaidedAgainIsNeverNext() {
        val vale = Campaign.of(1)
        val camp = vale.first { it.repeatable }
        val done = GameState(taken = vale.filterNot { it.repeatable }.map { it.id }.toSet(), stars = vale.associate { it.id to 3 })
        assertEquals("den", nextGoal(GameState())?.id)
        // The audit's finished Vale: the camp showed Next on its plaque and Again on its card.
        assertEquals(null, nextGoal(done, 1))
        assertEquals(camp, firstPick(done, 1))
        assertEquals(camp, firstPick(done))
    }

    @Test fun aFinishedMapPointsAtTheOpenOne() {
        val vale = Campaign.of(1)
        val done = GameState(taken = vale.filterNot { it.repeatable }.map { it.id }.toSet(), stars = vale.associate { it.id to 3 })
        // The Marsh waits for Hearth 4, so the finished Vale points nowhere yet.
        assertEquals(null, elsewhere(done, 1))
        val later = app.keepwell.core.Playthrough.villageAt(4).let { it.copy(taken = done.taken, stars = done.stars) }
        val first = Campaign.of(2).first()
        assertEquals(first, elsewhere(later, 1))
        assertEquals(first, firstPick(later))
        // A map with a place left to take points nowhere.
        assertEquals(null, elsewhere(later, 2))
        assertEquals(null, elsewhere(GameState(), 1))
    }

    @Test fun everyPlaceHasAFlagSpot() {
        for (t in Campaign.TARGETS) assertTrue("${t.id} has no flag spot", t.id in CampaignMap.FLAGS)
    }

    /** The camera looks at its target, so a point there lands in the middle of the view. */
    @Test fun theTargetProjectsToTheMiddle() {
        val size = IntSize(1080, 2400)
        val at = CampaignMap.screen(CampaignMap.Spot(0f, 0f, 5f, top = 0f), 5f, size)
        assertEquals(540f, at.x, 0.5f)
        assertEquals(1200f, at.y, 0.5f)
        // Further away is higher up the screen.
        assertTrue(CampaignMap.screen(CampaignMap.Spot(0f, 0f, -5f, top = 0f), 5f, size).y < 1200f)
    }
}
