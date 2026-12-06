package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Roadmap B3: troops and spells take real time at their own building, and the queues run side by side. */
class TrainingTest {
    private val minute = 60_000L
    private val t0 = 1_000_000L
    private val day = LocalDate.of(2026, 3, 2)

    /** A Hearth 5 village with every training building at its top level and four full camps: room for 44. */
    private fun village(): GameState {
        val s = Start.village()
        return s.copy(
            buildings = s.buildings.map { if (it.kind == Kind.Hall) it.copy(level = 5) else it } + listOf(
                Building(10, Kind.Barracks, 3, 2, 2),
                Building(11, Kind.Stoneworks, 2, 2, 6),
                Building(12, Kind.Loft, 1, 6, 2),
                Building(13, Kind.Shrine, 3, 6, 6),
                Building(14, Kind.Camp, 3, 24, 2),
                Building(15, Kind.Camp, 3, 24, 6),
                Building(16, Kind.Camp, 3, 24, 10),
                Building(17, Kind.Camp, 3, 24, 14),
            ),
            army = emptyMap(),
            store = Stock(food = 2000, timber = 2000, iron = 100, embers = 300),
        )
    }

    @Test fun aTroopReachesTheCampsAfterItsTrainingTime() {
        var s = Actions.train(village(), Troop.Warden, t0)!!
        assertEquals("paid at once", village().store - Troop.Warden.cost, s.store)
        assertEquals(0, Village.ready(s, Troop.Warden))
        assertEquals(Troop.Warden.space, Training.queuedSpace(s))
        assertEquals(0, Village.ready(Actions.advance(s, t0 + Troop.Warden.seconds * 1000L - 1), Troop.Warden))
        s = Actions.advance(s, t0 + Troop.Warden.seconds * 1000L)
        assertEquals(1, Village.ready(s, Troop.Warden))
        assertFalse(Training.busy(s))
    }

    @Test fun eachBuildingTrainsAtTheSameTime() {
        var s = village()
        s = Actions.train(s, Troop.Warden, t0)!!
        s = Actions.train(s, Troop.Rider, t0)!!
        s = Actions.train(s, Troop.Wisp, t0)!!
        s = Spells.brew(s, Spell.Rally, t0)!!
        assertEquals(4, s.queues.size)
        // The longest queue sets when all is done: one wisp, not the sum of all four.
        assertEquals(Troop.Wisp.seconds * 1000L, Training.allDone(s))
        s = Actions.advance(s, t0 + Troop.Wisp.seconds * 1000L)
        assertEquals(mapOf(Troop.Warden to 1, Troop.Rider to 1, Troop.Wisp to 1), s.army)
        assertEquals(mapOf(Spell.Rally to 1), s.spells)
    }

    @Test fun aQueueRunsWhileTheAppIsClosed() {
        var s = village()
        repeat(5) { s = Actions.train(s, Troop.Warden, t0)!! }
        // Hours later the app opens again: the whole queue is in camp.
        s = Actions.advance(s, t0 + 6 * 60 * minute)
        assertEquals(5, Village.ready(s, Troop.Warden))
        assertTrue(s.queues.isEmpty())
    }

    @Test fun aKeptHabitTakesAQuarterHourOffEveryQueue() {
        var s = village().copy(habits = listOf(Habit("a", "Read")), activeDays = setOf(day))
        s = Actions.train(s, Troop.Rider, t0)!!
        s = Actions.train(s, Troop.Warden, t0)!!
        s = Actions.train(s, Troop.Wisp, t0)!!
        s = Actions.checkHabit(s, "a", day, now = t0)
        // A colossus takes 15 minutes and a brute 5, so the quarter hour finishes both; the wisp takes 18.
        assertEquals(mapOf(Troop.Rider to 1, Troop.Warden to 1), s.army)
        assertEquals(3 * 60_000L, Training.queue(s, Kind.Loft).left)
    }

    @Test fun focusSpeedsTheQueuesUp() {
        val queued = Actions.train(village(), Troop.Ram, t0)!!
        val ram = Troop.Ram.seconds * 1000L
        val focused = queued.copy(focus = FocusSession(25, t0))
        assertEquals(1, Village.ready(Actions.advance(focused, t0 + ram / Training.FOCUS_SPEED), Troop.Ram))
        assertEquals(0, Village.ready(Actions.advance(queued, t0 + ram / Training.FOCUS_SPEED), Troop.Ram))
    }

