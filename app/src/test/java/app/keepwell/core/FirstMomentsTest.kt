package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** A village as the tour leaves it on [day]: a habit kept, its gift opened, a tower built, the farewell passed. */
internal fun touredVillage(day: LocalDate): GameState {
    var s = Actions.saveHabit(Onboarding.start().copy(tour = Tour.Keep), Habit("walk", "Walk", goal = Goal.Exercise), day)
    s = Onboarding.next(Actions.checkHabit(s, "walk", day, LocalTime.of(18, 0)))
    s = Onboarding.advance(GiftRules.open(s)!!.first)
    val (x, z) = Village.freeSpot(s, Onboarding.BUILD)!!
    s = Onboarding.advance(Actions.advance(Onboarding.quick(Actions.build(s, Onboarding.BUILD, x, z, 0L)!!), Onboarding.QUICK_MS))
    check(s.tour == Tour.Farewell)
    return Hints.closeTour(s, Onboarding.next(s), day)
}

/**
 * The first-time moments for what the tour no longer teaches: the army camp, the workshop, training
 * and the first raid. Each comes when its system can first be started, once, never during the tour,
 * and never on a day another hint was shown.
 */
class FirstMomentsTest {
    private val day = LocalDate.of(2026, 12, 7)
    private val next = day.plusDays(1)
    private val army = listOf(Hint.Camp, Hint.Workshop, Hint.Train, Hint.Raid)

    private fun toured(): GameState = touredVillage(day)

    /** [kind] built at a free spot and finished by [now] plus its build time. */
    private fun built(s: GameState, kind: Kind, now: Long): GameState {
        val (x, z) = Village.freeSpot(s, kind)!!
        return Actions.advance(Actions.build(s, kind, x, z, now)!!, now + kind.levels[0].minutes * 60_000L + 1)
    }

    private fun with(s: GameState, vararg seen: Hint) = s.copy(hints = s.hints + seen)

    @Test fun theTourDayEndsWithoutAHint() {
        val s = toured()
        assertEquals(Tour.Done, s.tour)
        assertNull("the farewell was the day's last word", Hints.due(s, day))
        assertEquals(Hint.Camp, Hints.due(s, next))
    }

    @Test fun noMomentWhileTheTourRuns() {
        // A village that could start every system the moments teach.
        val s = toured().copy(hintedOn = null)
        val raid = with(s, Hint.Camp, Hint.Workshop, Hint.Train).copy(army = mapOf(Troop.Warden to 4))
        assertTrue(Hints.shows(Hint.Camp, s, next))
        assertTrue(Hints.shows(Hint.Raid, raid, next))
        for (t in Tour.STEPS) {
            assertNull("$t", Hints.due(s.copy(tour = t), next))
            assertNull("$t", Hints.due(raid.copy(tour = t), next))
        }
    }

    @Test fun theCampComesWhileOneCanBeStarted() {
        val s = toured()
        assertEquals(Hint.Camp, Hints.due(s, next))
        assertFalse("no deed", Hints.shows(Hint.Camp, s.copy(deeds = 0), next))
        assertFalse("not enough dew", Hints.shows(Hint.Camp, s.copy(store = Stock()), next))
        val (x, z) = Village.freeSpot(s, Kind.Camp)!!
        val rising = Actions.build(s, Kind.Camp, x, z, 1L)!!
        assertFalse("one is under way", Hints.shows(Hint.Camp, rising, next))
        assertFalse("one stands", Hints.shows(Hint.Camp, built(s, Kind.Camp, 1L), next))
    }

    @Test fun eachMomentShowsOnce() {
        val s = Hints.shown(toured(), Hint.Camp, next)
        assertNull("one a day", Hints.due(s, next))
        assertEquals("the camp is not asked for again", Hint.Workshop, Hints.due(s, next.plusDays(1)))
        val all = with(s, *army.toTypedArray()).copy(army = mapOf(Troop.Warden to 4))
        assertNull(Hints.due(all, next.plusDays(1)))
    }

    @Test fun theWorkshopComesWhileOneCanBeStarted() {
        val s = with(toured(), Hint.Camp)
        assertEquals(Hint.Workshop, Hints.due(s, next))
        assertFalse("no deed", Hints.shows(Hint.Workshop, s.copy(deeds = 0), next))
        assertFalse("one stands", Hints.shows(Hint.Workshop, built(s, Kind.Barracks, 1L), next))
    }

