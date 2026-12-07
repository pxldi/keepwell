package app.keepwell.core

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.stream.IntStream

/**
 * The daily defence is a tower defence: no troop from the camps fights in it. This runs the plain
 * playthrough, which builds every tower, mortar and air post its Hearth allows and lays walls and
 * traps round the Hearth, and checks how often its village holds at each Hearth level at the foot
 * of the ladder. Raiders come from two or three sides and bring fliers, sappers and hurlers, so the
 * mixed defence holds most days and a village that leans on its walls alone does not. At the first
 * Hearth the tour's one tower has to hold by itself (EarlyEconomyTest), so a walled village there holds almost always.
 */
class DefenceBalanceTest {
    /** Seeds per village; each seed sends the waves in from other sides. */
    private val seeds = 24

    /** Every tower, mortar and air post the Hearth allows, none more than a level below its best, and three quarters of the wall. */
    private fun defended(s: GameState): Boolean {
        val i = Village.hearth(s) - 1
        val kinds = listOf(Kind.Tower, Kind.AirPost, Kind.Mortar)
        return kinds.all { k ->
            val have = s.buildings.filter { it.kind == k }
            have.size >= k.counts[i] && have.all { it.level >= k.maxLevel[i] - 1 }
        } && s.walls.size >= Walls.max(s) * 3 / 4
    }

    /** Towers and the wall rings only: no air post, no mortar and no traps, the village the old bot defended with. */
    private fun wallsOnly(s: GameState) = s.copy(traps = emptyList(), buildings = s.buildings.filter { it.kind != Kind.AirPost && it.kind != Kind.Mortar })

    private fun without(s: GameState, k: Kind) = s.copy(buildings = s.buildings.filter { it.kind != k })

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
        val jobs = villages.flatMapIndexed { i, v -> (1..seeds).map { v.copy(ladder = Ladder()) to 7919L * (i * seeds + it) } }
        val won = IntStream.range(0, jobs.size).parallel().filter { i ->
            val (v, seed) = jobs[i]
            Campaign.defence(v, seed).also { it.run() }.holding
        }.count()
        return (won * 100 / jobs.size).toInt()
    }

    @Test fun aMixedDefenceHoldsAndNoOneKindOfDefenceDoesAlone() {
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
                level, v.size, mixed = held(v), wallsOnly = held(v.map(::wallsOnly)), noAir = held(v.map { without(it, Kind.AirPost) }),
                noTraps = held(v.map { it.copy(traps = emptyList()) }), noMortar = held(v.map { without(it, Kind.Mortar) }),
                weak = held(v.map(::weak)), bare = held(v.map(::bare)), full = held(v.map { it.copy(army = Playthrough.fill(it).army) }),
            )
            println(row)
            row
        }
        for (r in rows) {
            // The first Hearth allows one tower and no air post, mortar or trap, and its waves are sized for
            // the tour's tower alone, so the rows that weigh one kind of defence against another start at Kindling.
            if (r.level == 1) {
                assertTrue("$r: one tower without walls holds most days", r.weak >= 75)
                assertTrue("$r: walls only help", r.mixed >= r.weak)
            } else {
                assertTrue("$r: a mixed defence holds about seven days in ten", r.mixed in 60..85)
                // At Blaze the hurlers and the mortar weigh so much that walls and towers alone hold even less.
                val walls = if (r.level < 5) 12..52 else 0..45
                assertTrue("$r: walls and towers alone hold about three days in ten", r.wallsOnly in walls && r.wallsOnly <= r.mixed - 20)
                assertTrue("$r: without air posts the bat swarms win most days", r.noAir < 58 && r.noAir <= r.mixed - 15)
                assertTrue("$r: few defences", r.weak <= 25)
            }
            if (r.level == 5) assertTrue("$r: hurlers need the mortar", r.noMortar <= r.mixed - 10)
            assertTrue("$r: nothing that fights", r.bare <= 5)
            assertTrue("$r: the camp does not fight", r.full == r.mixed)
            assertTrue("$r: traps never hurt", r.noTraps <= r.mixed)
        }
        assertTrue("traps help against the sappers: $rows", rows.filter { it.level >= 3 }.sumOf { it.mixed - it.noTraps } >= 5)
    }

    private data class Row(
        val level: Int, val villages: Int, val mixed: Int, val wallsOnly: Int, val noAir: Int, val noTraps: Int, val noMortar: Int,
        val weak: Int, val bare: Int, val full: Int,
    )
}
