package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The daily defence's sides, its new raiders, its ladder and its pay by what stands. */
class DefenceTest {
    private val day = LocalDate.of(2026, 12, 7)
    // A defence needs a tower ([Defence.blocked]).
    private val start = Start.village().let { it.copy(buildings = it.buildings + Building(50, Kind.Tower, 1, 10, 10)) }

    @Test fun raidersComeFromTwoSidesThenThreeAndTheSidesChangeByDay() {
        for (level in 1..5) for (d in 0L..30L) {
            val e = Defence.edges(level, d)
            assertEquals(Defence.sides(level), e.size)
            assertEquals(e.distinct(), e)
            assertTrue(e.all { it in 0..3 })
        }
        assertEquals(2, Defence.sides(2))
        assertEquals(3, Defence.sides(4))
        assertTrue("the sides vary from day to day", (0L..30L).map { Defence.edges(3, it) }.distinct().size >= 4)
        assertEquals("the same day brings the same sides", Defence.edges(3, 20000), Defence.edges(3, 20000))
    }

    @Test fun everySideGetsItsShareOfEachWave() {
        val wave = Wave(0f, List(3) { UnitKind.Wolf } + List(3) { UnitKind.Bats })
        val b = Battle(listOf(Site("hall_1", 16f, 16f, 3, 500, main = true)), emptyList(), waves = listOf(wave), field = Village.SIZE, ring = 4, edges = listOf(0, 1))
        b.step()
        val raiders = b.fighters.filter { it.side == Side.Attack }
        assertEquals(6, raiders.size)
        val west = raiders.filter { it.x < 16f }
        assertEquals(3, west.size)
        assertTrue("both kinds come from the west", west.map { it.kind }.toSet().size == 2)
    }

    @Test fun theLadderMakesRaidersStronger() {
        val wave = listOf(Wave(0f, listOf(UnitKind.Guard)))
        fun troll(step: Int) = Battle(listOf(Site("hall_1", 16f, 16f, 3, 500, main = true)), emptyList(), waves = wave, field = Village.SIZE, edges = listOf(0), strength = Defence.strength(step))
            .also { it.step() }.fighters.single()
        assertTrue(troll(3).maxHp > troll(0).maxHp)
        assertTrue(troll(3).damage > troll(0).damage)
    }

    @Test fun aSapperBurstsTheWallItReachesAndFalls() {
        val walls = (14..18).map { z -> Site(Models.wall(1), 10.5f, z + 0.5f, 1, Walls.LEVELS[0].hp, wall = true) }
        val b = Battle(
            listOf(Site("hall_1", 16f, 16f, 3, 500, main = true)) + walls, emptyList(),
            waves = listOf(Wave(0.1f, listOf(UnitKind.Sapper))), field = Village.SIZE, edges = listOf(0),
        )
        b.run()
        assertTrue("the sapper fell in its blast", b.fighters.none { it.alive })
        val broken = b.structures.count { it.site.wall && !it.alive }
        assertTrue("it broke the wall it reached and the ones beside it: $broken", broken in 2..3)
        assertTrue("the hall stands", b.holding)
    }

    @Test fun aHurlerOutrangesATowerButNotTheMortar() {
        val tower = Site("tower_4", 16f, 16f, 1, 320, damage = 22, range = 5.5f)
        val hall = Site("hall_1", 25f, 25f, 3, 500, main = true)
        fun fight(extra: List<Site>): Battle {
            val b = Battle(listOf(tower, hall) + extra, emptyList(), waves = listOf(Wave(0.1f, listOf(UnitKind.Hurler))), field = Village.SIZE, edges = listOf(0), limit = 60f)
            b.run()
            return b
        }
        val alone = fight(emptyList())
        assertFalse("a tower alone falls to a hurler", alone.structures[0].alive)
        assertTrue("and never hits it", alone.fighters.single().alive)
        val mortar = Site("mortar", 14f, 18f, 2, 400, damage = 26, range = Campaign.MORTAR_RANGE, cooldown = Campaign.MORTAR_COOLDOWN, splash = 1.2f, blind = Campaign.MORTAR_BLIND)
        val covered = fight(listOf(mortar))
        assertFalse("a mortar beside the tower reaches the hurler", covered.fighters.single().alive)
    }

