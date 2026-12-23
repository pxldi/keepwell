package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The village's hares and robins: scenery that hops between free tiles and runs from a tap. */
class CrittersTest {
    private val village = Start.village()

    @Test fun aVillageWithoutFindsStillHasAFewAnimals() {
        val all = Critters.of(village)
        assertEquals(listOf(CritterKind.Hare, CritterKind.Robin, CritterKind.Robin), all.map { it.kind })
    }

    @Test fun findsBringTheirAnimalsAndNeverMoreThanTheMost() {
        val day = LocalDate.of(2026, 12, 8)
        var s = Wilds.grow(village, day)
        for (n in 1L..4) {
            val d = day.plusDays(n)
            s = Wilds.grow(s.copy(activeDays = s.activeDays + d), d)
        }
        val all = Critters.of(s)
        assertTrue(all.size <= Critters.WILD)
        val homed = s.finds.standing.count { it.kind in setOf(FindKind.Berries, FindKind.Log, FindKind.Mushrooms) }
        assertEquals(minOf(Critters.WILD, homed + 3), all.size)
    }

    @Test fun clearingAFindLeavesTheOtherAnimalsWhereTheyWere() {
        val s = Wilds.grow(village, LocalDate.of(2026, 12, 8))
        val f = s.finds.standing.first()
        val after = Critters.of(Wilds.clear(s, f.x, f.z)!!)
        val before = Critters.of(s)
        for (c in after) assertTrue("$c stays", c in before)
    }

    @Test fun theSameVillageHasTheSameAnimals() {
        assertEquals(Critters.of(village), Critters.of(village))
    }

    @Test fun animalsHopOnlyOnFreeGround() {
        for (c in Critters.of(village)) for ((x, z) in c.spots) {
            assertTrue("$c hops on open ground", Village.fits(village, 1, x.toInt(), z.toInt()))
        }
    }

    @Test fun aRestingAnimalSitsOnTheGroundAndAHopLeavesIt() {
        val c = Critters.of(village).first()
        val poses = (0 until 400).map { Critters.pose(c, it * 0.05f) }
        assertTrue(poses.any { it.y == 0f })
        assertTrue(poses.any { it.y > 0f })
        assertTrue(poses.all { it.visible && it.y <= c.kind.height + 1e-4f })
    }

    @Test fun aFrightenedAnimalRunsOffAndComesBack() {
        val c = Critters.of(village).first()
        val at = 10f
        val still = Critters.pose(c, at)
        val running = Critters.pose(c, at + 0.5f, fled = at)
        assertTrue(running.visible)
        assertTrue("it runs away from the camera", running.x + running.z < still.x + still.z)
        assertFalse(Critters.pose(c, at + Critters.FLEE + 1f, fled = at).visible)
        assertEquals(Critters.pose(c, at + Critters.AWAY + 1f), Critters.pose(c, at + Critters.AWAY + 1f, fled = at))
    }

    @Test fun aTapNearAnAnimalPicksItAndATapAwayPicksNone() {
        val spots = floatArrayOf(10.5f, 10.5f, 14.5f, 12.5f)
        assertEquals(1, Critters.pick(spots, 2, 14.4f, 12.6f))
        assertNull(Critters.pick(spots, 2, 12f, 12f))
    }
}
