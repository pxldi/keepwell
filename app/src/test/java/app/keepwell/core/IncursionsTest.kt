package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Roadmap C6: blight camps at the fog edge, new every week, paying iron and embers. */
class IncursionsTest {
    private val monday = LocalDate.of(2026, 12, 7)

    @Test fun noCampsBeforeEmber() {
        assertTrue(Incursions.of(Playthrough.villageAt(2), monday).isEmpty())
    }

    @Test fun threeCampsAWeekThatTheIdRebuilds() {
        val s = Playthrough.villageAt(Incursions.HEARTH)
        val camps = Incursions.of(s, monday)
        assertEquals(Incursions.PER_WEEK, camps.size)
        assertEquals("a camp's spot is used once", camps.size, camps.map { it.id.split("-")[5] }.toSet().size)
        for (t in camps) {
            assertEquals(t, Campaign.target(t.id))
            assertTrue(Campaign.open(s, t))
            assertEquals("no steady-fortnight gate on a camp", null, Gates.blocked(s, t, monday))
            assertTrue("shown on its map", t in Campaign.places(s, monday, t.campaign))
            assertTrue("${t.name} pays iron", t.spoils.iron > 0 && t.spoils.embers > 0)
        }
        assertEquals("the same all week", camps.map { it.id }, Incursions.of(s, monday.plusDays(6)).map { it.id })
        assertNotEquals("new ones next week", camps.map { it.id }, Incursions.of(s, monday.plusDays(7)).map { it.id })
    }

    @Test fun aCampOnlyStandsWhereTheMapIsOpen() {
        val s = Playthrough.villageAt(Incursions.HEARTH)
        val map = Incursions.map(s)
        for (t in Incursions.of(s, monday)) {
            val region = Incursions.EDGES.getValue(map)[Incursions.spot(t.id)!!.second].region
            assertTrue(region == "home" || Campaign.open(s, Campaign.target(region)!!))
        }
    }

    @Test fun theArmyOfTheDayBreaksTheScoutsAndTheCampOnceAWeek() {
        for (h in Incursions.HEARTH..Kind.Hall.levels.size) {
            val s = Playthrough.villageAt(h)
            val camps = Incursions.of(s, monday)
            val army = Campaign.fitArmy(camps[0], Village.space(s))
            val r = Playthrough.attackWest(camps[0], army, s.troopLevels, seed = 1)
            assertTrue("Hearth $h: the scouts fall to a full army (${r.stars} stars)", r.stars > 0)
            val raided = Actions.settleRaid(s.copy(army = army), camps[0].id, r)
            assertTrue(raided.store.iron + raided.pile.iron > s.store.iron + s.pile.iron)
            assertTrue(Campaign.taken(raided, camps[0]))
            assertEquals("no star or place is recorded", s.stars, raided.stars)
            assertEquals(s.taken, raided.taken)
            // A second raid the same week pays nothing.
            assertEquals(Stock(), Campaign.spoils(raided, camps[0], r))
            assertFalse(Campaign.taken(raided, Incursions.of(raided, monday.plusDays(7))[0]))
        }
    }
}
