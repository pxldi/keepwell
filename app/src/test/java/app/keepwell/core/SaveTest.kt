package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SaveTest {
    private val day = LocalDate.of(2026, 12, 4)

    private val full = GameState(
        balance = 96,
        xp = 140,
        habits = listOf(
            Habit("read", "Read", Schedule.Daily, "1 page", setOf(day, day.minusDays(1))),
            Habit("run", "Run", Schedule.TimesPerWeek(3), null, setOf(day.minusDays(2))),
        ),
        tasks = listOf(Task("tax", "Tax letter", listOf(Step("Open the envelope", done = true), Step("Post it")))),
        world = listOf(Placed("fern", -0.2f, 0.12f, Growth.Grown, 8), Placed("log", -0.04f, 0.27f)),
        mood = Mood.Curled,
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
        val s = Save.decode("""{"version":1,"state":{"balance":5,"later":"field"}}""")
        assertEquals(GameState(balance = 5), s)
    }

    @Test fun refusesFilesFromANewerVersion() {
        assertThrows(IllegalArgumentException::class.java) {
            Save.decode("""{"version":${Save.CURRENT + 1},"state":{}}""")
        }
    }
}
