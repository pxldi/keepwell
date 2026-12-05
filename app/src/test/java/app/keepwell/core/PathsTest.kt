package app.keepwell.core

import org.junit.Assert.assertTrue
import org.junit.Test

class PathsTest {
    /** A late-game village the playthrough builds, laid out by the game's own spot picking. */
    private val village: GameState = run {
        var s = Playthrough.start()
        var d = java.time.LocalDate.of(2026, 1, 1)
        repeat(60) { s = Playthrough.day(s, d); d = d.plusDays(1) }
        s
    }

    @Test fun everyDoorWithRoomInFrontReachesTheHall() {
        val paths = Paths.tiles(village)
        val blocked = Paths.blocked(village)
        val hall = Paths.door(village.buildings.first { it.kind == Kind.Hall })
        // Flood the path tiles from the hall's door; every free door must be reached.
        val reached = mutableSetOf(hall)
        val queue = ArrayDeque(listOf(hall))
        while (queue.isNotEmpty()) {
            val (x, z) = queue.removeFirst()
            for (n in listOf(x + 1 to z, x - 1 to z, x to z + 1, x to z - 1)) if (n in paths && reached.add(n)) queue += n
        }
        for (b in village.buildings) {
            val d = Paths.door(b)
            if (d in blocked || d.first !in 0 until Village.SIZE || d.second !in 0 until Village.SIZE) continue
            assertTrue("${b.kind} door $d is on the path network", d in reached)
        }
    }

    @Test fun pathsNeverRunUnderABuilding() {
        val paths = Paths.tiles(village)
        assertTrue(paths.isNotEmpty())
        assertTrue((paths intersect Paths.blocked(village)).isEmpty())
    }

    @Test fun aVillageWithoutAHallHasNoPaths() {
        assertTrue(Paths.tiles(GameState()).isEmpty())
    }
}
