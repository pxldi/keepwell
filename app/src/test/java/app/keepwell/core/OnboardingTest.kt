package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class OnboardingTest {
    private val day = LocalDate.of(2026, 12, 5)
    private val evening = LocalTime.of(18, 30)
    private val walk = Habit("walk", "Walk", yields = Res.Timber, goal = Goal.Exercise)

    /** What the game does after each action: the tour moves on for every goal met. */
    private fun act(s: GameState) = Onboarding.advance(s)

    /** The tour's defence fought to its end, settled as the app settles it. */
    private fun defend(s: GameState, seed: Long = 1): Pair<GameState, Battle> {
        val b = Onboarding.defence(s, seed)
        b.run()
        return act(Onboarding.defended(s, b.holding && !b.retreated)) to b
    }

    @Test fun aNewGameStartsAtTheWelcomeWithHearthOnlyAndNoLooseTroops() {
        val s = Onboarding.start()
        assertEquals(Tour.Welcome, s.tour)
        assertTrue(s.army.isEmpty())
        assertTrue(Camps.troops(s).isEmpty())
        assertEquals(listOf(Kind.Hall), s.buildings.map { it.kind })
        assertEquals(1, Village.builders(s))
        assertEquals(Start.village().buildings, s.buildings)
        assertEquals(Start.village().store, s.store)
    }

    @Test fun theTourTeachesKeepDeedTowerDefenceInThatOrder() {
        assertEquals(
            listOf(Tour.Welcome, Tour.Habit, Tour.Keep, Tour.Build, Tour.Defend, Tour.Sky, Tour.Farewell),
            Tour.STEPS,
        )
    }

    @Test fun theWholeTourPlaysThroughWithTheRealRules() {
        var s = Onboarding.next(Onboarding.start())
        assertEquals(Tour.Habit, s.tour)

        s = act(Actions.saveHabit(s, walk))
        assertEquals(Tour.Keep, s.tour)
        assertEquals(KeepStage.Open(s.habits[0]), Onboarding.keep(s, day, evening))
        val home = Onboarding.home(s)!!
        assertEquals("a goal places its building, and the habit lives there", Kind.TrainingYard, home.kind)

        val before = s
        s = act(Actions.checkHabit(s, "walk", day, evening))
        assertEquals("the keep step waits for a tap", Tour.Keep, s.tour)
        val kept = Onboarding.keep(s, day, evening) as KeepStage.Kept
        assertEquals(before.store + kept.amount, s.store)
        assertEquals("the keep gives a deed", before.deeds + 1, s.deeds)
        assertEquals("its home's lamp is lit", Lamp.Lit, Homes.lamps(s, day, evening)[home.id])
        assertEquals("its villager is at work", HabitDay.Kept, Villagers.of(s, day.atTime(evening), 8).single().day)

        s = Onboarding.next(s)
        assertEquals(Tour.Build, s.tour)
        assertEquals("the defence waits for the tower", "Build a tower first", Defence.blocked(s))
        val spot = Village.freeSpot(s, Onboarding.BUILD)!!
        val t0 = 1_000_000L
        val deeds = s.deeds
        s = act(Onboarding.quick(Actions.build(s, Onboarding.BUILD, spot.first, spot.second, t0)!!))
        assertEquals("the tower takes the deed", deeds - 1, s.deeds)
        val site = s.sites.single()
        assertEquals(Onboarding.QUICK_MS, site.left)
        assertEquals("a site does not count", Tour.Build, s.tour)
        s = act(Actions.advance(s, t0 + Onboarding.QUICK_MS))
        assertEquals(1, Village.level(s, Kind.Tower))
        assertEquals(Tour.Defend, s.tour)

        val store = s.store
        val (after, b) = defend(s)
        assertTrue("the first defence holds", b.holding)
        s = after
        assertEquals(Tour.Sky, s.tour)
        assertEquals("the tour's defence pays nothing", store, s.store)
        assertEquals("and takes nothing", 0, s.ladder.step)
        assertNull("the day's real defence is still to come", s.defendedOn)
        assertTrue("the tour taught the defence, so its hint is spent", Hint.Defence in s.hints)

        assertEquals("the sky step waits for Yes or Not now", Tour.Sky, act(s).tour)
        s = Onboarding.next(s)
        assertEquals(Tour.Farewell, s.tour)
        assertEquals("the farewell shows the habit's home", home.id, Onboarding.home(s)!!.id)
        s = Onboarding.next(s)
        assertEquals(Tour.Done, s.tour)
        assertTrue("finishing the tour gives no troops", s.army.isEmpty())
    }

    @Test fun theTourDefenceHoldsWhereverTheTowerStands() {
        val lost = mutableListOf<String>()
        var slowest = 0f
        for (habit in listOf(walk, Habit("own", "Tidy"), Habit("wake", "Wake up", goal = Goal.Sleep))) {
            val base = Actions.checkHabit(Actions.saveHabit(Onboarding.start().copy(tour = Tour.Build), habit), habit.id, day, evening)
            val lo = Village.openStart(1)
            val hi = Village.openEnd(1) - Onboarding.BUILD.size
            for (x in lo..hi) for (z in lo..hi) {
                if (!Village.fits(base, Onboarding.BUILD.size, x, z)) continue
                val built = Actions.advance(Onboarding.quick(Actions.build(base, Onboarding.BUILD, x, z, 0L)!!), Onboarding.QUICK_MS)
                for (seed in 1L..3L) {
                    val b = Onboarding.defence(built, seed)
                    b.run()
                    val hearth = b.structures.first { it.site.main }
                    if (!b.holding || hearth.hp < hearth.site.hp) lost += "${habit.name} $x,$z seed $seed"
                    slowest = maxOf(slowest, b.time)
                }
            }
        }
        assertTrue("${lost.size} lost: ${lost.take(40)}", lost.isEmpty())
        assertTrue("the slowest is over in $slowest s", slowest < 40f)
    }

    @Test fun aLostOrStoppedDefenceWaitsForAnotherTry() {
        val s = Onboarding.start().copy(tour = Tour.Defend, buildings = Onboarding.start().buildings + Building(9, Kind.Tower, 1, 10, 10))
        assertEquals(s, Onboarding.defended(s, held = false))
        assertEquals(Tour.Sky, Onboarding.defended(s, held = true).tour)
        assertEquals("only the tour's own defence moves it", s.copy(tour = Tour.Done), Onboarding.defended(s.copy(tour = Tour.Done), held = true))
    }

    @Test fun skippingTheHabitStepPassesOverTheKeep() {
        val s = Onboarding.next(Onboarding.next(Onboarding.start()))
        assertEquals(Tour.Build, s.tour)
    }

    @Test fun aTowerAlreadyStandingGoesStraightToTheDefence() {
        val s = Onboarding.start().copy(tour = Tour.Keep, buildings = Onboarding.start().buildings + Building(9, Kind.Tower, 1, 10, 10))
        assertEquals(Tour.Defend, Onboarding.next(s).tour)
    }

    @Test fun noStepWaitsForATowerTheVillageCannotHave() {
        val start = Onboarding.start().copy(tour = Tour.Keep)
        assertEquals("no deed left", Tour.Sky, Onboarding.next(start.copy(deeds = 0)).tour)
        assertEquals("no gold left", Tour.Sky, Onboarding.next(start.copy(store = Stock())).tour)
        // A builder busy on something else finishes, so the step waits for it.
        val camp = Village.freeSpot(start, Kind.Camp)!!
        val busy = Actions.build(start, Kind.Camp, camp.first, camp.second, 0L)!!
        assertEquals(Tour.Build, Onboarding.next(busy).tour)
        // A defence with its tower gone moves on too.
        assertEquals(Tour.Sky, Onboarding.advance(start.copy(tour = Tour.Defend)).tour)
    }

    @Test fun everyStepReachesTheEndFromAnEmptyVillage() {
        for (step in Tour.STEPS) {
            var s = Onboarding.start().copy(tour = step, store = Stock(), deeds = 0)
            var taps = 0
            while (s.tour != Tour.Done && taps < Tour.entries.size) {
                // A tap where the step offers one, as the coach marks and the sky's Not now do.
                s = Onboarding.advance(if (s.tour == Tour.Defend) Onboarding.defended(s, held = true) else Onboarding.next(s))
                taps++
            }
            assertEquals("from $step", Tour.Done, s.tour)
        }
    }

    @Test fun anEndedTourStaysEnded() {
        val s = Onboarding.end(Onboarding.start())
        assertEquals(s, Onboarding.next(s))
        assertEquals(s, Onboarding.end(s))
        assertEquals(s, Onboarding.advance(s))
        assertTrue(s.army.isEmpty())
    }

    @Test fun onlyTheToursTowerIsQuick() {
        val s = Onboarding.start().copy(tour = Tour.Build)
        val (fx, fz) = Village.freeSpot(s, Kind.Farm)!!
        val farm = Actions.build(s, Kind.Farm, fx, fz, 0L)!!
        assertEquals(Kind.Farm.levels[0].minutes * 60_000L, farm.sites.single().total)
        assertEquals(farm, Onboarding.quick(farm))

        val (cx, cz) = Village.freeSpot(s, Kind.Camp)!!
        val camp = Actions.build(s, Kind.Camp, cx, cz, 0L)!!
        assertEquals(Kind.Camp.levels[0].minutes * 60_000L, camp.sites.single().total)

        val (tx, tz) = Village.freeSpot(s, Kind.Tower)!!
        val tower = Actions.build(s, Kind.Tower, tx, tz, 0L)!!
        assertEquals(Onboarding.QUICK_MS, tower.sites.single().left)
        assertEquals(Onboarding.QUICK_MS, tower.sites.single().total)

        val later = Actions.build(s.copy(tour = Tour.Done), Kind.Tower, tx, tz, 0L)!!
        assertEquals(later, Onboarding.quick(later))
        assertEquals(Kind.Tower.levels[0].minutes * 60_000L, later.sites.single().total)
    }

    @Test fun theStartingStoreAndDeedsPayForTheTower() {
        val s = Onboarding.start()
        assertTrue(s.store.covers(Onboarding.BUILD.levels[0].cost))
        assertTrue(Deeds.has(s))
        assertNull(Village.blockedBuild(s, Onboarding.BUILD))
    }

    @Test fun aTimedHabitOutsideItsWindowSaysWhenItOpens() {
        val wake = Habit("wake", "Wake up", window = Window(LocalTime.of(7, 0)), goal = Goal.Sleep)
        val s = Actions.saveHabit(Onboarding.start().copy(tour = Tour.Habit), wake)
        val early = Onboarding.keep(s, day, LocalTime.of(5, 0)) as KeepStage.Shut
        assertEquals(LocalTime.of(6, 45), early.opens)
        assertTrue(!early.closed)
        assertTrue((Onboarding.keep(s, day, evening) as KeepStage.Shut).closed)
        assertEquals(KeepStage.Open(s.habits[0]), Onboarding.keep(s, day, LocalTime.of(7, 5)))
    }

    @Test fun aHabitWithoutAGoalLivesAtTheHearth() {
        val s = Actions.saveHabit(Onboarding.start().copy(tour = Tour.Habit), Habit("own", "Tidy"))
        assertEquals(Kind.Hall, Onboarding.home(s)?.kind)
        assertNull(Onboarding.home(Onboarding.start()))
    }

    @Test fun theDefenceComesFromTheSideOfTheTower() {
        val s = Onboarding.start()
        fun edge(x: Int, z: Int) = Onboarding.defence(s.copy(buildings = s.buildings + Building(9, Kind.Tower, 1, x, z)), 1).edges.single()
        assertEquals(0, edge(7, 15))
        assertEquals(1, edge(24, 15))
        assertEquals(2, edge(15, 7))
        assertEquals(3, edge(15, 24))
    }

    @Test fun everyStepRoundTripsThroughASave() {
        for (t in Tour.entries) {
            val s = Onboarding.start().copy(tour = t)
            assertEquals(t, Save.decode(Save.encode(s)).tour)
        }
    }

    @Test fun anOldSaveInAStepThatWasTakenOutResumesAtTheBuild() {
        fun at(step: String) = Save.decode("""{"version":${Save.CURRENT},"state":{"habits":[],"nextId":3,"tour":"$step"}}""").tour
        assertEquals(Tour.Build, at("Fight"))
        assertEquals(Tour.Build, at("Build"))
        assertEquals(Tour.Sky, at("Sky"))
        assertEquals(Tour.Farewell, at("Farewell"))
        assertEquals(Tour.Done, at("Done"))
        for (t in Tour.entries) assertEquals(t, at(t.name))
    }

    @Test fun anOldSaveNeverShowsTheTour() {
        val old = """{"version":5,"state":{"habits":[],"nextId":3}}"""
        assertEquals(Tour.Done, Save.decode(old).tour)
        val finished = """{"version":${Save.CURRENT},"state":{"habits":[],"nextId":3,"tour":"Done"}}"""
        assertEquals(Tour.Done, Save.decode(finished).tour)
    }

    @Test fun aReplayedTourStartsAgainAndPlaysThrough() {
        // Replay the tour (Settings) throws the village away for a new game at the welcome.
        var s = Onboarding.start()
        assertEquals(Tour.Welcome, s.tour)
        s = act(Actions.saveHabit(Onboarding.next(s), walk))
        s = Onboarding.next(act(Actions.checkHabit(s, "walk", day, evening)))
        val spot = Village.freeSpot(s, Onboarding.BUILD)!!
        s = act(Actions.advance(Onboarding.quick(Actions.build(s, Onboarding.BUILD, spot.first, spot.second, 0L)!!), Onboarding.QUICK_MS))
        s = defend(s).first
        assertNotNull(s)
        assertEquals(Tour.Done, Onboarding.next(Onboarding.next(s)).tour)
    }

    @Test fun theStartersComeWithTheirGoals() {
        assertEquals(listOf("Wake up", "Walk", "Cook", "Read", "Stretch"), Onboarding.STARTERS.map { it.name })
        assertEquals(listOf(Goal.Sleep, Goal.Exercise, Goal.Other, Goal.Study, Goal.Exercise), Onboarding.STARTERS.map { it.goal })
    }
}
