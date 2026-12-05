package app.keepwell.core

import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NudgesTest {
    private val today = LocalDate.of(2026, 12, 4)
    private val read = Habit("read", "Read")
    private val s = Start.village().copy(habits = listOf(read))
    private fun t(h: Int) = LocalTime.of(h, 0)

    @Test fun nothingGathersBeforeNoon() {
        assertEquals(s, Nudges.observe(s, today, t(11)))
        assertFalse(Nudges.waiting(Nudges.observe(s, today, t(11)), today))
    }

    @Test fun raidersGatherAtNoonOnAnEmptyDay() {
        val after = Nudges.observe(s, today, t(12))
        assertTrue(Nudges.waiting(after, today))
        assertEquals("they take nothing", s.store, after.store)
    }

    @Test fun aKeptDayIsNeverNudged() {
        val kept = Actions.checkHabit(s, "read", today)
        assertFalse(Nudges.waiting(Nudges.observe(kept, today, t(15)), today))
    }

    @Test fun anOwnerWithNoHabitsIsNeverNudged() {
        val none = s.copy(habits = emptyList())
        assertEquals(none, Nudges.observe(none, today, t(15)))
    }

    @Test fun keepingAHabitAfterNoonDoesNotSendThemAway() {
        val gathered = Nudges.observe(s, today, t(12))
        val kept = Actions.checkHabit(gathered, "read", today)
        assertTrue("the choice to fight stays with the owner", Nudges.waiting(kept, today))
    }

    @Test fun theyLeaveAtMidnight() {
        val gathered = Nudges.observe(s, today, t(12))
        assertFalse(Nudges.waiting(gathered, today.plusDays(1)))
        assertTrue(Nudges.props(gathered, today.plusDays(1)).isEmpty())
    }

    @Test fun holdingThemPaysIronOnce() {
        val gathered = Nudges.observe(s, today, t(12))
        val held = Nudges.settle(gathered, today, held = true)
        assertEquals(gathered.store + Stock(iron = Nudges.most(Village.hearth(s))), held.store)
        assertFalse(Nudges.waiting(held, today))
        assertEquals("paid once", held, Nudges.settle(held, today, held = true))
        assertEquals("they do not come back the same day", held, Nudges.observe(held, today, t(18)))
    }

    @Test fun theRewardFollowsHowMuchStood() {
        val gathered = Nudges.observe(s, today, t(12))
        val level = Village.hearth(s)
        val iron = listOf(1f, 0.75f, 0.5f, 0f).map { Nudges.settle(gathered, today, held = true, standing = it).store.iron - gathered.store.iron }
        assertEquals(iron.sortedDescending(), iron)
        assertEquals(Nudges.most(level), iron.first())
        assertEquals("a held Hearth always pays something", 1, iron.last())
        assertTrue("modest: never more iron than a defence pays", (1..3).all { Nudges.most(it) <= Campaign.defenceReward(it).iron })
    }

    @Test fun ignoringThemCostsNothing() {
        val gathered = Nudges.observe(s, today, t(12))
        val next = Nudges.observe(gathered, today.plusDays(1), t(9))
        assertEquals(s.store, next.store)
        assertEquals(s.buildings, next.buildings)
        assertEquals(s.army, next.army)
    }

    @Test fun losingTakesNothingAndTheyStay() {
        val gathered = Nudges.observe(s, today, t(12))
        val lost = Nudges.settle(gathered, today, held = false)
        assertEquals(gathered, lost)
        assertTrue(Nudges.waiting(lost, today))
    }

    @Test fun noRaidersNoReward() {
        assertEquals(s, Nudges.settle(s, today, held = true))
    }

    @Test fun theRaidersStandAtTheFogEdge() {
        val gathered = Nudges.observe(s, today, t(12))
        val props = Nudges.props(gathered, today)
        assertEquals(Nudges.wave(Village.hearth(s)).single().units.size, props.size)
        val edge = Village.openStart(Village.hearth(s)).toFloat()
        assertTrue("inside the open ground: $props", props.all { it.z > edge && it.x in 0f..Village.SIZE.toFloat() })
        assertTrue(Props.of(gathered, today, t(12)).containsAll(props))
    }

    @Test fun theScoutsReportTheRaidersAtTheEdge() {
        assertEquals("Scouts see 3 fog wolves and 2 rot imps in 1 wave.", Nudges.scoutLine(s))
        for (level in 1..4) {
            val at = s.copy(buildings = s.buildings.map { if (it.kind == Kind.Hall) it.copy(level = level) else it })
            assertEquals(Campaign.scoutLine(Nudges.wave(level)), Nudges.scoutLine(at))
        }
    }

    @Test fun theWaveGrowsWithTheHearthButStaysSmallerThanADefence() {
        val sizes = (1..3).map { Nudges.wave(it).single().units.size }
        assertEquals(sizes.sorted(), sizes)
        for (level in 1..3) {
            val defence = Campaign.waves(level).sumOf { it.units.size }
            assertTrue("level $level", Nudges.wave(level).single().units.size <= defence)
        }
    }

    /** A village with the army a player has at that Hearth level holds them; an empty one, as in a defence, does not have to. */
    @Test fun aVillageWithItsArmyHoldsThem() {
        for (level in 1..3) {
            val village = Playthrough.villageAt(level).copy(
                habits = listOf(read), army = AgeArmy[level]!!.first, troopLevels = AgeArmy[level]!!.second,
            )
            val held = (1L..10L).count { seed ->
                val b = Nudges.battle(Nudges.observe(village, today, t(12)), seed)
                b.run()
                b.holding
            }
            assertTrue("level $level held $held of 10", held >= 8)
        }
    }

    @Test fun theNudgeSurvivesASave() {
        val gathered = Nudges.observe(s, today, t(12))
        assertEquals(gathered, Save.decode(Save.encode(gathered)))
        assertEquals(Nudge(), Save.decode("""{"version":4,"state":{}}""").nudge)
    }

    @Test fun everyRaiderHasAModel() {
        val missing = Nudges.models().filterNot { File("src/main/assets/models/$it.glb").exists() }
        assertTrue("missing: $missing", missing.isEmpty())
    }
}
