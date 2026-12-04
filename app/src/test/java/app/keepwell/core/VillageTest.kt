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

    @Test fun theFirstSessionCanBuildAndWinTheFirstFight() {
        var s = start
        for (k in listOf(Kind.Barracks, Kind.House)) {
            val spot = Village.freeSpot(s, k)!!
            s = Actions.build(s, k, spot.first, spot.second) ?: error("could not build $k with ${s.store}")
        }
        val den = Campaign.target("den")!!
        assertTrue(Campaign.open(s, den))
        val r = Playthrough.attackWest(den, s.army, s.troopLevels, seed = 1)
        s = Actions.settleRaid(s, "den", r)
        assertTrue("den" in s.taken)
        assertTrue(Campaign.open(s, Campaign.target("mill")!!))
    }

    @Test fun buildingsNeedRoomMoneyAndTheirAge() {
        assertNull("no room on the hall", Actions.build(start, Kind.House, 6, 6))
        assertNull("too poor", Actions.build(start.copy(store = Stock()), Kind.House, 0, 0))
        assertNull("forge needs age II", Actions.build(start.copy(store = Stock(9999, 9999, 9999, 9999, 9999, 9, 9999)), Kind.Forge, 0, 0))
        val built = Actions.build(start, Kind.House, 0, 0)!!
        assertEquals(start.store - Kind.House.levels[0].cost, built.store)
        assertFalse(Village.fits(built, 2, 1, 1))
    }

    @Test fun theHallWaitsForActiveDays() {
        val rich = start.copy(store = Stock(9999, 9999, 9999, 9999, 9999, 9, 9999))
        val hall = rich.buildings.single()
        assertNull(Actions.upgrade(rich, hall.id))
        val days = rich.copy(activeDays = (0L..2L).map { day.minusDays(it) }.toSet())
        assertEquals(2, Village.age(Actions.upgrade(days, hall.id)!!))
    }

    @Test fun theVillageYieldsOnceADay() {
        var s = Actions.build(start, Kind.Farm, 0, 0)!!
        val food = s.store.food
        s = Actions.startTask(s, day)
        assertEquals(food + 12, s.store.food)
        s = Actions.startTask(s, day)
        assertEquals(food + 12, s.store.food)
    }

    @Test fun takenTargetsPayTribute() {
        val s = start.copy(taken = setOf("mill"))
        assertEquals(Campaign.target("mill")!!.tribute, Village.dailyYield(s))
    }

    @Test fun theFallenAreWoundedAndHealNextDay() {
        val r = BattleResult(0.6f, true, mapOf(Troop.Warden to 3), 2, 40)
        var s = Actions.settleRaid(start, "den", r)
        assertEquals(4, s.army[Troop.Warden])
        assertEquals(1, Village.ready(s, Troop.Warden))
        s = Actions.markActive(s, day)
        assertEquals(4, Village.ready(s, Troop.Warden))
    }

    @Test fun focusOrFoodHealsTheWounded() {
        val hurt = start.copy(wounded = mapOf(Troop.Warden to 2), activeDays = setOf(day))
        assertEquals(hurt.wounded, Actions.finishFocus(hurt, FocusResult(5, 25), day).wounded)
        assertEquals(emptyMap<Troop, Int>(), Actions.finishFocus(hurt, FocusResult(10, 25), day).wounded)
        val healed = Actions.heal(hurt)!!
        assertEquals(hurt.store.food - 2 * Village.HEAL_FOOD, healed.store.food)
    }

    @Test fun trainingNeedsBarracksAndRoom() {
        assertEquals("Build a barracks first", Actions.blockedTrain(start, Troop.Warden))
        val s = Actions.build(start, Kind.Barracks, 0, 0)!!
        // Four wardens fill the four places there are before any house.
        assertEquals("No room. Build or upgrade a house", Actions.blockedTrain(s, Troop.Warden))
        val house = Actions.build(s, Kind.House, 3, 0)!!
        assertNotNull(Actions.train(house, Troop.Archer))
        assertEquals("Needs barracks level 2", Actions.blockedTrain(house, Troop.Rider))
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
}
