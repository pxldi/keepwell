package app.keepwell.ui

import androidx.compose.ui.unit.IntSize
import app.keepwell.core.Campaign
import java.io.File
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
