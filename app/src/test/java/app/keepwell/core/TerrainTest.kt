package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/** Each raid's field is coloured to fit the camp: the palette every place and blight camp gets. */
class TerrainTest {
    @Test fun everyFixedPlaceHasItsPalette() {
        val want = mapOf(
            "den" to Terrain.Forest,
            "mill" to Terrain.Meadow,
            "camp" to Terrain.Meadow,
            "ford" to Terrain.Heath,
            "hill" to Terrain.Heath,
            "abbey" to Terrain.Blight,
            "varn" to Terrain.Blight,
            "reeds" to Terrain.Marsh,
            "bogcamp" to Terrain.Marsh,
            "farmstead" to Terrain.Marsh,
            "causeway" to Terrain.Marsh,
            "chapel" to Terrain.Marsh,
            "stilts" to Terrain.Marsh,
            "nest" to Terrain.Marsh,
        )
        assertEquals("every place is listed here", Campaign.TARGETS.map { it.id }.toSet(), want.keys)
        for (t in Campaign.TARGETS) assertEquals(t.id, want.getValue(t.id), t.ground)
    }

    @Test fun theMarshIsAlwaysMarsh() {
        assertTrue(Campaign.of(2).isNotEmpty())
        assertTrue(Campaign.of(2).all { it.ground == Terrain.Marsh })
    }

    @Test fun blightCampsAreAlwaysBlight() {
        val monday = LocalDate.of(2026, 12, 7)
        var seen = 0
        for (h in Incursions.HEARTH..Kind.Hall.levels.size) for (week in 0L..3L) {
            for (t in Incursions.of(Playthrough.villageAt(h), monday.plusWeeks(week))) {
                assertEquals(t.id, Terrain.Blight, t.ground)
                assertEquals("rebuilt from its id", Terrain.Blight, Campaign.target(t.id)!!.ground)
                seen++
            }
        }
        assertTrue(seen > 0)
        // A camp on the marsh map is blight too, not marsh.
        for (spot in Incursions.EDGES.getValue(2).indices) {
            val t = Campaign.target("blight-${monday.toEpochDay()}-1-5-2-$spot")!!
            assertEquals(2, t.campaign)
            assertEquals(Terrain.Blight, t.ground)
        }
    }

    @Test fun keysAreUniqueAndLowerCase() {
        val keys = Terrain.entries.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(keys.all { it == it.lowercase() })
    }

    /** Godot falls back to the meadow for a name it does not know, so a typo would pass unseen. */
    @Test fun godotKnowsEveryPalette() {
        val main = File("../godot/main.gd").readText()
        val palettes = main.substringAfter("const GROUND_PALETTES := {").substringBefore("\n}\n")
        for (t in Terrain.entries) assertTrue(t.key, palettes.contains("\"${t.key}\": {"))
    }
}
