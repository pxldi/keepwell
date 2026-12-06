package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Deploys the whole army on the west side at once, the plainest attack a player can make. */
fun attack(t: Target, army: Map<Troop, Int>, levels: Map<Troop, Int> = emptyMap(), seed: Long = 7): BattleResult {
    val b = Battle(t.sites, t.posts, army, levels, seed = seed, field = Campaign.FIELD)
    var i = 0
    for ((troop, n) in army) repeat(n) {
        val z = 8f + ((i % 7) - 3) * 0.8f
        check(b.deploy(troop, -1f, z)) { "could not deploy at -1, $z" }
        i++
    }
    return b.run()
}

/** The army a player has at each age if they fill their camps. */
val AgeArmy = mapOf(
    1 to (mapOf(Troop.Warden to 6, Troop.Archer to 4) to emptyMap<Troop, Int>()),
    2 to (mapOf(Troop.Warden to 8, Troop.Archer to 6, Troop.Rider to 3) to mapOf(Troop.Warden to 2, Troop.Archer to 2)),
    3 to (mapOf(Troop.Warden to 12, Troop.Archer to 10, Troop.Rider to 6) to mapOf(Troop.Warden to 3, Troop.Archer to 3, Troop.Rider to 2)),
    4 to (mapOf(Troop.Warden to 16, Troop.Archer to 12, Troop.Rider to 4, Troop.Wisp to 4) to mapOf(Troop.Warden to 4, Troop.Archer to 4, Troop.Rider to 4, Troop.Wisp to 3)),
)

/** Camp space at each Hearth level once its camps are built and upgraded. */
val AgeRoom = mapOf(1 to 10, 2 to 20, 3 to 34, 4 to 44)

/** The army of a full camp that fits [t], at the troop levels of its age. */
fun fit(t: Target) = Campaign.fitArmy(t, AgeRoom[t.age]!!) to AgeArmy[t.age]!!.second

class BattleTest {
    @Test fun theSameSeedAndDeploysPlayTheSame() {
        val t = Campaign.target("mill")!!
        val army = AgeArmy[1]!!.first
        assertEquals(attack(t, army, seed = 3), attack(t, army, seed = 3))
    }

    @Test fun aBattleAlwaysEnds() {
        val t = Campaign.target("varn")!!
        val b = Battle(t.sites, t.posts, mapOf(Troop.Warden to 1))
        b.deploy(Troop.Warden, -1f, -1f)
        var steps = 0
        while (!b.ended) { b.step(); steps++ }
        assertTrue(steps <= (b.limit / Battle.DT).toInt() + 1)
    }

    @Test fun noDeployingOnTopOfBuildings() {
        val t = Campaign.target("den")!!
        val b = Battle(t.sites, t.posts, mapOf(Troop.Warden to 1))
        assertFalse(b.canDeploy(8f, 8f))
        assertTrue(b.canDeploy(-1f, 8f))
        assertFalse(b.deploy(Troop.Archer, -1f, 8f))
    }

    @Test fun theStartingWardensTakeTheDen() {
        val r = attack(Campaign.target("den")!!, mapOf(Troop.Warden to Onboarding.ARMY))
        assertTrue("den with 4 wardens: $r", r.stars >= 2)
    }

    @Test fun eachTargetFallsToTheArmyThatFitsItAndHoldsAgainstAFewTroops() {
        for (t in Campaign.TARGETS) {
            val (army, levels) = fit(t)
            for (seed in 1L..4L) {
                val win = attack(t, army, levels, seed)
                println("${t.id}: fitting army $army ${win.stars} stars, ${(win.destroyed * 100).toInt()}%, ${win.seconds}s")
                assertTrue("${t.id} with $army, seed $seed: $win", win.stars >= 2)
            }
            val few = attack(t, mapOf(Troop.Warden to 3))
            if (t.id != "den") assertTrue("${t.id} with 3 wardens: $few", few.stars == 0)
        }
    }

    @Test fun aFullCampOfTheWrongTroopsCannotTakeVarn() {
        val varn = Campaign.target("varn")!!
        val levels = AgeArmy[3]!!.second
        for (seed in 1L..4L) {
            val brutes = attack(varn, mapOf(Troop.Warden to AgeRoom[3]!!), levels, seed)
            assertTrue("34 brutes bog down in the fog: $brutes", brutes.stars == 0)
            val untrained = attack(varn, fit(varn).first, emptyMap(), seed)
            assertTrue("the fitting army without the forge: $untrained", untrained.stars < 2)
        }
    }

    @Test fun theBlightKingEndsTheFirstCampaign() {
        val varn = Campaign.target("varn")!!
        assertEquals(listOf(UnitKind.BlightKing), varn.posts.map { it.kind }.filter { it.boss })
        assertEquals(varn, Campaign.of(1).last())
        assertEquals(listOf(UnitKind.MireMother), Campaign.of(2).last().posts.map { it.kind }.filter { it.boss })
        assertTrue(varn.advice.isNotEmpty())
        assertEquals("Blight champion", UnitKind.Knight.label)
        assertEquals("blight_champion", Models.unit(UnitKind.Knight))
        assertEquals("blight_king", Models.unit(UnitKind.BlightKing))
    }

