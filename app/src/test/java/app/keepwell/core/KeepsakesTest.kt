package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/** Keepsakes: decorations unlocked by milestones and bought with embers (PLAN.md, Keepsakes). */
class KeepsakesTest {
    // A Monday, so whole weeks start on it.
    private val monday = LocalDate.of(2026, 11, 2)

    private fun days(from: LocalDate, n: Int) = (0 until n).map { from.plusDays(it.toLong()) }.toSet()

    private fun village(vararg habits: Habit) = Start.village().copy(habits = habits.toList(), store = Stock(embers = 60))

    private fun freeTile(s: GameState, size: Int): Pair<Int, Int> {
        val lo = Village.openStart(Village.hearth(s))
        val hi = Village.openEnd(Village.hearth(s))
        for (z in lo until hi) for (x in lo until hi) if (Village.fits(s, size, x, z)) return x to z
        error("no free spot")
    }

    @Test fun aStatueNeedsThirtyDaysInARowOnOneHabit() {
        val walk = Habit("walk", "Walk", doneOn = days(monday, 29))
        assertTrue(Keepsakes.earned(village(walk), monday.plusDays(40)).none { it.kind == KeepsakeKind.Statue })
        assertEquals(29 to 30, Keepsakes.progress(village(walk), KeepsakeKind.Statue))
        val kept = walk.copy(doneOn = days(monday, 30))
        val earned = Keepsakes.earned(village(kept), monday.plusDays(40))
        assertEquals(listOf(Earned(KeepsakeKind.Statue, kept)), earned.filter { it.kind == KeepsakeKind.Statue })
        // A gap breaks the run.
        val broken = walk.copy(doneOn = days(monday, 15) + days(monday.plusDays(16), 15))
        assertEquals(15, Keepsakes.bestRun(broken))
    }

    @Test fun aFountainNeedsAWholeWeekWithEveryHabitKept() {
        val daily = Habit("walk", "Walk", doneOn = days(monday, 7))
        val weekly = Habit("gym", "Gym", schedule = Schedule.TimesPerWeek(3), doneOn = setOf(monday, monday.plusDays(2)))
        val s = village(daily, weekly)
        assertFalse("the weekly habit was short", Keepsakes.fullWeek(s, monday.plusDays(10)))
        val done = village(daily, weekly.copy(doneOn = weekly.doneOn + monday.plusDays(4)))
        assertFalse("the week is not over yet", Keepsakes.fullWeek(done, monday.plusDays(6)))
        assertTrue(Keepsakes.fullWeek(done, monday.plusDays(7)))
        // A habit made after that Monday does not spoil the week.
        val late = Habit("read", "Read", since = monday.plusDays(3))
        assertTrue(Keepsakes.fullWeek(done.copy(habits = done.habits + late), monday.plusDays(7)))
    }

    @Test fun aBannerCountsFocusSessionsHeldToTheEnd() {
        var s = Start.village()
        s = Actions.finishFocus(s, FocusResult(25, 25), monday)
        s = Actions.finishFocus(s, FocusResult(10, 25), monday)
        assertEquals("only the session held counts", 1, s.focusHeld)
        assertTrue(Keepsakes.earned(s.copy(focusHeld = Keepsakes.BANNER_SESSIONS), monday).any { it.kind == KeepsakeKind.Banner })
    }

    @Test fun anArchNeedsARoutineKeptWholeOnFourteenDays() {
        val a = Habit("a", "Kettle", routine = "morning", doneOn = days(monday, 14))
        val b = Habit("b", "Stretch", routine = "morning", doneOn = days(monday, 13))
        assertEquals(13, Keepsakes.routineDays(village(a, b)))
        assertEquals(14, Keepsakes.routineDays(village(a, b.copy(doneOn = days(monday, 14)))))
    }

    @Test fun buyingPaysFromTheStoreThenThePile() {
        val walk = Habit("walk", "Walk", doneOn = days(monday, 30))
        val today = monday.plusDays(31)
        val e = Earned(KeepsakeKind.Statue, walk)
        val poor = village(walk).copy(store = Stock(embers = 60), pile = Stock(embers = 100))
        assertEquals("Needs 40 embers more", Keepsakes.blocked(poor, e, today))
        assertNull(Keepsakes.buy(poor, e, today))
        val s = Keepsakes.buy(poor.copy(pile = Stock(embers = 150)), e, today)!!
        assertEquals(0, s.store.embers)
        assertEquals(10, s.pile.embers)
        assertEquals(listOf(Keepsake(KeepsakeKind.Statue, "walk", "Walk")), s.keepsakes)
        assertEquals("Already yours", Keepsakes.blocked(s, e, today))
        assertTrue(Keepsakes.forSale(s, today).none { it.kind == KeepsakeKind.Statue })
        // The statue keeps its name when the habit goes.
        val gone = Actions.deleteHabit(s, "walk")
        assertEquals("Walk", gone.keepsakes.single().name)
    }

