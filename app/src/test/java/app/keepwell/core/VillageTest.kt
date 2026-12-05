package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VillageTest {
    private val day = LocalDate.of(2026, 12, 4)
    private val start = Start.village()
    private val t0 = 1_000_000_000L
    private val later = t0 + 24 * 3_600_000L

    /** The corner of the open ground at Hearth 1. */
    private val o = Village.openStart(1)

    /** Builds [k] at [x], [z] and waits until the builders are done. */
    private fun built(s: GameState, k: Kind, x: Int, z: Int) = Actions.advance(Actions.build(s, k, x, z, t0)!!, later)

    @Test fun theFirstSessionCanBuildAndWinTheFirstFight() {
        var s = start
        for (k in listOf(Kind.Barracks, Kind.House)) {
            val spot = Village.freeSpot(s, k)!!
            s = Actions.build(s, k, spot.first, spot.second, t0) ?: error("could not build $k with ${s.store}")
        }
        s = Actions.advance(s, later)
        for (k in listOf(Kind.Barracks, Kind.House)) {
            assertEquals(1, Village.count(s, k))
        }
        val den = Campaign.target("den")!!
        assertTrue(Campaign.open(s, den))
        val r = Playthrough.attackWest(den, s.army, s.troopLevels, seed = 1)
        s = Actions.settleRaid(s, "den", r)
        assertTrue("den" in s.taken)
        assertTrue(Campaign.open(s, Campaign.target("mill")!!))
    }

    @Test fun buildingsNeedRoomMoneyAndTheirAge() {
        val hall = start.buildings.single()
        assertNull("no room on the hall", Actions.build(start, Kind.House, hall.x, hall.z, t0))
        assertNull("too poor", Actions.build(start.copy(store = Stock()), Kind.House, o, o, t0))
        assertNull("forge needs age II", Actions.build(start.copy(store = Stock(9999, 9999, 9999, 9999, 9999, 9, 9999)), Kind.Forge, o, o, t0))
        val built = Actions.build(start, Kind.House, o, o, t0)!!
        assertEquals(start.store - Kind.House.levels[0].cost, built.store)
        assertFalse(Village.fits(built, 2, o + 1, o + 1))
        assertNull("nothing new goes under the fog", Actions.build(start, Kind.House, o - 2, o, t0))
    }

    @Test fun theHallWaitsForActiveDays() {
        val rich = start.copy(store = Stock(9999, 9999, 9999, 9999, 9999, 9, 9999))
        val hall = rich.buildings.single()
        assertNull(Actions.upgrade(rich, hall.id, t0))
        val days = rich.copy(activeDays = (0L..2L).map { day.minusDays(it) }.toSet())
        val going = Actions.upgrade(days, hall.id, t0)!!
        assertEquals("the age changes when the work is done", 1, Village.hearth(going))
        assertEquals(2, Village.hearth(Actions.advance(going, later)))
    }

    @Test fun theVillageYieldsOnceADay() {
        var s = built(start, Kind.Farm, o, o)
        val food = s.store.food
        s = Actions.startTask(s, day)
        assertEquals(food + 12, s.store.food)
        s = Actions.startTask(s, day)
        assertEquals(food + 12, s.store.food)
    }

    @Test fun buildingTakesTimeAndFocusSpeedsItUp() {
        val minute = 60_000L
        val site = Actions.build(start, Kind.House, o, o, t0)!!
        assertEquals(0, site.buildings.count { it.kind == Kind.House })
        assertEquals(1, Village.count(site, Kind.House))
        // A house takes 10 minutes: not done after 9, done after 10.
        assertEquals(1, Actions.advance(site, t0 + 9 * minute).sites.size)
        assertEquals(1, Actions.advance(site, t0 + 10 * minute).buildings.count { it.kind == Kind.House })
        // With a focus session running, 2 minutes are enough.
        val focused = site.copy(focus = FocusSession(25, t0))
        assertEquals(1, Actions.advance(focused, t0 + 2 * minute).buildings.count { it.kind == Kind.House })
        // Time before the session started counts at the normal speed.
        val late = site.copy(focus = FocusSession(25, t0 + 5 * minute))
        assertEquals(1, Actions.advance(late, t0 + 6 * minute).buildings.count { it.kind == Kind.House })
        assertEquals(1, Actions.advance(late, t0 + 5 * minute + 50_000L).sites.size)
    }

    @Test fun buildersLimitWhatIsUnderWay() {
        val rich = start.copy(store = Stock(9999, 9999, 9999, 9999, 9999, 9, 9999))
        var s = Actions.build(rich, Kind.House, o, o, t0)!!
        s = Actions.build(s, Kind.Farm, o + 3, o, t0)!!
        assertEquals("All 2 builders are busy", Village.blockedBuild(s, Kind.Lumber))
        assertNull(Actions.build(s, Kind.Lumber, o + 6, o, t0))
    }

    @Test fun anUpgradingBuildingKeepsWorking() {
        val rich = start.copy(store = Stock(9999, 9999, 9999, 9999, 9999, 9, 9999), activeDays = (0L..5L).map { day.minusDays(it) }.toSet())
        val farm = built(rich, Kind.Farm, o, o)
        val id = farm.buildings.first { it.kind == Kind.Farm }.id
        // A farm goes past level 1 only in the Town age, so the hall goes first.
        val town = Actions.advance(Actions.upgrade(farm, 1, later)!!, later + 24 * 3_600_000L)
        assertEquals(2, Village.hearth(town))
        val up = Actions.upgrade(town, id, later + 24 * 3_600_000L)!!
        assertEquals(1, up.buildings.first { it.id == id }.level)
        assertEquals(Village.dailyYield(town), Village.dailyYield(up))
        assertEquals("Already being upgraded", Village.blockedUpgrade(up, up.buildings.first { it.id == id }))
    }

    @Test fun aSiteCanBeMovedAndFinishesWhereItStands() {
        val site = Actions.build(start, Kind.House, o, o, t0)!!
        val id = site.sites.single().id
        val moved = Actions.move(site, id, o, o + 3)!!
        assertTrue("the old spot is free", Village.fits(moved, 2, o, o))
        assertFalse("the new spot is taken", Village.fits(moved, 2, o, o + 3))
        val done = Actions.advance(moved, later)
        assertEquals(o to o + 3, done.buildings.first { it.id == id }.let { it.x to it.z })
    }

    @Test fun takenTargetsPayTribute() {
        val s = start.copy(taken = setOf("mill"))
        assertEquals(Campaign.target("mill")!!.tribute, Village.dailyYield(s))
    }

    @Test fun troopsSentIntoAnAttackAreSpent() {
        val s = start.copy(army = mapOf(Troop.Warden to 5, Troop.Archer to 2))
        val r = BattleResult(0.6f, true, mapOf(Troop.Warden to 3), 2, 40)
        val after = Actions.settleRaid(s, "den", r)
        assertEquals(2, Village.ready(after, Troop.Warden))
        assertEquals(2, Village.ready(after, Troop.Archer))
        // Spending them all leaves no empty entry behind.
        val all = Actions.settleRaid(s, "den", BattleResult(0.6f, true, mapOf(Troop.Warden to 5, Troop.Archer to 2), 2, 40))
        assertTrue(all.army.isEmpty())
    }

    @Test fun aDefenceSpendsNobody() {
        val s = start.copy(army = mapOf(Troop.Warden to 5))
        assertEquals(s.army, Actions.settleDefence(s, day, held = false).army)
        assertEquals(s.army, Actions.settleDefence(s, day, held = true).army)
    }

    @Test fun trainingNeedsBarracksAndRoom() {
        assertEquals("Build a workshop first", Actions.blockedTrain(start, Troop.Warden))
        val s = built(start, Kind.Barracks, o, o)
        // Four wardens fill the four places there are before any house.
        assertEquals("No room. Build or upgrade a house", Actions.blockedTrain(s, Troop.Warden))
        val house = built(s, Kind.House, o + 3, o)
        assertNotNull(Actions.train(house, Troop.Archer))
        assertEquals("Needs workshop level 2", Actions.blockedTrain(house, Troop.Rider))
    }

    @Test fun aRaidPaysItsShareAndTheRelicOnlyOnTaking() {
        val ford = Campaign.target("ford")!!
        val half = Campaign.spoils(start, ford, BattleResult(0.4f, false, emptyMap(), 0, 60))
        assertEquals(0, half.relics)
        assertEquals((ford.spoils.stone * 0.4f).toInt(), half.stone)
        val won = Campaign.spoils(start, ford, BattleResult(1f, true, emptyMap(), 0, 60))
        assertEquals(1, won.relics)
        val after = Actions.settleRaid(start, "ford", BattleResult(1f, true, emptyMap(), 0, 60))
        assertTrue(Campaign.spoils(after, ford, BattleResult(1f, true, emptyMap(), 0, 60)).isEmpty)
    }

    @Test fun theCampPaysLessAfterTheFirstWin() {
        val camp = Campaign.target("camp")!!
        val s = start.copy(stars = mapOf("camp" to 3))
        assertEquals(camp.again, Campaign.spoils(s, camp, BattleResult(1f, true, emptyMap(), 0, 30)))
    }

    @Test fun aDefencePaysOnceADayAndBreaksNothing() {
        val s = Actions.settleDefence(start, day, held = true)
        assertEquals(start.buildings, s.buildings)
        assertEquals(1, s.banners)
        assertEquals(s, Actions.settleDefence(s, day, held = true))
        assertEquals(start, Actions.settleDefence(start, day, held = false))
    }

    @Test fun freeSpotsLeaveGrassBetweenBuildings() {
        var s = start
        for (k in listOf(Kind.House, Kind.House, Kind.Farm, Kind.Lumber, Kind.Tower, Kind.Library, Kind.Quarry)) {
            val (x, z) = Village.freeSpot(s, k)!!
            assertTrue("$k at $x,$z has grass round it", Village.roomy(s, k.size, x, z))
            s = s.copy(buildings = s.buildings + Building(s.nextId, k, 1, x, z), nextId = s.nextId + 1)
        }
    }
}
