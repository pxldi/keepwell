package app.keepwell.core

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.stream.IntStream

/**
 * The daily defence is a tower defence: no troop from the camps fights in it. This runs the plain
 * playthrough, which builds every tower, mortar and air post its Hearth allows and lays walls and
 * traps round the Hearth, and checks how often its village holds at each Hearth level, with and
 * without its walls and traps, and how a village with only a little defence fares.
 */
class DefenceBalanceTest {
    /** Seeds per village; each seed sends the waves in from other sides. */
    private val seeds = 8

    /** Every tower, mortar and air post the Hearth allows, none more than a level below its best, and three quarters of the wall. */
    private fun defended(s: GameState): Boolean {
        val i = Village.hearth(s) - 1
        val kinds = listOf(Kind.Tower, Kind.AirPost, Kind.Mortar)
        return kinds.all { k ->
            val have = s.buildings.filter { it.kind == k }
            have.size >= k.counts[i] && have.all { it.level >= k.maxLevel[i] - 1 }
        } && s.walls.size >= Walls.max(s) * 3 / 4
    }

    /** One tower at level 1, and nothing else that fights. */
    private fun weak(s: GameState) = s.copy(
        walls = emptyList(), traps = emptyList(),
        buildings = s.buildings.filter { it.spec.damage == 0 } + s.buildings.filter { it.kind == Kind.Tower }.take(1).map { it.copy(level = 1) },
    )

    /** Nothing that fights but the Keeper. */
    private fun bare(s: GameState) = s.copy(walls = emptyList(), traps = emptyList(), buildings = s.buildings.filter { it.spec.damage == 0 })

    /**
     * The share of [villages] x [seeds] defences held, in percent. Small seeds in a row start the
     * random numbers alike, so each seed is spread out by the village's place in the list.
     */
    private fun held(villages: List<GameState>): Int {
        val jobs = villages.flatMapIndexed { i, v -> (1..seeds).map { v to 7919L * (i * seeds + it) } }
        val won = IntStream.range(0, jobs.size).parallel().filter { i ->
            val (v, seed) = jobs[i]
            Campaign.defence(v, seed).also { it.run() }.holding
        }.count()
        return (won * 100 / jobs.size).toInt()
    }

    @Test fun aWalledVillageWithItsDefencesMostlyHolds() {
        // The defended villages of each Hearth level, up to ten of them spread over its days.
        val villages = mutableMapOf<Int, MutableList<GameState>>()
        var s = Playthrough.start()
        var d = LocalDate.of(2026, 1, 1)
        repeat(100) {
            s = Playthrough.day(s, d)
            if (defended(s)) villages.getOrPut(Village.hearth(s)) { mutableListOf() } += s
            d = d.plusDays(1)
        }
        val rows = (1..5).map { level ->
            val all = villages[level].orEmpty()
            assertTrue("the playthrough has a defended village at Hearth $level", all.isNotEmpty())
            val v = if (all.size <= 10) all else (0 until 10).map { all[it * (all.size - 1) / 9] }
            val row = Row(
                level, v.size, held(v), held(v.map { it.copy(walls = emptyList()) }), held(v.map { it.copy(traps = emptyList()) }),
                held(v.map(::weak)), held(v.map(::bare)), held(v.map { it.copy(army = Playthrough.fill(it).army) }),
            )
            println(row)
            row
        }
        for (r in rows) {
            // Blaze allows 100 tiles of wall, four rings round the Hearth, so there the walls count
            // for more than at the levels before: a little more held with them, less without.
            val walled = if (r.level < 5) 70..92 else 80..99
            val open = if (r.level < 5) 30..55 else 25..50
            assertTrue("$r: walled", r.walled in walled)
            assertTrue("$r: without walls", r.open in open && r.open <= r.walled - 25)
            // The first Hearth allows one tower, so there the weak village is the open one.
            if (r.level > 1) assertTrue("$r: few defences", r.weak <= 25)
            assertTrue("$r: nothing that fights", r.bare <= 5)
            assertTrue("$r: the camp does not fight", r.full == r.walled)
            assertTrue("$r: traps never hurt", r.untrapped <= r.walled)
        }
        assertTrue("traps help: $rows", rows.sumOf { it.walled - it.untrapped } >= 5)
    }

    private data class Row(val level: Int, val villages: Int, val walled: Int, val open: Int, val untrapped: Int, val weak: Int, val bare: Int, val full: Int)
}
