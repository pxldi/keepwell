package app.keepwell.ui

import androidx.compose.ui.unit.IntSize
import app.keepwell.core.Campaign
import app.keepwell.core.GameState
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

    @Test fun theCampFollowsTheDefenceAndTheRaiders() {
        val today = LocalDate.of(2026, 12, 6)
        assertEquals(Siege.Camp, Siege.of(GameState(), today, raiders = false))
        assertEquals(Siege.Raid, Siege.of(GameState(defendedOn = today), today, raiders = true))
        assertEquals(Siege.Ash, Siege.of(GameState(defendedOn = today), today, raiders = false))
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
