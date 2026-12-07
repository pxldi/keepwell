package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.stream.IntStream
import kotlin.math.floor

class PatrolTest {
    private val base = Start.village()

    /** [s] at Hearth [level], with a store that covers any cost. */
    private fun at(s: GameState, level: Int) = s.copy(
        buildings = s.buildings.map { if (it.kind == Kind.Hall) it.copy(level = level) else it },
        store = Stock(food = 5000, timber = 5000, iron = 500, embers = 500),
    )

    private fun withPost(s: GameState, level: Int, x: Int, z: Int, id: Int = 90) =
        s.copy(buildings = s.buildings + Building(id, Kind.PatrolPost, level, x, z))

    @Test fun itOpensAtFlameAndOneMayStand() {
        assertEquals("Opens at ${Village.hearthTitle(4)}", Village.blockedBuild(at(base, 3), Kind.PatrolPost))
        val flame = at(base, 4)
        assertNull(Village.blockedBuild(flame, Kind.PatrolPost))
        val spot = Village.freeSpot(flame, Kind.PatrolPost)!!
        val built = Actions.build(flame, Kind.PatrolPost, spot.first, spot.second, 0L)!!
        assertEquals(Kind.PatrolPost.levels[0].cost, flame.store - built.store)
        assertEquals("All built", Village.blockedBuild(built, Kind.PatrolPost))
        assertEquals(listOf(0, 0, 0, 2, 3), (1..5).map { Village.maxLevel(at(base, it), Kind.PatrolPost) })
    }

    @Test fun aBruteAndAnArcherAtEveryLevelGrowingStronger() {
        assertEquals(listOf(2, 2, 2), Kind.PatrolPost.levels.map { it.patrol })
        for (level in 1..3) {
            val s = withPost(at(base, 5), level, 8, 8)
            assertEquals(listOf(Troop.Warden, Troop.Archer), Patrol.walkers(s).map { it.troop })
            assertEquals(listOf(UnitKind.Warden, UnitKind.Archer), Patrol.posts(s).map { it.kind })
            assertEquals(listOf(level, level), Patrol.posts(s).map { it.level })
        }
    }

    @Test fun theTroopsAreThePostsOwnAndTheCampsLoseNone() {
        val army = mapOf(Troop.Warden to 3, Troop.Archer to 2)
        val s = withPost(at(base, 4), 1, 8, 8).copy(army = army)
        val posts = Patrol.posts(s)
        assertEquals(listOf(Troop.Warden, Troop.Archer), posts.map { it.troop })
        assertEquals(army, s.army)
        assertEquals(Village.space(at(base, 4)), Village.space(s))
        assertEquals("a patrol post holds no army", 0, Kind.PatrolPost.levels.sumOf { it.space })
        // Research for the camps' brutes and archers does not reach them.
        assertTrue(Patrol.posts(s.copy(troopLevels = mapOf(Troop.Warden to 3, Troop.Archer to 3))).all { it.level == 1 })
    }

    @Test fun theyFightOnTheVillagesSideInTheDefence() {
        val s = withPost(at(base, 4), 1, 8, 8)
        val b = Campaign.defence(s, seed = 5)
        val patrol = b.fighters.filter { it.side == Side.Defend && it.troop != null }
        assertEquals(listOf(UnitKind.Warden, UnitKind.Archer), patrol.map { it.kind })
        assertTrue(patrol.all { it.ours })
        // The archer shoots from range.
        assertTrue(patrol.last().kind.ranged)
        // Without the post the defence has none.
        assertEquals(0, Campaign.defence(at(base, 4), seed = 5).fighters.count { it.side == Side.Defend && it.troop != null })
    }

    @Test fun theArcherShootsFromRange() {
        // Across a few days' defences the archer looses at a raider further off than any blow reaches.
        val s = withPost(at(base, 4), 1, 8, 8)
        var longest = 0f
        for (seed in 1L..6L) {
            val b = Campaign.defence(s, seed = seed)
            val archer = b.fighters.single { it.side == Side.Defend && it.troop == Troop.Archer }
            while (!b.ended && b.time < 60f) {
                b.step()
                val foe = archer.target as? Fighter ?: continue
                if (archer.alive) longest = maxOf(longest, kotlin.math.hypot(foe.x - archer.x, foe.z - archer.z))
            }
        }
        assertTrue("the archer shot from $longest tiles", longest > 2f)
    }