    @Test fun troopsInTheKingsFogWalkAndStrikeSlower() {
        val king = Post(UnitKind.BlightKing, 8f, 8f)
        // A building far off keeps the battle going.
        val hut = listOf(Site("hut", 15f, 15f, 2, 9999))
        val far = Battle(hut, listOf(king), mapOf(Troop.Warden to 1), field = Campaign.FIELD)
        val near = Battle(hut, listOf(king), mapOf(Troop.Warden to 1), field = Campaign.FIELD)
        // The king guards 4.5 tiles round his post; a brute 6 tiles off walks in at full speed.
        far.deploy(Troop.Warden, 2f, 8f)
        near.deploy(Troop.Warden, 6f, 8f)
        val a = far.fighters.last()
        val b = near.fighters.last()
        assertFalse(far.fogged(a))
        far.step(); near.step()
        assertTrue(near.fogged(b))
        val (ax, az) = a.x to a.z
        val (bx, bz) = b.x to b.z
        far.step(); near.step()
        val stepFar = kotlin.math.hypot(a.x - ax, a.z - az)
        val stepNear = kotlin.math.hypot(b.x - bx, b.z - bz)
        assertEquals(UnitKind.Warden.speed * Battle.DT, stepFar, 1e-3f)
        assertTrue("in the fog a step is half as long: $stepNear", stepNear <= UnitKind.Warden.speed * Battle.DT / Battle.FOG_SLOW + 1e-3f)
    }

    @Test fun aChampionsBlowHitsThoseStandingClose() {
        val champ = Post(UnitKind.Knight, 8f, 8f)
        val b = Battle(emptyList(), listOf(champ), mapOf(Troop.Warden to 4), field = Campaign.FIELD)
        repeat(4) { b.deploy(Troop.Warden, 8.9f, 8f) }
        while (b.fighters.none { it.troop != null && it.hp < it.maxHp }) b.step()
        val hurt = b.fighters.count { it.troop != null && it.hp < it.maxHp }
        assertEquals("one blow, ${UnitKind.Knight.cleave} brutes hurt", UnitKind.Knight.cleave, hurt)
    }

    @Test fun aSpidersWebSlowsTheTroopItLandsOn() {
        val hut = listOf(Site("hut", 15f, 15f, 2, 9999))
        val b = Battle(hut, listOf(Post(UnitKind.Spider, 8f, 8f)), mapOf(Troop.Warden to 1), field = Campaign.FIELD)
        b.deploy(Troop.Warden, 6.2f, 8f)
        val w = b.fighters.last()
        while (w.webbedUntil == 0f && b.time < 10f) b.step()
        assertTrue("the web landed", w.webbedUntil > b.time)
        assertTrue(b.slowed(w))
        assertEquals(b.time + 0f, w.webbedUntil - UnitKind.Spider.web, 1e-3f)
    }

    @Test fun batsFlyOverWallsAndOnlyRangedTroopsReachThem() {
        // A ring of wall round a hut; bats in the raid fly straight over it.
        val hut = Site("hut", 8f, 8f, 2, 400, main = true)
        val ring = (5..10).flatMap { x -> (5..10).map { x to it } }.filter { (x, z) -> x == 5 || x == 10 || z == 5 || z == 10 }
            .map { (x, z) -> Site("rotwall", x + 0.5f, z + 0.5f, 1, 9999, wall = true) }
        val b = Battle(listOf(hut) + ring, emptyList(), waves = listOf(Wave(0f, listOf(UnitKind.Bats, UnitKind.Bats))), seed = 3, field = Campaign.FIELD)
        b.run()
        assertTrue("the hut fell", !b.holding)
        assertTrue("no wall was broken", b.structures.filter { it.site.wall }.all { it.alive })
        // A clay brute guarding cannot strike a bat; a wicker archer can.
        for ((troop, reached) in listOf(Troop.Warden to false, Troop.Archer to true)) {
            // The hut stands by the post, so the bat always comes within the guard's reach.
            val g = Battle(listOf(Site("hut", 8f, 9f, 2, 9999, main = true)), listOf(Post(troop.unit, 8f, 8f, troop = troop)),
                waves = listOf(Wave(0f, listOf(UnitKind.Bats))), seed = 1, field = Campaign.FIELD)
            repeat(300) { g.step() }
            val bat = g.fighters.first { it.kind == UnitKind.Bats }
            assertEquals("$troop hits the bat", reached, bat.hp < bat.maxHp)
        }
    }

