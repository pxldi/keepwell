package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** Roadmap B4: a whole routine kept holds a village event, picked by the time of day. */
class FestivalsTest {
    private val day = LocalDate.of(2026, 12, 7)
    private val cue = "After I wake up"
    private fun village() = GameState(
        habits = listOf(Habit("water", "Drink water", routine = cue), Habit("stretch", "Stretch", routine = cue), Habit("walk", "Walk", routine = "After work"), Habit("tea", "Tea", routine = "After work")),
    )

    private fun keepRoutine(s: GameState, at: LocalTime, now: Long = 1_000L) =
        Actions.checkHabit(Actions.checkHabit(s, "water", day, at, now), "stretch", day, at, now)

    @Test fun theTimeOfDayPicksTheEvent() {
        assertEquals(Feast.Bell, Festivals.kindAt(LocalTime.of(7, 30)))
        assertEquals(Feast.Market, Festivals.kindAt(LocalTime.of(13, 0)))
        assertEquals(Feast.Fire, Festivals.kindAt(LocalTime.of(20, 0)))
    }

    @Test fun aMorningRoutineRingsTheBell() {
        val s = keepRoutine(village(), LocalTime.of(7, 30), now = 42L)
        assertEquals(Feast.Bell, Festivals.today(s, day))
        assertEquals(42L, s.bellAt)
    }

    @Test fun aMorningRoutineBellSpeedsBuildersWithoutABellTower() {
        val hour = 3_600_000L
        val start = village().copy(sites = listOf(Construction(90, Kind.Farm, 1, 3, 3, 10 * hour)), clock = 0L)
        val rung = keepRoutine(start, LocalTime.of(7, 30), now = 0L)
        assertEquals(0, Goals.level(rung, Goal.Sleep))
        assertEquals(0L, rung.bellAt)
        val after = Actions.advance(rung, hour)
        // Without a Bell Tower, the morning routine bell still speeds builders by level-1 speed (1.5x).
        assertEquals(10 * hour - hour * 3 / 2, after.sites.single().left)
    }

    @Test fun halfARoutineHoldsNothing() {
        val s = Actions.checkHabit(village(), "water", day, LocalTime.of(7, 30), 1L)
        assertNull(Festivals.today(s, day))
    }

    @Test fun aMarketLeavesFoodAndTimber() {
        val before = village()
        val s = keepRoutine(before, LocalTime.of(13, 0))
        assertEquals(Feast.Market, Festivals.today(s, day))
        val market = Festivals.market(s)
        // The same routine in the morning rings the bell instead; the difference is the market's.
        val bell = keepRoutine(before, LocalTime.of(7, 30))
        assertEquals(bell.store.timber + market.timber, s.store.timber)
    }

    @Test fun aFestivalFireWithoutAShrineGivesEmbers() {
        val s = keepRoutine(village(), LocalTime.of(20, 0))
        assertEquals(Feast.Fire, Festivals.today(s, day))
        assertEquals(Rules.DAY_EMBERS + 2 * Routines.EMBERS_PER_HABIT + Festivals.FIRE_EMBERS, s.store.embers)
    }

    @Test fun oneEventADay() {
        val morning = keepRoutine(village(), LocalTime.of(7, 30))
        val later = Actions.checkHabit(Actions.checkHabit(morning, "walk", day, LocalTime.of(20, 0), 2L), "tea", day, LocalTime.of(20, 0), 2L)
        assertEquals(Feast.Bell, Festivals.today(later, day))
        assertEquals("the second routine still pays its embers", morning.store.embers + 2 * Routines.EMBERS_PER_HABIT, later.store.embers)
        assertNull(Festivals.today(later, day.plusDays(1)))
    }
}