    @Test fun aPostBuiltAtEmberKeepsStandingAndFighting() {
        // #132 opened the post at Ember. One built then stays, fights with both troops and waits for Flame to grow.
        val s = withPost(at(base, 3), 1, 8, 8)
        assertEquals(0, Village.maxLevel(s, Kind.PatrolPost))
        assertEquals(listOf(Troop.Warden, Troop.Archer), Patrol.walkers(s).map { it.troop })
        val b = Campaign.defence(s, seed = 5)
        assertEquals(2, b.fighters.count { it.side == Side.Defend && it.troop != null })
        b.run()
        assertEquals("Upgrade the Hearth first", Village.blockedUpgrade(s, s.buildings.last()))
    }

    @Test fun aLostDefenceTakesNoneOfThem() {
        // A lone level 1 tower against Flame's waves: the Hearth falls.
        val posted = withPost(at(base, 4), 1, 8, 8)
        val s = posted.copy(buildings = posted.buildings + Building(80, Kind.Tower, 1, 20, 20))
        val b = Campaign.defence(s, seed = 9).also { it.run() }
        assertFalse("the test needs a lost defence", b.holding)
        val after = Actions.settleDefence(s, LocalDate.of(2026, 12, 7), b)
        assertEquals(s.buildings, after.buildings)
        assertEquals(s.army, after.army)
        assertEquals(Patrol.posts(s), Patrol.posts(after))
        // A patrol troop that fell is not counted as a raider that fell.
        assertEquals(b.fighters.count { it.side == Side.Attack && !it.alive }, b.result().foesFallen)
    }

    @Test fun anOpenPostIsWalkedRoundOnTheTilesNextToIt() {
        val s = withPost(at(base, 4), 1, 8, 8)
        val post = s.buildings.first { it.kind == Kind.PatrolPost }
        val r = Patrol.route(s, post)
        assertTrue(r.loop)
        assertEquals(12, r.points.size)
        assertEquals(12f, r.length, 1e-3f)
        val ring = Patrol.ring(post).toSet()
        for (t in 0 until 200) for (i in 0 until 2) {
            val p = Patrol.pose(r, i, 2, t * 0.37f)
            assertTrue("$p is on the ring", (floor(p.x).toInt() to floor(p.z).toInt()) in ring)
        }
        // The two keep half a round apart.
        val a = Patrol.pose(r, 0, 2, 3f)
        val b = Patrol.pose(r, 1, 2, 3f)
        assertTrue(kotlin.math.hypot(a.x - b.x, a.z - b.z) > 2.5f)
    }

    @Test fun aPostHemmedInWalksItsLongestFreeStretchThereAndBack() {
        // Wall along the post's left side and a house below it.
        var s = withPost(at(base, 4), 1, 8, 8)
        s = s.copy(walls = (7..10).map { Wall(7, it) }, buildings = s.buildings + Building(91, Kind.House, 1, 8, 11))
        val post = s.buildings.first { it.kind == Kind.PatrolPost }
        val r = Patrol.route(s, post)
        assertFalse(r.loop)
        val blocked = Patrol.ring(post).filter { (x, z) -> !Village.fits(s, 1, x, z, traps = false) }.toSet()
        assertTrue(blocked.isNotEmpty())
        for (t in 0 until 300) for (i in 0 until 3) {
            val p = Patrol.pose(r, i, 3, t * 0.41f)
            assertFalse("$p stands on a blocked tile", (floor(p.x).toInt() to floor(p.z).toInt()) in blocked)
        }
        // A trap does not block the round.
        val trapped = withPost(at(base, 4), 1, 8, 8).copy(traps = listOf(Trap(7, 7, TrapKind.Spike)))
        assertTrue(Patrol.route(trapped, trapped.buildings.first { it.kind == Kind.PatrolPost }).loop)
    }

    @Test fun aPostWithNoFreeTileKeepsItsTroopsAtItsFront() {
        var s = withPost(at(base, 4), 1, 8, 8)
        s = s.copy(walls = Patrol.ring(s.buildings.first { it.kind == Kind.PatrolPost }).map { (x, z) -> Wall(x, z) })
        val r = Patrol.route(s, s.buildings.first { it.kind == Kind.PatrolPost })
        assertEquals(1, r.points.size)
        val p = Patrol.pose(r, 0, 2, 5f)
        assertFalse(p.moving)
        assertTrue(p.x in 8f..10f && p.z in 8f..10f)
    }

