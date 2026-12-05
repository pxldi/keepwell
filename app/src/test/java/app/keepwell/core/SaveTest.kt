package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SaveTest {
    private val day = LocalDate.of(2026, 12, 4)

    private val full = GameState(
        habits = listOf(
            Habit("read", "Read", Schedule.Daily, "1 page", setOf(day, day.minusDays(1)), yields = Res.Lore),
            Habit("run", "Run", Schedule.TimesPerWeek(3), null, setOf(day.minusDays(2))),
        ),
        tasks = listOf(Task("tax", "Tax letter", listOf(Step("Open the envelope", done = true), Step("Post it")))),
        store = Stock(food = 12, iron = 3, relics = 1),
        buildings = listOf(Building(1, Kind.Hall, 2, 6, 6), Building(2, Kind.House, 1, 2, 3)),
        army = mapOf(Troop.Warden to 4, Troop.Archer to 2),
        sites = listOf(Construction(3, Kind.Farm, 1, 0, 0, 120_000L)),
        clock = 1_000L,
        troopLevels = mapOf(Troop.Archer to 2),
        taken = setOf("den"),
        stars = mapOf("den" to 3, "mill" to 0),
        defendedOn = day,
        banners = 2,
        nextId = 3,
        activeDays = setOf(day, day.minusDays(3)),
    )

    @Test fun roundTripKeepsEverything() {
        assertEquals(full, Save.decode(Save.encode(full)))
    }

    @Test fun daysAreIsoStrings() {
        assertTrue(Save.encode(full).contains("\"2026-12-04\""))
    }

    @Test fun schedulesUseStableNames() {
        val text = Save.encode(full)
        assertTrue(text.contains("\"type\":\"daily\""))
        assertTrue(text.contains("\"type\":\"per-week\""))
    }

    @Test fun missingFieldsTakeDefaultsAndUnknownOnesAreIgnored() {
        val s = Save.decode("""{"version":1,"state":{"banners":5,"later":"field"}}""")
        assertEquals(GameState(banners = 5), s)
    }

    @Test fun enumsAreStoredByName() {
        val text = Save.encode(full)
        assertTrue(text.contains("\"Hall\""))
        assertTrue(text.contains("\"Warden\":4"))
    }

    @Test fun versionOneVillagesMoveToTheMiddleOfTheBiggerPlot() {
        val old = Save.encode(full).replace("\"version\":${Save.CURRENT}", "\"version\":1")
        val s = Save.decode(old)
        val shift = (Village.SIZE - 16) / 2
        assertEquals(full.buildings.map { it.x + shift to it.z + shift }, s.buildings.map { it.x to it.z })
        assertEquals(full.sites.map { it.x + shift to it.z + shift }, s.sites.map { it.x to it.z })
        assertEquals("the checker under a building stays the same colour", 0, shift % 2)
    }

    @Test fun refusesFilesFromANewerVersion() {
        assertThrows(IllegalArgumentException::class.java) {
            Save.decode("""{"version":${Save.CURRENT + 1},"state":{}}""")
        }
    }
}
