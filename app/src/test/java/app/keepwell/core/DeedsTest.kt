package app.keepwell.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DeedsTest {
    private val monday = LocalDate.of(2026, 12, 7)
    private val t0 = 1_800_000_000_000L

    private fun village(deeds: Int) = Start.village().copy(habits = Playthrough.Habits, deeds = deeds)

    @Test fun aKeptHabitGivesOneDeed() {
        val s = Actions.checkHabit(village(0), "food", monday)
        assertEquals(1, s.deeds)
    }

    @Test fun aHabitPastItsWeeklyCountGivesNone() {
        val weekly = Habit("gym", "Gym", schedule = Schedule.TimesPerWeek(1))
        var s = Start.village().copy(habits = listOf(weekly), deeds = 0)
        s = Actions.checkHabit(s, "gym", monday)
        s = Actions.checkHabit(s, "gym", monday.plusDays(1))
        assertEquals(1, s.deeds)
    }

    @Test fun aHeldFocusSessionGivesOneAndALeftOneNone() {
        assertEquals(1, Actions.finishFocus(village(0), FocusResult(25, 25), monday).deeds)
        assertEquals(0, Actions.finishFocus(village(0), FocusResult(10, 25), monday).deeds)
    }

    @Test fun deedsStopAtTheCapAndNeverDrop() {
        val full = village(Deeds.cap(village(0)))
        assertEquals(full.deeds, Actions.checkHabit(full, "food", monday).deeds)
        // A save that held more than the cap keeps them.
        assertEquals(full.deeds + 4, Deeds.gain(full.copy(deeds = full.deeds + 4)).deeds)
    }

    @Test fun buildingTakesADeedAndNoneLeftBlocksIt() {
        val rich = village(1).copy(store = Stock(9999, 9999, 9999, 9999))
        val kind = Kind.House
        val (x, z) = Village.freeSpot(rich, kind)!!
        val built = Actions.build(rich, kind, x, z, t0)
        assertNotNull(built)
        assertEquals(0, built!!.deeds)
        // With a builder free and the store full, only the missing deed stops the next one.
        val idle = built.copy(sites = emptyList())
        assertEquals(Deeds.NONE, Village.blockedBuild(idle, Kind.Farm))
        val spot = Village.freeSpot(idle, Kind.Farm)!!
        assertNull(Actions.build(idle, Kind.Farm, spot.first, spot.second, t0))
    }

    @Test fun movingABuildingTakesNoDeed() {
        val none = village(0)
        val b = none.buildings.first()
        val (x, z) = Village.freeSpot(none, b.kind)!!
        val moved = Actions.move(none, b.id, x, z)
        assertNotNull(moved)
        assertEquals(0, moved!!.deeds)
    }

    @Test fun anAttackTakesADeed() {
        val t = Campaign.TARGETS.first()
        val s = Actions.settleRaid(village(2), t.id, BattleResult(destroyed = 0f, mainDown = false, spent = emptyMap(), foesFallen = 0, seconds = 10))
        assertEquals(1, s.deeds)
    }

    @Test fun anOldSaveStartsWithDeeds() {
        assertEquals(Deeds.START, GameState().deeds)
    }
}