    @Test fun aHeldDefencePaysByWhatStandsAndClimbsTheLadder() {
        val whole = Actions.settleDefence(start, day, held = true, standing = 1f, whole = true)
        val half = Actions.settleDefence(start, day, held = true, standing = 0.5f, whole = false)
        assertTrue(whole.store.food > half.store.food)
        assertEquals(1, whole.ladder.step)
        assertEquals(1, whole.banners)
        assertEquals("pays once a day", whole, Actions.settleDefence(whole, day, held = true))
        assertEquals("a loss after the paid defence changes nothing", whole, Actions.settleDefence(whole, day, held = false))
        val next = Actions.settleDefence(whole, day.plusDays(1), held = true)
        assertEquals(2, next.ladder.step)
        assertTrue("a higher step pays more", next.store.food - whole.store.food > whole.store.food - start.store.food)
        val untouched = Defence.reward(3, 0, 1f, whole = true)
        assertTrue("an untouched Hearth pays a bonus", untouched.food > Defence.reward(3, 0, 1f, whole = false).food)
        assertEquals(Defence.TOP, (1..10).fold(start) { s, i -> Actions.settleDefence(s, day.plusDays(i.toLong()), held = true) }.ladder.step)
    }

    @Test fun aLostDefenceStepsBackOnceAndTakesNothing() {
        val s = start.copy(ladder = Ladder(3))
        val lost = Actions.settleDefence(s, day, held = false)
        assertEquals(2, lost.ladder.step)
        assertEquals("nothing is taken", s.store, lost.store)
        assertEquals(s.banners, lost.banners)
        assertEquals("a second loss the same day takes no second step", lost, Actions.settleDefence(lost, day, held = false))
        assertEquals(1, Actions.settleDefence(lost, day.plusDays(1), held = false).ladder.step)
        assertEquals("the foot of the ladder", start, Actions.settleDefence(start, day, held = false))
        assertEquals("a win after a loss climbs again", 3, Actions.settleDefence(lost, day, held = true).ladder.step)
    }

    @Test fun noTowerNoDefence() {
        val bare = Start.village()
        fun with(vararg kinds: Kind) = bare.copy(buildings = bare.buildings + kinds.mapIndexed { i, k -> Building(60 + i, k, 1, 4 + 3 * i, 4) })
        assertEquals("Build a tower first", Defence.blocked(bare))
        assertEquals("an air post shoots only fliers", "Build a tower first", Defence.blocked(with(Kind.AirPost)))
        assertEquals(null, Defence.blocked(with(Kind.Tower)))
        assertEquals(null, Defence.blocked(with(Kind.Mortar)))
        val site = bare.copy(sites = listOf(Construction(70, Kind.Tower, 1, 10, 10, 60_000L)))
        assertEquals("a tower still being built does not count", "Build a tower first", Defence.blocked(site))
        val waiting = bare.copy(watch = Watch(wisp = true), ladder = Ladder(2))
        assertEquals("refused: nothing is paid, spent or stepped", waiting, Actions.settleDefence(waiting, day, held = true))
        assertEquals(waiting, Actions.settleDefence(waiting, day, held = false))
    }

    @Test fun oldSavesStartAtTheFootOfTheLadder() {
        assertEquals(Ladder(), Save.decode("""{"version":${Save.CURRENT},"state":{"banners":3}}""").ladder)
        val s = start.copy(ladder = Ladder(4, day))
        assertEquals(s.ladder, Save.decode(Save.encode(s)).ladder)
    }
}
