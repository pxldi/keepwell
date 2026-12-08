package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Finds: wild things grow into the village on kept days, and a tap clears them for what they pay. */
class WildsTest {
    private val day = LocalDate.of(2026, 12, 8)

    private fun village(): GameState = Start.village().copy(store = Stock(), pile = Stock())

    @Test fun theFirstOpenGrowsTheSeedAtOnce() {
        val s = Wilds.grow(village(), day)
        assertEquals(Wilds.SEED, s.finds.standing.size)
        assertEquals(day, s.finds.grown)
        assertSame("nothing more the same day", s, Wilds.grow(s, day))
    }

    @Test fun nothingGrowsDuringTheTour() {
        val s = village().copy(tour = Tour.Keep)
        assertSame(s, Wilds.grow(s, day))
    }

    @Test fun aKeptDayGrowsOneAndADayWithoutAKeepGrowsNone() {
        val seeded = Wilds.grow(village(), day)
        val next = day.plusDays(1)
        assertSame("the day is not kept yet", seeded, Wilds.grow(seeded, next))
        val kept = Wilds.grow(seeded.copy(activeDays = seeded.activeDays + next), next)
        assertEquals(Wilds.SEED + 1, kept.finds.standing.size)
    }

    @Test fun neverMoreThanTheMostAtOnce() {
        var s = Wilds.grow(village(), day)
        for (n in 1L..10) {
            val d = day.plusDays(n)
            s = Wilds.grow(s.copy(activeDays = s.activeDays + d), d)
        }
        assertEquals(Wilds.MAX, s.finds.standing.size)
    }

    @Test fun findsGrowOnOpenFreeGroundApartFromEachOther() {
        var s = Wilds.grow(village(), day)
        for (n in 1L..2) {
            val d = day.plusDays(n)
            s = Wilds.grow(s.copy(activeDays = s.activeDays + d), d)
        }
        for (f in s.finds.standing) {
            assertTrue("$f stands on open ground", Village.fits(s, 1, f.x, f.z))
            for (b in s.buildings) {
                val near = f.x >= b.x - 1 && f.x < b.x + b.kind.size + 1 && f.z >= b.z - 1 && f.z < b.z + b.kind.size + 1
                assertTrue("$f keeps a tile of grass round ${b.kind}", !near)
            }
            for (o in s.finds.standing - f) assertTrue("$f has no find next to it", maxOf(kotlin.math.abs(o.x - f.x), kotlin.math.abs(o.z - f.z)) > 1)
        }
    }

    @Test fun findsGrowNearTheHearthWhereTheCameraRests() {
        val s = Wilds.grow(village(), day)
        val hall = s.buildings.first { it.kind == Kind.Hall }
        val cx = hall.x + hall.kind.size / 2f
        val cz = hall.z + hall.kind.size / 2f
        for (f in s.finds.standing) {
            val across = (f.x + 0.5f - cx) - (f.z + 0.5f - cz)
            val down = (f.x + 0.5f - cx) + (f.z + 0.5f - cz)
            assertTrue("$f is near the Hearth on screen", kotlin.math.abs(across) < 5f && kotlin.math.abs(down) < 12f)
        }
    }

    @Test fun growingIsTheSameEveryTime() {
        assertEquals(Wilds.grow(village(), day), Wilds.grow(village(), day))
    }

    @Test fun aTapClearsAFindAndPaysIt() {
        val s = Wilds.grow(village(), day)
        val f = s.finds.standing.first()
        val cleared = Wilds.clear(s, f.x, f.z)!!
        assertNull(Wilds.at(cleared, f.x, f.z))
        assertEquals(1, cleared.finds.cleared)
        assertEquals(Wilds.pays(s, f.kind), Piles.gained(s, cleared))
        assertNull("a second tap finds nothing", Wilds.clear(cleared, f.x, f.z))
    }

    @Test fun findsPayMoreAtAHigherHearth() {
        val spark = village()
        val ember = spark.copy(buildings = spark.buildings.map { if (it.kind == Kind.Hall) it.copy(level = 3) else it })
        assertEquals(Stock(timber = 15), Wilds.pays(spark, FindKind.Log))
        assertEquals(Stock(timber = 30), Wilds.pays(ember, FindKind.Log))
        assertEquals(Stock(iron = 6), Wilds.pays(ember, FindKind.Boulder))
    }

    @Test fun findsNeverBlockAPlacementAndBuildingOnOneClearsIt() {
        val s = Wilds.grow(village(), day)
        val f = s.finds.standing.first()
        assertTrue(Village.fits(s, 1, f.x, f.z))
        val built = s.copy(walls = s.walls + Wall(f.x, f.z))
        val settled = Wilds.settle(built)
        assertNull(Wilds.at(settled, f.x, f.z))
        assertEquals(Wilds.pays(s, f.kind), Piles.gained(built, settled))
        assertSame("finds on free ground stay", s, Wilds.settle(s))
    }

    @Test fun findsNeverGrowBehindABuildingAndOneBuiltInFrontClearsThem() {
        var s = Wilds.grow(village(), day)
        for (n in 1L..2) {
            val d = day.plusDays(n)
            s = Wilds.grow(s.copy(activeDays = s.activeDays + d), d)
        }
        for (f in s.finds.standing) assertTrue("$f is in sight", !Wilds.hidden(s, f.x, f.z))
        val f = s.finds.standing.first()
        val inFront = s.copy(buildings = s.buildings + Building(99, Kind.House, 1, f.x + 1, f.z + 1))
        assertTrue(Wilds.hidden(inFront, f.x, f.z))
        val settled = Wilds.settle(inFront)
        assertNull(Wilds.at(settled, f.x, f.z))
        assertEquals(Wilds.pays(s, f.kind), Piles.gained(inFront, settled))
    }

    @Test fun findsSurviveASave() {
        val s = Wilds.grow(village(), day)
        assertEquals(s.finds, Save.decode(Save.encode(s)).finds)
        assertNotNull(Save.decode(Save.encode(GameState())).finds)
    }
}
