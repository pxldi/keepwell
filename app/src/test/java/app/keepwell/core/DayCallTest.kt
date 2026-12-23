package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class DayCallTest {
    private val day = LocalDate.of(2026, 12, 7)
    private val eight = LocalTime.of(20, 0)

    private fun village(vararg habits: Habit) =
        habits.fold(Onboarding.start().copy(tour = Tour.Done)) { s, h -> Actions.saveHabit(s, h, day) }

    private val read = Habit("read", "Read")
    private val walk = Habit("walk", "Walk")

    @Test fun itNamesWhatIsOpenAndCanKeepIt() {
        val one = DayCall.of(village(read), day, eight)!!
        assertEquals("Read is still open", one.title)
        assertEquals("A full day brings a gift.", one.text)
        assertEquals(listOf("read"), one.keep.map { it.id })
        val two = DayCall.of(village(read, walk), day, eight)!!
        assertEquals("2 habits still open", two.title)
        assertEquals("Read and Walk. A full day brings a gift.", two.text)
    }

    @Test fun itIsQuietWithNothingToDo() {
        val s = village(read)
        assertNull("no habits", DayCall.of(village(), day, eight))
        assertNull("not during the tour", DayCall.of(s.copy(tour = Tour.Keep), day, eight))
        val kept = Actions.checkHabit(s, "read", day, eight)
        assertEquals("A gift is waiting", DayCall.of(kept, day, eight)!!.title)
        assertNull(DayCall.of(GiftRules.open(kept)!!.first, day, eight))
    }

    @Test fun aQuitHabitIsNeverNamed() {
        val quit = Habit("quit", "Smoking", kind = HabitKind.Quit)
        val s = village(read, quit)
        for (h in 0..23) DayCall.of(s, day, LocalTime.of(h, 0))?.let {
            assertTrue("Smoking" !in it.title + it.text)
            assertTrue(it.keep.none { k -> k.quit })
        }
    }

    @Test fun itGoesQuietWhenNobodyAnswers() {
        val s = Actions.checkHabit(village(read), "read", day, eight)
        assertNotNull(DayCall.of(s, day.plusDays(5), eight))
        assertNull(DayCall.of(s, day.plusDays(6), eight))
        assertEquals("The village is still here", DayCall.of(s, day.plusDays(7), eight)!!.title)
        assertNull(DayCall.of(s, day.plusDays(8), eight))
    }

    @Test fun theTimeRoundTrips() {
        val s = DayCall.set(village(read), LocalTime.of(20, 0, 7))
        assertEquals(eight, s.rhythm.call)
        assertEquals(eight, Save.decode(Save.encode(s)).rhythm.call)
        assertNull(DayCall.set(s, null).rhythm.call)
    }
}