    @Test fun trainingWaitsForAWorkshopAndAnEmptyCamp() {
        val bare = with(toured(), Hint.Camp, Hint.Workshop)
        assertFalse("no workshop", Hints.shows(Hint.Train, bare, next))
        val s = built(bare, Kind.Barracks, 1L)
        assertEquals(Hint.Train, Hints.due(s, next))
        assertFalse("troops in camp", Hints.shows(Hint.Train, s.copy(army = mapOf(Troop.Warden to 1)), next))
        assertFalse("troops training", Hints.shows(Hint.Train, Actions.train(s, Troop.Warden, 2L)!!, next))
        assertFalse("a village that has raided", Hints.shows(Hint.Train, s.copy(stars = mapOf(Hints.DEN.id to 1)), next))
        assertFalse("not enough dew", Hints.shows(Hint.Train, s.copy(store = Stock()), next))
    }

    @Test fun theRaidWaitsForTroopsAndADeed() {
        val bare = built(with(toured(), Hint.Camp, Hint.Workshop, Hint.Train), Kind.Barracks, 1L)
        assertFalse("no troops", Hints.shows(Hint.Raid, bare, next))
        val s = bare.copy(army = mapOf(Troop.Warden to 4))
        assertEquals(Hint.Raid, Hints.due(s, next))
        assertFalse("no deed", Hints.shows(Hint.Raid, s.copy(deeds = 0), next))
        assertFalse("more still training", Hints.shows(Hint.Raid, Actions.train(s.copy(army = mapOf(Troop.Warden to 2)), Troop.Warden, 2L)!!, next))
        assertFalse("the den is won", Hints.shows(Hint.Raid, s.copy(stars = mapOf(Hints.DEN.id to 1), taken = setOf(Hints.DEN.id)), next))
        assertFalse("the den was raided", Hints.shows(Hint.Raid, s.copy(stars = mapOf(Hints.DEN.id to 1)), next))
    }

    @Test fun aMomentTakesTheDayFromTheOtherHints() {
        val s = Hints.shown(toured(), Hint.Camp, next).copy(pile = Stock(food = 5))
        assertNull(Hints.due(s, next))
        assertEquals(Hint.Piles, Hints.due(s, next.plusDays(1)))
    }

    @Test fun theLockWaitsBehindTheArmy() {
        val s = with(toured(), Hint.Defence).copy(activeDays = (0L..3L).map { day.plusDays(it) }.toSet())
        assertTrue(Hints.shows(Hint.Lock, s, next))
        assertEquals(Hint.Camp, Hints.due(s, next))
    }

    /** A new player who does what each moment asks gets one a day, in the order the army is built. */
    @Test fun theFirstDaysGiveOneMomentEach() {
        var s = toured()
        val got = mutableListOf<Hint?>()
        for (i in 1L..6L) {
            val d = day.plusDays(i)
            val now = i * 86_400_000L
            s = s.copy(activeDays = s.activeDays + d)
            val h = Hints.due(s, d)
            got += h
            if (h != null) s = Hints.shown(s, h, d)
            assertNull("one a day", Hints.due(s, d))
            s = when (h) {
                Hint.Camp -> built(s, Kind.Camp, now)
                Hint.Workshop -> built(s, Kind.Barracks, now)
                Hint.Train -> {
                    var t = s
                    repeat(4) { t = Actions.train(t, Troop.Warden, now)!! }
                    Actions.advance(t, now + 4 * Troop.Warden.seconds * 1000L + 1)
                }
                // The den falls and the troops sent are spent.
                Hint.Raid -> Deeds.spend(s.copy(army = emptyMap(), stars = mapOf(Hints.DEN.id to 3), taken = setOf(Hints.DEN.id)))
                else -> s
            }
        }
        assertEquals(listOf(Hint.Defence, Hint.Camp, Hint.Workshop, Hint.Train, Hint.Raid, Hint.Lock), got)
    }

    /**
     * Villages saved before the moments know their army: none is told to train or raid, and none
     * hears of a building it has. The early save never built a workshop, so it may hear of that one.
     */
    @Test fun oldSavesAreNotTaughtTheirOwnArmy() {
        for (n in listOf("early", "mid", "late")) {
            val s = Save.decode(javaClass.getResource("/saves/v7-$n.json")!!.readText())
            assertEquals(Tour.Done, s.tour)
            for (h in listOf(Hint.Train, Hint.Raid)) assertFalse("$n: $h", Hints.shows(h, s, next))
            for ((h, k) in listOf(Hint.Camp to Kind.Camp, Hint.Workshop to Kind.Barracks)) {
                if (Village.count(s, k) > 0) assertFalse("$n: $h", Hints.shows(h, s, next))
            }
        }
    }
}
