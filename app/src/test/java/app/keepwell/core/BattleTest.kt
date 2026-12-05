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

/** The army a player has at each age if they fill their houses. */
val AgeArmy = mapOf(
    1 to (mapOf(Troop.Warden to 6, Troop.Archer to 4) to emptyMap<Troop, Int>()),
    2 to (mapOf(Troop.Warden to 8, Troop.Archer to 6, Troop.Rider to 3) to mapOf(Troop.Warden to 2, Troop.Archer to 2)),
    3 to (mapOf(Troop.Warden to 12, Troop.Archer to 10, Troop.Rider to 6) to mapOf(Troop.Warden to 3, Troop.Archer to 3, Troop.Rider to 2)),
)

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
        val r = attack(Campaign.target("den")!!, Start.village().army)
        assertTrue("den with 4 wardens: $r", r.stars >= 2)
    }

    @Test fun eachTargetFallsToTheArmyOfItsAgeAndHoldsAgainstAFewTroops() {
        for (t in Campaign.TARGETS) {
            val (army, levels) = AgeArmy[t.age]!!
            val win = attack(t, army, levels)
            println("${t.id}: age army ${win.stars} stars, ${(win.destroyed * 100).toInt()}%, spent ${win.spent}, ${win.seconds}s")
            assertTrue("${t.id} with the age ${t.age} army: $win", win.stars >= 2)
            val few = attack(t, mapOf(Troop.Warden to 3))
            println("${t.id}: 3 wardens ${few.stars} stars, ${(few.destroyed * 100).toInt()}%")
            if (t.id != "den") assertTrue("${t.id} with 3 wardens: $few", few.stars == 0)
        }
    }

    @Test fun aDefenceWithTheAgeArmyHolds() {
        for (age in 1..3) {
            var s = Playthrough.villageAt(age)
            s = s.copy(army = AgeArmy[age]!!.first, troopLevels = AgeArmy[age]!!.second)
            val b = Battle(Campaign.villageSites(s), Campaign.villagePosts(s), waves = Campaign.waves(age), seed = 5)
            b.run()
            println("defence age $age: holding ${b.holding} at ${b.time.toInt()}s")
            assertTrue("defence at age $age", b.holding)
        }
    }

    @Test fun anEmptyVillageFallsToRaiders() {
        val s = Playthrough.villageAt(1).copy(army = emptyMap())
        val b = Battle(Campaign.villageSites(s), Campaign.villagePosts(s), waves = Campaign.waves(1), seed = 5)
        b.run()
        assertFalse(b.holding)
    }
}
