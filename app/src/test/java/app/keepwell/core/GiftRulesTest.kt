package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class GiftRulesTest {
    private val day = LocalDate.of(2026, 12, 7)
    private val noon = LocalTime.of(12, 0)

    private fun village(vararg names: String) =
        names.fold(Onboarding.start().copy(tour = Tour.Done)) { s, n -> Actions.saveHabit(s, Habit(n, n), day) }

    private fun keep(s: GameState, id: String, on: LocalDate = day) = Actions.checkHabit(s, id, on, noon)

    @Test fun theFirstKeepEverBringsAGiftAndAFullDayBringsOneMore() {
        val s = keep(village("a", "b"), "a")
        assertEquals(1, s.gifts.won)
        assertEquals("the day became full", 2, keep(s, "b").gifts.won)
    }

    @Test fun aSingleHabitGivesOneGiftOnItsFirstDay() {
        val s = keep(village("a"), "a")
        assertEquals(1, s.gifts.won)
        assertEquals(2, keep(s, "a", day.plusDays(1)).gifts.won)
    }

    @Test fun onlyAFullDayCountsAndAMissedOneTakesNothing() {
        var s = keep(keep(village("a", "b"), "a"), "b")
        s = keep(s, "a", day.plusDays(1))
        assertEquals("half a day brings nothing", 2, s.gifts.won)
        val later = day.plusDays(3)
        s = keep(keep(s, "a", later), "b", later)
        assertEquals("a gap delays the next gift and takes none", 3, s.gifts.won)
    }

    @Test fun aDayBringsOneGiftAtMost() {
        var s = keep(keep(village("a", "b"), "a"), "b")
        s = Actions.saveHabit(s, Habit("c", "c"), day)
        assertEquals("a new habit kept on a full day adds none", 2, keep(s, "c").gifts.won)
    }

    @Test fun comingBackAfterABreakBringsAGiftForTheFirstHabit() {
        val s = keep(keep(village("a", "b"), "a"), "b")
        assertFalse("three days are no break", GiftRules.returning(s, day.plusDays(3)))
        val back = day.plusDays(GiftRules.RETURN)
        assertTrue(GiftRules.returning(s, back))
        val one = keep(s, "a", back)
        assertEquals("the first habit is enough", 3, one.gifts.won)
        assertFalse(GiftRules.returning(one, back))
        assertEquals("the full day brings its own", 4, keep(one, "b", back).gifts.won)
        assertEquals("the board says so", "Welcome back. One habit brings a gift.", Rhythms.boardLine(s, back, noon))
        assertFalse("a village that never had one starts with the first", GiftRules.returning(village("a"), back))
    }

    @Test fun anOpenedGiftPaysOnceAndWaitsUntilThen() {
        val s = village("a").copy(gifts = Gifts(won = 2), store = Stock())
        val (one, first) = GiftRules.open(s)!!
        assertEquals(1, first.number)
        assertEquals(Friend.Hedgehog, first.friend)
        assertEquals(GiftRules.holds(s, 1), one.store)
        val (two, second) = GiftRules.open(one)!!
        assertNull(second.friend)
        assertNull(GiftRules.open(two))
        assertEquals(0, two.gifts.waiting)
    }

    @Test fun aFullStoreLeavesTheGiftInThePiles() {
        val s = village("a").let { it.copy(gifts = Gifts(won = 1), store = Storage.cap(it)) }
        val (after, present) = GiftRules.open(s)!!
        assertEquals(s.store + s.pile + present.stock, after.store + after.pile)
    }

    @Test fun theAnimalsComeInOrderAndEachIsAnnounced() {
        val at = Friend.entries.map { it.at }
        assertEquals(at.sorted().distinct(), at)
        assertEquals("each has a body of its own", at.size, Friend.entries.map { it.critter }.toSet().size)
        assertTrue(Friend.entries.all { it.critter.tame })
        val s = village("a").copy(gifts = Gifts(won = 4, opened = 4))
        assertEquals(listOf(Friend.Hedgehog, Friend.Squirrel), GiftRules.friends(s))
        assertEquals(Friend.Fox, GiftRules.next(s))
        assertEquals(2, GiftRules.toNext(s))
        assertEquals(1f / 3, GiftRules.progress(s), 0.001f)
        val all = s.copy(gifts = Gifts(won = 99, opened = 99))
        assertNull(GiftRules.next(all))
        assertEquals(0, GiftRules.toNext(all))
        assertEquals(1f, GiftRules.progress(all), 0f)
    }

    @Test fun everySeventhGiftHoldsTwiceAsMuch() {
        val s = village("a")
        assertTrue(GiftRules.big(7))
        assertFalse(GiftRules.big(8))
        // Gifts 2 and 7 hold the same in the round of five.
        assertEquals(GiftRules.holds(s, 2) + GiftRules.holds(s, 2), GiftRules.holds(s, 7))
        for (n in 1..30) assertFalse("gift $n is empty", GiftRules.holds(s, n).isEmpty)
    }

    @Test fun theTameAnimalsLiveInTheVillageAndStayWhenTapped() {
        val s = village("a").copy(gifts = Gifts(won = 60, opened = 60))
        val all = Critters.of(s)
        assertEquals(Friend.entries.map { it.critter }, all.filter { it.kind.tame }.map { it.kind })
        assertTrue(all.size <= Critters.MAX)
        val fox = all.single { it.kind == CritterKind.Fox }
        var t = 0f
        while (t < Critters.AWAY + 1) {
            assertTrue("a tame one never runs off", Critters.pose(fox, 10f + t, fled = 10f).visible)
            t += 0.1f
        }
    }

    @Test fun theGiftsRoundTripAndAnOldSaveHasNone() {
        val s = village("a").copy(gifts = Gifts(3, 2, day))
        assertEquals(s.gifts, Save.decode(Save.encode(s)).gifts)
        assertEquals(Gifts(), Save.decode("""{"version":${Save.CURRENT},"state":{"habits":[],"nextId":3}}""").gifts)
    }
}