    @Test fun aWispMendsTheTroopsNearItButNoFurtherThanTheirHealth() {
        val b = Battle(listOf(Site("hut", 14f, 14f, 2, 9999, main = true)), emptyList(), mapOf(Troop.Warden to 2, Troop.Wisp to 1), seed = 1)
        b.deploy(Troop.Warden, -1f, 2f)
        b.deploy(Troop.Warden, -1f, 12f)
        b.deploy(Troop.Wisp, -1f, 2.3f)
        val (near, far) = b.fighters.filter { it.kind == UnitKind.Warden }
        near.hp = 50; far.hp = 50
        repeat(30) { b.step() }
        assertTrue("the brute by the wisp mended: ${near.hp}", near.hp > 50)
        assertEquals("the brute far off not", 50, far.hp)
        repeat(300) { b.step() }
        assertTrue("never past full health", b.fighters.all { it.hp <= it.maxHp })
    }

    @Test fun wispsAloneTakeNothing() {
        val t = Campaign.target("reeds")!!
        val r = attack(t, mapOf(Troop.Wisp to 20), mapOf(), 1)
        assertEquals(0, r.stars)
        assertTrue("it ends when only wisps are left, ${r.seconds}s", r.seconds < 90)
    }

    @Test fun theMireMotherCallsACappedBroodTheSameWayEachTime() {
        val t = Campaign.target("nest")!!
        fun run(): Pair<Int, Int> {
            // Nobody is sent, so the battle runs its full time and she calls her brood all the way.
            val b = Battle(t.sites, t.posts, mapOf(Troop.Warden to 1), seed = 5, field = Campaign.FIELD)
            var steps = 0
            while (!b.ended) { b.step(); steps++ }
            return b.fighters.count { it.kind == UnitKind.Spiderling } to steps
        }
        val (brood, steps) = run()
        assertEquals("she stops at the cap", Battle.BROOD_MAX, brood)
        assertTrue("it still ends in time", steps <= (90f / Battle.DT).toInt() + 1)
        assertEquals(brood to steps, run())
    }

    @Test fun scoutsSayWhoIsComing() {
        assertEquals(listOf(UnitKind.Wolf to 4, UnitKind.Bandit to 2), Campaign.scout(Campaign.waves(1)))
        assertEquals("Scouts see 4 fog wolves and 2 rot imps in 3 waves.", Campaign.scoutLine(Campaign.waves(1)))
        assertEquals("Scouts see 4 fog wolves and 2 rot imps in 3 waves from two sides.", Campaign.scoutLine(Campaign.waves(1), 2))
        assertTrue(Campaign.scoutLine(Campaign.waves(4)).contains("bat swarms"))
    }

    @Test fun theNestWantsTroopsResearchedAtFlame() {
        // The marsh's last place is the reason to research level 4: at level 3 the Flame army falls short.
        val t = Campaign.target("nest")!!
        val (army, _) = fit(t)
        val three = Troop.entries.associateWith { 3 }
        val r = (1L..4L).map { attack(t, army, three, it) }
        assertTrue("at level 3: ${r.map { it.stars }}", r.count { it.stars >= 2 } <= 1)
    }

    @Test fun raidsGrowWithTheHearth() {
        fun strength(level: Int) = Campaign.waves(level).sumOf { w -> w.units.sumOf { it.hp * w.level } }
        for (level in 2..Campaign.WAVES.size) assertTrue("level $level", strength(level) > strength(level - 1))
        assertEquals("a level past the table fights the last one", Campaign.WAVES.last(), Campaign.waves(Campaign.WAVES.size + 3))
    }

    /** The playthrough's village a few days into each Hearth level. */
    private fun villageIn(level: Int): GameState {
        var s = Playthrough.start()
        var d = java.time.LocalDate.of(2026, 1, 1)
        repeat(mapOf(1 to 5, 2 to 13, 3 to 24, 4 to 58)[level]!!) { s = Playthrough.day(s, d); d = d.plusDays(1) }
        check(Village.hearth(s) == level)
        return s
    }

    @Test fun theCampStaysOutOfADefenceAndAVillageWithoutDefencesFalls() {
        for (level in 1..4) {
            val s = villageIn(level)
            val (army, levels) = AgeArmy[level]!!
            fun held(v: GameState) = (1L..8L).count { seed -> Campaign.defence(v, seed).also { it.run() }.holding }
            val armed = s.copy(army = army, troopLevels = levels)
            val empty = s.copy(army = emptyMap())
            assertEquals("Hearth $level: the same defenders", Campaign.defence(empty, 1).fighters.size, Campaign.defence(armed, 1).fighters.size)
            assertEquals("Hearth $level: the same result", held(empty), held(armed))
            val bare = s.copy(walls = emptyList(), traps = emptyList(), buildings = s.buildings.filter { it.spec.damage == 0 })
            println("defence at Hearth $level: the playthrough village holds ${held(s)} of 8, without towers, walls and traps ${held(bare)} of 8")
            assertEquals("Hearth $level with no defences", 0, held(bare))
        }
    }
}