    @Test fun takingATroopOffItsQueuePaysItBack() {
        val s = village()
        val queued = Actions.train(Actions.train(s, Troop.Archer, t0)!!, Troop.Archer, t0)!!
        val back = Training.cancel(queued, Troop.Archer, t0 + minute)!!
        assertEquals(1, Training.queue(back, Kind.Barracks).troops.size)
        assertEquals("the one in training keeps its time", Training.queue(queued, Kind.Barracks).left - minute, Training.queue(back, Kind.Barracks).left)
        assertEquals(s.store - Troop.Archer.cost, back.store + back.pile)
        assertNull(Training.cancel(back, Troop.Warden, t0 + minute))
    }

    @Test fun cancellingATroopOrSpellRefundsToTheStoreEvenWithYards() {
        val base = village().let { v ->
            val farmSpot = Village.freeSpot(v, Kind.Farm)!!
            val withFarm = v.copy(buildings = v.buildings + Building(90, Kind.Farm, 1, farmSpot.first, farmSpot.second))
            val lumberSpot = Village.freeSpot(withFarm, Kind.Lumber)!!
            withFarm.copy(
                buildings = withFarm.buildings + Building(91, Kind.Lumber, 1, lumberSpot.first, lumberSpot.second),
                store = Stock(food = 100, timber = 100, embers = 50),
            )
        }
        val queuedTroop = Actions.train(base, Troop.Archer, t0)!!
        val cancelledTroop = Training.cancel(queuedTroop, Troop.Archer, t0)!!
        assertEquals(base.store, cancelledTroop.store)
        assertTrue(cancelledTroop.pile.isEmpty)

        val queuedSpell = Spells.brew(base, Spell.Rally, t0)!!
        val cancelledSpell = Training.cancel(queuedSpell, Spell.Rally, t0)!!
        assertEquals(base.store, cancelledSpell.store)
        assertTrue(cancelledSpell.pile.isEmpty)
    }

    @Test fun queuedTroopsTakeTheirRoomInTheCamps() {
        var s = village()
        val room = Village.space(s)
        var n = 0
        while (Actions.blockedTrain(s, Troop.Warden) == null) { s = Actions.train(s, Troop.Warden, t0)!!; n++ }
        assertEquals(room / Troop.Warden.space, n)
        assertEquals("No room in the camps", Actions.blockedTrain(s, Troop.Warden))
        assertFalse(Training.armyReady(s))
        assertTrue("the full camp is the ready army", Training.armyReady(Training.finishAll(s)))
    }

    @Test fun troopsOpenOnlyWithTheirBuilding() {
        val s = village().let { v -> v.copy(buildings = v.buildings.filter { it.kind != Kind.Loft }) }
        assertEquals("Build a lantern loft first", Actions.blockedTrain(s, Troop.Wisp))
        val low = s.copy(buildings = s.buildings.map { if (it.kind == Kind.Stoneworks) it.copy(level = 1) else it })
        assertEquals("Needs stoneworks level 2", Actions.blockedTrain(low, Troop.Ram))
        assertNull(Actions.blockedTrain(low, Troop.Rider))
    }

    @Test fun aFullArmyAtBlazeTakesThreeToFourHours() {
        // A full Blaze army from the stoneworks, workshop and loft, the queues running side by side.
        var s = village()
        repeat(2) { s = Actions.train(s, Troop.Rider, t0)!! }
        repeat(4) { s = Actions.train(s, Troop.Wisp, t0)!! }
        while (Actions.blockedTrain(s, Troop.Archer) == null) s = Actions.train(s, Troop.Archer, t0)!!
        val hours = Training.allDone(s) / 3_600_000f
        // The workshop's 32 archers set the time; the other queues finish well before. So two or three attacks fit a day.
        assertTrue("$hours hours", hours in 3f..4f)
    }

    @Test fun theToursTroopsTrainInSeconds() {
        val s = Onboarding.start().let { it.copy(buildings = it.buildings + Building(40, Kind.Barracks, 1, 2, 2)) }
        assertTrue(Onboarding.active(s))
        assertEquals(Training.QUICK_MS, Training.time(s, Troop.Warden))
    }
}
