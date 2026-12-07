package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/** Roadmap C5: hidden traps, set like walls and re-armed in one tap. */
class TrapsTest {
    private fun village(hearth: Int): GameState {
        val s = Start.village()
        return s.copy(
            buildings = s.buildings.map { if (it.kind == Kind.Hall) it.copy(level = hearth) else it },
            store = Stock(food = 1000, timber = 1000, iron = 100, embers = 100),
        )
    }

    private fun freeTile(s: GameState): Pair<Int, Int> {
        val lo = Village.openStart(Village.hearth(s))
        val hi = Village.openEnd(Village.hearth(s))
        for (z in lo until hi) for (x in lo until hi) if (Traps.fits(s, x, z)) return x to z
        error("no free tile")
    }

    @Test fun eachKindOpensAtItsHearthAndHasALimit() {
        assertNotNull(Traps.blocked(village(1), TrapKind.Spike))
        assertNull(Traps.blocked(village(2), TrapKind.Spike))
        assertNotNull(Traps.blocked(village(2), TrapKind.Fire))
        var s = village(2)
        repeat(Traps.limit(TrapKind.Spike, 2)) { val (x, z) = freeTile(s); s = Traps.place(s, TrapKind.Spike, x, z)!! }
        val (x, z) = freeTile(s)
        assertNull("the limit holds", Traps.place(s, TrapKind.Spike, x, z))
    }

    @Test fun aTrapTakesItsTileFromBuildingsAndWalls() {
        val s0 = village(3)
        val (x, z) = freeTile(s0)
        val s = Traps.place(s0, TrapKind.Spike, x, z)!!
        assertEquals(s0.store - TrapKind.Spike.cost, s.store)
        assertFalse(Traps.fits(s, x, z))
        assertFalse("no wall on a trap", Walls.free(s, x, z))
        assertFalse("no building on a trap", Village.fits(s, 1, x, z))
        assertTrue(Traps.remove(s, x, z).traps.isEmpty())
    }

    @Test fun aTrapMovesForNothingAndStaysAsItWas() {
        val s0 = village(2)
        val (x, z) = freeTile(s0)
        val set = Traps.place(s0, TrapKind.Spike, x, z)!!
        val sprung = set.copy(traps = set.traps.map { it.copy(armed = false) })
        val (tx, tz) = freeTile(sprung)
        val moved = Traps.move(sprung, x, z, tx, tz)!!
        assertEquals(sprung.store, moved.store)
        assertNull(Traps.at(moved, x, z))
        assertEquals(Trap(tx, tz, TrapKind.Spike, armed = false), Traps.at(moved, tx, tz))
        assertEquals("onto its own tile is fine", sprung.traps, Traps.move(sprung, x, z, x, z)!!.traps)
        val hall = moved.buildings.first { it.kind == Kind.Hall }
        assertNull("not onto a building", Traps.move(moved, tx, tz, hall.x, hall.z))
        assertNull("no trap there", Traps.move(moved, x, z, tx, tz))
    }

    @Test fun aRaiderOnASpikePitTakesTheBlowAndThePitIsSprung() {
        val trap = Trap(10, 10, TrapKind.Spike)
        val b = Battle(listOf(Site("hut", 2f, 2f, 1, 100_000, main = true)), emptyList(), waves = listOf(Wave(0f, listOf(UnitKind.Guard))), field = 16, traps = listOf(trap))
        val raider = run { b.step(); b.fighters.first { it.side == Side.Attack } }
        // Put the raider on the trap.
        raider.x = 10.5f; raider.z = 10.5f
        val before = raider.hp
        b.step()
        assertEquals(setOf(0), b.sprung)
        assertTrue(raider.hp <= before - TrapKind.Spike.damage + 1 || !raider.alive)
        val hp = raider.hp
        raider.x = 10.5f; raider.z = 10.5f
        b.step()
        assertTrue("a sprung trap does nothing", raider.hp >= hp - 40)
    }

    @Test fun aFireJarBurnsEveryRaiderRoundIt() {
        val trap = Trap(10, 10, TrapKind.Fire)
        val b = Battle(listOf(Site("hut", 2f, 2f, 1, 100_000, main = true)), emptyList(), waves = listOf(Wave(0f, List(3) { UnitKind.Guard })), field = 16, traps = listOf(trap))
        b.step()
        val raiders = b.fighters.filter { it.side == Side.Attack }
        for ((i, r) in raiders.withIndex()) { r.x = 10.5f + i * 0.4f; r.z = 10.5f }
        val hp = raiders.map { it.hp }
        b.step()
        assertTrue(raiders.zip(hp).all { (r, h) -> r.hp <= h - TrapKind.Fire.damage + 20 })
    }

    @Test fun aDefenceSpringsTrapsAndOneTapRearmsThemAll() {
        // A defence needs a tower ([Defence.blocked]).
        var s = village(3).let { it.copy(buildings = it.buildings + Building(50, Kind.Tower, 1, 6, 6)) }
        repeat(2) { val (x, z) = freeTile(s); s = Traps.place(s, TrapKind.Spike, x, z)!! }
        val after = Actions.settleDefence(s, LocalDate.of(2026, 12, 7), held = true, sprung = setOf(1))
        assertEquals(listOf(true, false), after.traps.map { it.armed })
        assertEquals(TrapKind.Spike.rearm, Traps.rearmCost(after))
        val rearmed = Traps.rearm(after)!!
        assertTrue(rearmed.traps.all { it.armed })
        assertEquals(after.store - TrapKind.Spike.rearm, rearmed.store)
        assertNull("nothing to re-arm", Traps.rearm(rearmed))
    }

    @Test fun theDefenceIsGivenOnlyArmedTraps() {
        var s = village(3)
        repeat(2) { val (x, z) = freeTile(s); s = Traps.place(s, TrapKind.Spike, x, z)!! }
        s = s.copy(traps = s.traps.mapIndexed { i, t -> if (i == 0) t.copy(armed = false) else t })
        assertEquals(listOf(s.traps[1]), Campaign.defence(s, 1).traps)
    }

    @Test fun everyTrapHasItsModels() {
        val dir = File("src/main/assets/models")
        for (k in TrapKind.entries) for (m in listOf(k.model, k.sprungModel)) assertTrue("$m.glb", File(dir, "$m.glb").exists())
    }
}