    @Test fun aMovedPostShowsNoPatrol() {
        val s = withPost(at(base, 4), 1, 8, 8, id = 90)
        assertEquals(0, Patrol.walkers(s, skip = 90).size)
        assertEquals(2, Patrol.walkers(s).size)
        // A post still being built has no troops yet.
        val site = at(base, 4).copy(sites = listOf(Construction(90, Kind.PatrolPost, 1, 8, 8, 60_000L)))
        assertTrue(Patrol.walkers(site).isEmpty())
    }

    /**
     * How much the post makes the daily defence easier, printed for the report: the playthrough's
     * defended villages at Flame and Blaze (as DefenceBalanceTest picks them), with the post
     * at its best level where the build sheet first puts it. The playthrough itself never builds one.
     */
    @Test fun thePostHelpsTheDefenceALittle() {
        val villages = mutableMapOf<Int, MutableList<GameState>>()
        var s = Playthrough.start()
        var d = LocalDate.of(2026, 1, 1)
        repeat(100) {
            s = Playthrough.day(s, d)
            assertEquals("the plain player never builds a patrol post", 0, Village.count(s, Kind.PatrolPost))
            if (defended(s)) villages.getOrPut(Village.hearth(s)) { mutableListOf() } += s
            d = d.plusDays(1)
        }
        for (level in 4..5) {
            val all = villages[level].orEmpty()
            assertTrue(all.isNotEmpty())
            val v = if (all.size <= 10) all else (0 until 10).map { all[it * (all.size - 1) / 9] }
            val posted = v.map { postAt(it) }
            val without = held(v) { Campaign.defence(it.first, it.second) }
            val building = held(posted) { (p, seed) -> Battle(
                Campaign.villageSites(p), NightWatch.posts(p) + Keeper.posts(p), waves = Campaign.waves(level), seed = seed, field = Village.SIZE,
                ring = Village.openStart(level), toughness = Goals.toughness(p), traps = Traps.armed(p),
                edges = Defence.edges(level, seed), strength = Defence.strength(p.ladder.step),
            ) }
            val with = held(posted) { Campaign.defence(it.first, it.second) }
            println("Hearth $level: held $without% without a patrol post, $building% with the building alone, $with% with its brute and archer at level ${Village.maxLevel(posted[0], Kind.PatrolPost)}")
            assertTrue("Hearth $level: the patrol helps ($without -> $with)", with >= without)
            assertTrue("Hearth $level: raiders pass the building by ($without -> $building)", kotlin.math.abs(building - without) <= 3)
            assertTrue("Hearth $level: a patrol post is not a second air post ($without -> $with)", with - without <= 18)
        }
    }

    private fun defended(s: GameState): Boolean {
        val i = Village.hearth(s) - 1
        return listOf(Kind.Tower, Kind.AirPost, Kind.Mortar).all { k ->
            val have = s.buildings.filter { it.kind == k }
            have.size >= k.counts[i] && have.all { it.level >= k.maxLevel[i] - 1 }
        } && s.walls.size >= Walls.max(s) * 3 / 4
    }

    /** [s] with a patrol post at the best level its Hearth allows, on the spot the build sheet offers first. */
    private fun postAt(s: GameState): GameState {
        val spot = Village.freeSpot(s, Kind.PatrolPost)!!
        return s.copy(buildings = s.buildings + Building(s.nextId, Kind.PatrolPost, Village.maxLevel(s, Kind.PatrolPost), spot.first, spot.second), nextId = s.nextId + 1)
    }

    private val seeds = 24

    private fun held(villages: List<GameState>, battle: (Pair<GameState, Long>) -> Battle): Int {
        val jobs = villages.flatMapIndexed { i, v -> (1..seeds).map { v.copy(ladder = Ladder()) to 7919L * (i * seeds + it) } }
        val won = IntStream.range(0, jobs.size).parallel().filter { battle(jobs[it]).also { b -> b.run() }.holding }.count()
        return (won * 100 / jobs.size).toInt()
    }
}
