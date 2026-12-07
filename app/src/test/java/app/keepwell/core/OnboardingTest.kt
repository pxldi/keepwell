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

    @Test fun aNewGameStartsAtTheWelcomeWithHearthOnlyAndNoLooseTroops() {
        val s = Onboarding.start()
        assertEquals(Tour.Welcome, s.tour)
        assertTrue(s.army.isEmpty())
        assertTrue(Camps.troops(s).isEmpty())
        assertEquals(listOf(Kind.Hall), s.buildings.map { it.kind })
        assertEquals(1, Village.builders(s))
        assertEquals(Start.village().buildings, s.buildings)
        assertEquals(Start.village().store, s.store)
        assertTrue(Village.used(s) < Village.space(s))
    }

    @Test fun theWholeTourPlaysThroughWithTheRealRules() {
        var s = Onboarding.next(Onboarding.start())
        assertEquals(Tour.Habit, s.tour)

        s = act(Actions.saveHabit(s, walk))
        assertEquals(Tour.Keep, s.tour)
        assertEquals(KeepStage.Open(s.habits[0]), Onboarding.keep(s, day, evening))
        assertTrue("a goal places its building", s.buildings.any { it.kind == Kind.TrainingYard })

        val before = s
        s = act(Actions.checkHabit(s, "walk", day, evening))
        assertEquals("the keep step waits for a tap", Tour.Keep, s.tour)
        val kept = Onboarding.keep(s, day, evening) as KeepStage.Kept
        // The only habit brings in the whole harvest: the Hearth's garden, as no yard stands yet.
        assertEquals(Village.harvest(before), kept.amount)
        assertEquals(before.store + kept.amount, s.store)

        s = Onboarding.next(s)
        assertEquals(Tour.Sky, s.tour)
        assertEquals("the sky step waits for Yes or Not now", Tour.Sky, act(s).tour)
        s = Onboarding.next(s)
        assertEquals(Tour.Build, s.tour)
        assertEquals(Kind.Camp, Onboarding.nextBuild(s))
        val campSpot = Village.freeSpot(s, Kind.Camp)!!
        val t0 = 1_000_000L
        s = act(Actions.build(s, Kind.Camp, campSpot.first, campSpot.second, t0)!!)
        val campSite = s.sites.single()
        assertEquals(Onboarding.QUICK_MS, campSite.left)
        assertEquals("the bar starts empty", 0f, campSite.progress, 0.001f)
        assertEquals(Tour.Build, s.tour)
        assertEquals(Kind.Barracks, Onboarding.nextBuild(s))
        val t1 = t0 + Onboarding.QUICK_MS
        s = act(Actions.advance(s, t1))
        assertEquals(1, Village.level(s, Kind.Camp))
        assertEquals("still in Build until the workshop stands too", Tour.Build, s.tour)
        assertEquals(Kind.Barracks, Onboarding.nextBuild(s))

        val shopSpot = Village.freeSpot(s, Kind.Barracks)!!
        s = act(Actions.build(s, Kind.Barracks, shopSpot.first, shopSpot.second, t1)!!)
        val shopSite = s.sites.single()
        assertEquals(Onboarding.QUICK_MS, shopSite.left)
        assertEquals("the bar starts empty", 0f, shopSite.progress, 0.001f)
        assertEquals(Tour.Build, s.tour)
        assertNull(Onboarding.nextBuild(s))
        val t2 = t1 + Onboarding.QUICK_MS
        s = act(Actions.advance(s, t2))
        assertEquals(1, Village.level(s, Kind.Barracks))
        assertEquals(Tour.Fight, s.tour)

        assertEquals(FightStage.Train(4), Onboarding.fight(s))
        s = act(Actions.train(s, Troop.Warden, t2)!!)
        assertEquals(FightStage.Train(3), Onboarding.fight(s))
        s = act(Actions.train(s, Troop.Warden, t2)!!)
        assertEquals(FightStage.Train(2), Onboarding.fight(s))
        s = act(Actions.train(s, Troop.Warden, t2)!!)
        assertEquals(FightStage.Train(1), Onboarding.fight(s))
        s = act(Actions.train(s, Troop.Warden, t2)!!)
        assertEquals("the troops still train", FightStage.Waiting(4), Onboarding.fight(s))
        // The tour's troops train within seconds.
        s = act(Actions.advance(s, t2 + 4 * Training.QUICK_MS))
        assertEquals(FightStage.Attack, Onboarding.fight(s))

        val den = Campaign.target(Onboarding.TARGET)!!
        val r = attack(den, s.army)
        assertTrue("$r", r.stars > 0)
        s = act(Actions.settleRaid(s, den.id, r))
        assertEquals(Tour.Farewell, s.tour)

        s = Onboarding.next(s)
        assertEquals(Tour.Done, s.tour)
        assertEquals("finishing the tour gives nothing back", 0, s.army[Troop.Warden] ?: 0)
    }

    @Test fun skippingTheHabitStepPassesOverTheKeep() {
        val s = Onboarding.next(Onboarding.next(Onboarding.start()))
        assertEquals(Tour.Build, s.tour)
    }

    @Test fun skippingTheBuildRequiresBothCampAndWorkshop() {
        // The step before Build, wherever the tour puts it.
        val onlyShop = Onboarding.start().copy(tour = Tour.entries[Tour.Build.ordinal - 1], buildings = Onboarding.start().buildings + Building(9, Kind.Barracks, 1, 4, 4))
        assertEquals(Tour.Build, Onboarding.next(onlyShop).tour)
        val both = onlyShop.copy(buildings = onlyShop.buildings + Building(10, Kind.Camp, 1, 8, 4))
        assertEquals(Tour.Fight, Onboarding.next(both).tour)
    }

    @Test fun everyStepCanBeSkippedToTheEnd() {
        var s = Onboarding.start()
        val seen = mutableListOf(s.tour)
        while (s.tour != Tour.Done) { s = Onboarding.next(s); seen += s.tour }
        assertEquals(Tour.Done, seen.last())
        assertTrue(seen.size <= Tour.entries.size)
    }

    @Test fun leavingOrSkippingBeforeTheFightAddsNoFreeTroops() {
        val left = Onboarding.end(Onboarding.start())
        assertEquals(Tour.Done, left.tour)
        assertTrue(left.army.isEmpty())
        val skipped = Onboarding.skip(Onboarding.start())
        assertEquals(Tour.Done, skipped.tour)
        assertTrue(skipped.army.isEmpty())
    }

    @Test fun leavingDuringTheFightGivesNothingBack() {
        val s = Onboarding.start().copy(tour = Tour.Fight)
        assertEquals(s.army, Onboarding.end(s).army)
    }

    @Test fun anEndedTourStaysEnded() {
        val s = Onboarding.end(Onboarding.start())
        assertEquals(s, Onboarding.next(s))
        assertEquals(s, Onboarding.end(s))
        assertEquals(s, Onboarding.advance(s))
    }

    @Test fun onlyTheToursCampAndWorkshopAreQuick() {
        val s = Onboarding.start().copy(tour = Tour.Build)
        val (fx, fz) = Village.freeSpot(s, Kind.Farm)!!
        val farm = Actions.build(s, Kind.Farm, fx, fz, 0L)!!
        assertEquals(Kind.Farm.levels[0].minutes * 60_000L, farm.sites.single().total)
        assertEquals(farm, Onboarding.quick(farm))

        val (cx, cz) = Village.freeSpot(s, Kind.Camp)!!
        val camp = Actions.build(s, Kind.Camp, cx, cz, 0L)!!
        assertEquals(Onboarding.QUICK_MS, camp.sites.single().left)
        assertEquals(Onboarding.QUICK_MS, camp.sites.single().total)

        val (bx, bz) = Village.freeSpot(s, Kind.Barracks)!!
        val shop = Actions.build(s, Kind.Barracks, bx, bz, 0L)!!
        assertEquals(Onboarding.QUICK_MS, shop.sites.single().left)
        assertEquals(Onboarding.QUICK_MS, shop.sites.single().total)

        val laterCamp = Actions.build(s.copy(tour = Tour.Done), Kind.Camp, cx, cz, 0L)!!
        assertEquals(laterCamp, Onboarding.quick(laterCamp))
        assertEquals(Kind.Camp.levels[0].minutes * 60_000L, laterCamp.sites.single().total)

        val laterShop = Actions.build(s.copy(tour = Tour.Done), Kind.Barracks, bx, bz, 0L)!!
        assertEquals(laterShop, Onboarding.quick(laterShop))
        assertEquals(Kind.Barracks.levels[0].minutes * 60_000L, laterShop.sites.single().total)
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

    @Test fun theFightAsksForACampThenAWorkshopWhenNobodyCanTrain() {
        val bare = Onboarding.start().copy(tour = Tour.Fight, army = emptyMap())
        assertEquals(FightStage.Camp, Onboarding.fight(bare))
        val withCamp = bare.copy(buildings = bare.buildings + Building(9, Kind.Camp, 1, 4, 4))
        assertEquals(FightStage.Workshop, Onboarding.fight(withCamp))
        assertEquals("brutes in camp can attack without a workshop", FightStage.Attack, Onboarding.fight(withCamp.copy(army = mapOf(Troop.Warden to 2))))
    }

    @Test fun aLostFightSendsThePlayerBackToTrain() {
        val s = Onboarding.start().copy(
            tour = Tour.Fight,
            army = emptyMap(),
            buildings = Onboarding.start().buildings + Building(9, Kind.Camp, 1, 4, 4) + Building(10, Kind.Barracks, 1, 8, 4),
        )
        assertEquals(FightStage.Train(Onboarding.ARMY), Onboarding.fight(s))
        val starterNeed = Kind.Camp.levels[0].cost + Kind.Barracks.levels[0].cost + Troop.Warden.cost * Onboarding.ARMY + Kind.Farm.levels[0].cost + Kind.House.levels[0].cost
        assertTrue("the starting store covers camp, workshop, four brutes, dew catcher, and first house", Start.village().store.covers(starterNeed))
    }

    @Test fun fourBrutesTakeTheDenFromAnySide() {
        val den = Campaign.target(Onboarding.TARGET)!!
        val army = mapOf(Troop.Warden to Onboarding.ARMY)
        val sides = listOf(-1f to 8f, 17f to 8f, 8f to -1f, 8f to 17f, -1f to -1f)
        for (seed in 1L..10L) for ((x, z) in sides) {
            val b = Battle(den.sites, den.posts, army, seed = seed, field = Campaign.FIELD)
            repeat(Onboarding.ARMY) { assertTrue(b.deploy(Troop.Warden, x, z)) }
            val r = b.run()
            assertTrue("seed $seed from $x,$z: $r", r.stars > 0)
        }
    }

    @Test fun noRaidersGatherDuringTheTour() {
        val s = Actions.saveHabit(Onboarding.start().copy(tour = Tour.Keep), walk)
        assertNull(Nudges.observe(s, day, evening).nudge.day)
        assertNotNull(Nudges.observe(s.copy(tour = Tour.Done), day, evening).nudge.day)
    }

    @Test fun theSkyStepIsSaved() {
        val s = Onboarding.start().copy(tour = Tour.Sky)
        assertEquals(Tour.Sky, Save.decode(Save.encode(s)).tour)
    }

    @Test fun theStepIsSavedAndAnOldSaveNeverShowsTheTour() {
        val s = Onboarding.start().copy(tour = Tour.Build)
        assertEquals(Tour.Build, Save.decode(Save.encode(s)).tour)
        val old = """{"version":5,"state":{"habits":[],"nextId":3}}"""
        assertEquals(Tour.Done, Save.decode(old).tour)
    }

    @Test fun theStartersComeWithTheirGoals() {
        assertEquals(listOf("Wake up", "Walk", "Cook", "Read", "Stretch"), Onboarding.STARTERS.map { it.name })
        assertEquals(listOf(Goal.Sleep, Goal.Exercise, Goal.Other, Goal.Study, Goal.Exercise), Onboarding.STARTERS.map { it.goal })
    }
}
