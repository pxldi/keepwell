package app.keepwell.core

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalsTest {
    private val today = LocalDate.of(2026, 12, 4)
    private val read = Habit("read", "Read", goal = Goal.Study, yields = Res.Food)
    private val wake = Habit("wake", "Get up", window = Window(LocalTime.of(7, 0)), goal = Goal.Sleep)
    private fun with(vararg h: Habit): GameState = h.fold(Start.village()) { s, it -> Actions.saveHabit(s, it) }

    /** Keeps [id] on [n] days in a row ending today. */
    private fun keep(s: GameState, id: String, n: Int, at: LocalTime? = null): GameState =
        (n - 1 downTo 0).fold(s) { acc, back -> Actions.checkHabit(acc, id, today.minusDays(back.toLong()), at) }

    @Test fun aGoalPutsItsBuildingInTheVillage() {
        val s = with(read)
        val b = Goals.building(s, Goal.Study)
        assertNotNull(b)
        assertEquals(1, b!!.level)
        assertTrue("it stands on open free ground", Village.inOpen(s, b.kind.size, b.x, b.z))
        assertEquals("one building per goal", 1, with(read, read.copy(id = "write", name = "Write")).buildings.count { it.kind == Kind.Scriptorium })
    }

    @Test fun eachGoalHasItsOwnBuilding() {
        assertEquals(Goal.entries.size, Goal.entries.map { it.kind }.toSet().size)
        for (g in Goal.entries) assertEquals(g, Goals.goalOf(g.kind))
    }

    @Test fun goalBuildingsAreNotInTheBuildList() {
        for (g in Goal.entries) assertNotNull(Village.blockedBuild(Start.village(), g.kind))
    }

    @Test fun anUntimedGoalLevelsByDaysKept() {
        var s = keep(with(read), "read", Goals.DAYS[1] - 1)
        assertEquals(1, Goals.level(s, Goal.Study))
        s = keep(s, "read", Goals.DAYS[1])
        assertEquals(2, Goals.level(s, Goal.Study))
        s = (1..Goals.DAYS[2]).fold(s) { acc, i -> Actions.checkHabit(acc, "read", today.plusDays(i.toLong())) }
        assertEquals("level 3 waits for a harder version", 2, Goals.level(s, Goal.Study))
        s = Growth.accept(s, "read", today.plusDays(30), s.habits.single().copy(name = "Read 5 pages"))
        assertEquals(3, Goals.level(s, Goal.Study))
    }

    @Test fun twoHabitsOfOneGoalCountADayOnce() {
        var s = with(read, read.copy(id = "write", name = "Write"))
        s = Actions.checkHabit(Actions.checkHabit(s, "read", today), "write", today)
        assertEquals(1, Goals.days(s, Goal.Study))
    }

    @Test fun aTimedGoalIsRaisedWithEmbersNotDays() {
        var s = keep(with(wake), "wake", 30, LocalTime.of(7, 0))
        assertEquals("days alone do not level it", 1, Goals.level(s, Goal.Sleep))
        val tower = Goals.building(s, Goal.Sleep)!!
        val cost = Kind.BellTower.levels[1].cost.embers
        assertNull(Actions.upgrade(s.copy(store = s.store.copy(embers = cost - 1)), tower.id, 0L))
        s = Actions.upgrade(s.copy(store = s.store.copy(embers = cost + 90)), tower.id, 0L)!!
        assertEquals("instant, no builder", 2, Goals.level(s, Goal.Sleep))
        assertEquals(90, s.store.embers)
        assertTrue(s.sites.isEmpty())
        assertNull("level 3 waits for a harder version", Actions.upgrade(s, s.buildings.first { it.kind == Kind.BellTower }.id, 0L))
    }

    @Test fun aDeletedTimedHabitKeepsTheLevelAndCountsDaysFromZero() {
        var s = keep(with(wake, wake.copy(id = "early", name = "Lights on", window = null)), "early", 5)
        val tower = Goals.building(s, Goal.Sleep)!!
        s = Actions.upgrade(s.copy(store = s.store + Stock(embers = 36)), tower.id, 0L)!!
        s = Actions.deleteHabit(s, "wake")
        assertEquals(2, Goals.level(s, Goal.Sleep))
        assertEquals(0, Goals.days(s, Goal.Sleep))
        s = s.copy(goals = s.goals + (Goal.Sleep to s.goals.getValue(Goal.Sleep).copy(raised = 1)))
        s = (1..Goals.DAYS[2]).fold(s) { acc, i -> Actions.checkHabit(acc, "early", today.plusDays(i.toLong())) }
        assertEquals(3, Goals.level(s, Goal.Sleep))
    }

    @Test fun aGoalWithoutHabitsKeepsItsBuilding() {
        val s = Actions.deleteHabit(keep(with(read), "read", 8), "read")
        assertEquals(2, Goals.level(s, Goal.Study))
    }

    @Test fun theHearthWaitsForEveryLiveGoalBuilding() {
        var s = with(read).copy(activeDays = (0L..20L).map { today.minusDays(it) }.toSet(), store = Stock(9999, 9999, 9999, 9999))
        val hall = s.buildings.first { it.kind == Kind.Hall }
        s = Actions.upgrade(s, hall.id, 0L)!!.let { Actions.finishAll(it, 0L) }
        assertEquals("level 1 is enough for Hearth 2", 2, Village.hearth(s))
        assertEquals("Needs the scriptorium at level 2", Village.blockedUpgrade(s, s.buildings.first { it.kind == Kind.Hall }))
        s = keep(s, "read", Goals.DAYS[1])
        assertNull(Village.blockedUpgrade(s, s.buildings.first { it.kind == Kind.Hall }))
    }

    @Test fun aGoalWithNoHabitDoesNotGateTheHearth() {
        val s = Actions.deleteHabit(with(read), "read").copy(activeDays = (0L..20L).map { today.minusDays(it) }.toSet())
        val hall = s.buildings.first { it.kind == Kind.Hall }.copy(level = 2)
        assertNull(Goals.blockedHearth(s.copy(buildings = s.buildings.map { if (it.kind == Kind.Hall) hall else it }), 3))
    }

    @Test fun theHearthAsksNoMoreThanAGoalBuildingsCap() {
        val active = (0L..60L).map { today.minusDays(it) }.toSet()
        val base = keep(with(read), "read", Goals.DAYS[2]).copy(activeDays = active)
        assertEquals("the scriptorium stops at its cap", Goals.BASE_CAP, Goals.level(base, Goal.Study))
        val hall = base.buildings.first { it.kind == Kind.Hall }.copy(level = 3)
        val s = base.copy(buildings = base.buildings.map { if (it.kind == Kind.Hall) hall else it })
        assertNull("declining the harder habit does not block Flame", Goals.blockedHearth(s, 4))
        val raised = s.copy(goals = s.goals + (Goal.Study to s.goals.getValue(Goal.Study).copy(raised = 1)))
        assertEquals("Needs the scriptorium at level 3", Goals.blockedHearth(raised, 4))
    }

    @Test fun goalBuildingsKeepGrowingWithTheHearth() {
        val days = keep(with(read), "read", Goals.DAYS[4])
        assertEquals("at Spark the cap holds it", Goals.BASE_CAP, Goals.level(days, Goal.Study))
        // The Hearth reaches Flame: the scriptorium grows to the level its days allow, up to the Hearth's cap.
        val hall = days.buildings.first { it.kind == Kind.Hall }
        val site = Construction(hall.id, Kind.Hall, 4, hall.x, hall.z, 1L, upgrade = true)
        val flame = Actions.hurry(days.copy(sites = listOf(site)), 1L)
        assertEquals(4, Goals.level(flame, Goal.Study))
        assertEquals(5, Goals.cap(flame.copy(buildings = flame.buildings.map { if (it.kind == Kind.Hall) it.copy(level = 5) else it }), Goal.Study))
    }

    @Test fun theScriptoriumCutsResearchCostsAndYieldsNothing() {
        val forge = Building(50, Kind.Forge, 1, 2, 2)
        val plain = Start.village().copy(buildings = Start.village().buildings + forge)
        val study = Actions.saveHabit(plain, read)
        assertEquals("no harvest of its own", Village.dailyYield(plain), Village.dailyYield(study))
        // The slinger's first research is the smallest: 25 dew, 40 gold, 10 iron.
        assertEquals(Troop.Slinger.research[0], Village.research(plain, Troop.Slinger, 1))
        assertEquals(Stock(food = 22, timber = 36, iron = 9), Village.research(study, Troop.Slinger, 1))
        val top = study.copy(buildings = study.buildings.map { if (it.kind == Kind.Scriptorium) it.copy(level = 5) else it })
        assertEquals(Stock(food = 17, timber = 28, iron = 7), Village.research(top, Troop.Slinger, 1))
        // What the button shows is what the forge charges.
        val rich = study.copy(store = Stock(500, 500, 500, 0), troopLevels = mapOf(Troop.Warden to 1))
        val cost = Village.research(rich, Troop.Warden, 1)
        assertEquals(rich.store - cost, Actions.research(rich, Troop.Warden)!!.store)
    }

    @Test fun missedDaysTakeNothingFromTheWatchOrTheResearch() {
        val forge = Building(50, Kind.Forge, 1, 2, 2)
        val tower = Building(51, Kind.Tower, 1, 10, 10)
        var s = Start.village().copy(buildings = Start.village().buildings + forge + tower)
        s = Actions.saveHabit(Actions.saveHabit(s, read), wake)
        s = s.copy(buildings = s.buildings.map { if (it.kind == Kind.BellTower || it.kind == Kind.Scriptorium) it.copy(level = 2) else it })
        fun towerDamage(v: GameState) = Campaign.villageSites(v).first { it.label == Kind.Tower.label }.damage
        val damage = towerDamage(s)
        val cost = Village.research(s, Troop.Warden, 1)
        // A week goes by with nothing kept.
        val later = Actions.advance(s, 7 * 24 * 3_600_000L)
        assertEquals(2, Goals.level(later, Goal.Sleep))
        assertEquals(2, Goals.level(later, Goal.Study))
        assertEquals(damage, towerDamage(later))
        assertEquals(cost, Village.research(later, Troop.Warden, 1))
    }

    @Test fun theStandingStoneRaisesEveryYield() {
        val farm = Building(50, Kind.Farm, 3, 2, 2)
        val plain = Start.village().copy(buildings = Start.village().buildings + farm)
        val stone = Actions.saveHabit(plain, Habit("tidy", "Tidy", goal = Goal.Other))
        // The farm's 30 and the Hearth's garden.
        assertEquals(30 + Village.BASE_HARVEST.food, Village.dailyYield(plain).food)
        val plainFood = 30 + Village.BASE_HARVEST.food
        assertEquals(plainFood + (plainFood * Goals.boost(stone)).toInt(), Village.dailyYield(stone).food)
        assertTrue(Village.dailyYield(stone).food > Village.dailyYield(plain).food)
    }

    @Test fun theTrainingYardGivesTroopsHealth() {
        val s = with(Habit("run", "Run", goal = Goal.Exercise))
        assertEquals(1.05f, Goals.toughness(s))
        val b = Battle(emptyList(), emptyList(), mapOf(Troop.Warden to 1), toughness = Goals.toughness(s), field = 16)
        b.deploy(Troop.Warden, 1f, 1f)
        assertEquals((UnitKind.Warden.hp * 1.05f).toInt(), b.fighters.single().maxHp)
    }

    @Test fun theBellTowerSetsTheWatchOnTheVillagesTowers() {
        val tower = Building(50, Kind.Tower, 1, 10, 10)
        val plain = Start.village().copy(buildings = Start.village().buildings + tower)
        val sleep = Actions.saveHabit(plain, wake)
        fun towerDamage(s: GameState) = Campaign.villageSites(s).first { it.label == Kind.Tower.label }.damage
        assertEquals("without a bell tower the tower hits as it always did", Kind.Tower.levels[0].damage, towerDamage(plain))
        assertEquals(11, towerDamage(sleep))
        val top = sleep.copy(buildings = sleep.buildings.map { if (it.kind == Kind.BellTower) it.copy(level = 5) else it })
        assertEquals(13, towerDamage(top))
        assertEquals("the daily defence uses it", 11, Campaign.defence(sleep, seed = 1).structures.first { it.site.label == Kind.Tower.label }.site.damage)
        assertEquals("and so do the raiders at the edge", 11, Nudges.battle(sleep, seed = 1).structures.first { it.site.label == Kind.Tower.label }.site.damage)
        assertEquals("buildings that do not shoot stay at 0", 0, Campaign.villageSites(top).first { it.label == Kind.BellTower.label }.damage)
    }

    @Test fun theBellTowerMakesTheNightWispTougher() {
        val waiting = Start.village().copy(watch = Watch(wisp = true))
        fun wispHp(s: GameState) = Campaign.defence(s, seed = 1).fighters.single { it.side == Side.Defend && it.kind == UnitKind.Wisp }.maxHp
        val plain = wispHp(waiting)
        assertEquals("without a bell tower the wisp is as it always was", UnitKind.Wisp.hp, plain)
        val sleep = Actions.saveHabit(waiting, wake)
        assertEquals(115, wispHp(sleep))
        val top = sleep.copy(buildings = sleep.buildings.map { if (it.kind == Kind.BellTower) it.copy(level = 5) else it })
        assertEquals(137, wispHp(top))
        assertEquals("the raiders at the edge meet the same wisp", 115, Nudges.battle(sleep, seed = 1).fighters.single { it.side == Side.Defend && it.kind == UnitKind.Wisp }.maxHp)
    }

    @Test fun aKeptSleepHabitNoLongerSpeedsBuilders() {
        val hour = 3_600_000L
        var s = with(wake.copy(window = null))
        s = s.copy(sites = listOf(Construction(90, Kind.Farm, 1, 3, 3, 10 * hour)), clock = 0L)
        s = Actions.checkHabit(s, "wake", today, null, now = 0L)
        assertNull("only the morning routine rings the builders' bell", s.bellAt)
        assertEquals(9 * hour, Actions.advance(s, hour).sites.single().left)
    }

    @Test fun focusAndTheMorningBellDoNotAddUp() {
        val hour = 3_600_000L
        val s = Start.village().copy(bellAt = 0L, sites = listOf(Construction(90, Kind.Farm, 1, 3, 3, 10 * hour)), clock = 0L, focus = FocusSession(60, 0L))
        assertEquals(10 * hour - 5 * hour, Actions.advance(s, hour).sites.single().left)
    }

    @Test fun goalsSurviveASave() {
        val s = keep(with(read, wake), "read", 3)
        assertEquals(s, Save.decode(Save.encode(s)))
        assertTrue(Save.encode(s).contains("\"Study\""))
    }

    @Test fun aRoutinePlayerClimbsAsFastAsAPlainOne() {
        var s = Playthrough.routineStart()
        var d = LocalDate.of(2026, 1, 1)
        val reached = mutableMapOf<Int, Int>()
        for (day in 1..40) {
            s = Playthrough.day(s, d)
            reached.putIfAbsent(Village.hearth(s), day)
            d = d.plusDays(1)
        }
        println("routine: hearth levels on days $reached; bell ${Goals.level(s, Goal.Sleep)}, scriptorium ${Goals.level(s, Goal.Study)}, embers ${s.store.embers}")
        assertTrue("Hearth 2 on day ${reached[2]}", (reached[2] ?: 99) <= 9)
        assertTrue("Hearth 3 on day ${reached[3]}", (reached[3] ?: 99) <= 21)
        assertEquals(3, Goals.level(s, Goal.Sleep))
        assertEquals(3, Goals.level(s, Goal.Study))
    }
}