    @Test fun nothingIsForSaleBeforeItsMilestone() {
        val s = village().copy(store = Stock(embers = 999))
        assertEquals(KeepsakeKind.Fountain.milestone, Keepsakes.blocked(s, Earned(KeepsakeKind.Fountain), monday))
        assertNull(Keepsakes.buy(s, Earned(KeepsakeKind.Fountain), monday))
    }

    @Test fun aKeepsakeTakesItsTilesAndCanBePutAwayAndPlacedAgain() {
        val k = Keepsake(KeepsakeKind.Fountain)
        val s0 = Start.village().copy(keepsakes = listOf(k))
        val (x, z) = freeTile(s0, 2)
        val s = Keepsakes.place(s0, k, x, z)!!
        assertEquals(k.copy(x = x, z = z), Keepsakes.at(s, x + 1, z + 1))
        assertFalse("no building on a keepsake", Village.fits(s, 1, x + 1, z))
        assertFalse("no wall on a keepsake", Walls.free(s, x, z + 1))
        assertFalse("no trap on a keepsake", Traps.fits(s, x, z))
        assertTrue(Keepsakes.stored(s).isEmpty())
        val away = Keepsakes.putAway(s, x + 1, z)
        assertEquals(listOf(k), Keepsakes.stored(away))
        assertTrue(Village.fits(away, 2, x, z))
        assertNotNull("placed again for nothing", Keepsakes.place(away, k, x, z))
    }

    @Test fun aKeepsakeMovesByAnyOfItsTiles() {
        val s0 = village().copy(keepsakes = listOf(Keepsake(KeepsakeKind.Fountain)))
        val (x, z) = freeTile(s0, 2)
        val placed = Keepsakes.place(s0, s0.keepsakes[0], x, z)!!
        val (tx, tz) = freeTile(placed, 2)
        val moved = Keepsakes.move(placed, x + 1, z + 1, tx, tz)!!
        assertEquals(tx to tz, moved.keepsakes[0].x to moved.keepsakes[0].z)
        assertEquals("onto its own tiles is fine", placed, Keepsakes.move(placed, x, z, x, z))
        val hall = moved.buildings.first { it.kind == Kind.Hall }
        assertNull("not onto a building", Keepsakes.move(moved, tx, tz, hall.x, hall.z))
        assertNull("nothing there", Keepsakes.move(placed, hall.x, hall.z, x, z))
    }

    @Test fun keepsakesTakeNoPartInADefence() {
        var s = Playthrough.start()
        var d = LocalDate.of(2026, 1, 1)
        repeat(8) { s = Playthrough.day(s, d); d = d.plusDays(1) }
        val bare = Campaign.defence(s, seed = 7).run()
        // Every keepsake that fits, standing round the village.
        var decked = s
        for (kind in KeepsakeKind.entries) repeat(3) {
            val k = Keepsake(kind)
            val (x, z) = freeTile(decked, kind.size)
            decked = Keepsakes.place(decked.copy(keepsakes = decked.keepsakes + k), k, x, z)!!
        }
        val r = Campaign.defence(decked, seed = 7).run()
        assertEquals(bare.destroyed, r.destroyed, 0f)
        assertEquals(bare.mainDown, r.mainDown)
    }

    @Test fun aVillageWithKeepsakesSavesAndLoads() {
        val s = Start.village().copy(keepsakes = listOf(Keepsake(KeepsakeKind.Statue, "walk", "Walk", 5, 6), Keepsake(KeepsakeKind.Banner)), focusHeld = 12)
        assertEquals(s, Save.decode(Save.encode(s)))
    }

    @Test fun everyKeepsakeHasItsModel() {
        val dir = File("src/main/assets/models")
        for (k in KeepsakeKind.entries) assertTrue("${k.model}.glb", File(dir, "${k.model}.glb").exists())
    }
}
