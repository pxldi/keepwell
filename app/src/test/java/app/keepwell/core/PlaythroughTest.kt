package app.keepwell.core

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PlaythroughTest {
    /** Saves the state for screenshots of the art: push build/showcase/<name>.json as files/keepwell.json. */
    private fun showcase(name: String, s: GameState) {
        java.io.File("build/showcase").apply { mkdirs() }.resolve("$name.json").writeText(Save.encode(s))
    }

    @Test fun somethingMeaningfulHappensEveryDayOrTwo() {
        var s = Playthrough.start()
        var d = LocalDate.of(2026, 1, 1)
        val days = mutableListOf<List<String>>()
        var flame: Int? = null
        while (days.size < 250 && "nest" !in s.taken) {
            val before = s
            s = Playthrough.day(s, d)
            days += Playthrough.events(before, s)
            if (flame == null && Village.hearth(s) >= 4) flame = days.size
            d = d.plusDays(1)
        }
        days.forEachIndexed { i, e -> println("day ${i + 1}: " + if (e.isEmpty()) "-" else e.joinToString(", ")) }
        // The longest run of days with nothing, in each stretch of the game.
        fun gap(from: Int, to: Int): Int {
            var worst = 0
            var run = 0
            for (i in from until minOf(to, days.size)) { if (days[i].isEmpty()) run++ else run = 0; worst = maxOf(worst, run) }
            return worst
        }
        val f = flame ?: days.size
        println("longest quiet stretch: first 2 weeks ${gap(0, 14)}, to Flame ${gap(14, f)}, after Flame ${gap(f, days.size)}")
        assertTrue("first two weeks", gap(0, 14) <= 1)
        assertTrue("up to Flame", gap(14, f) <= 2)
        assertTrue("after Flame", gap(f, days.size) <= 3)
    }

    @Test fun aPlainPlayerWinsTheCampaign() {
        var s = Playthrough.start()
        var d = LocalDate.of(2026, 1, 1)
        val log = mutableListOf<String>()
        var days = 0
        val ageDay = mutableMapOf<Int, Int>()
        val takenDay = mutableMapOf<String, Int>()
        while (days < 250 && "nest" !in s.taken) {
            s = Playthrough.day(s, d, log)
            days++
            for (id in s.taken) takenDay.putIfAbsent(id, days)
            if (ageDay.putIfAbsent(Village.hearth(s), days) == null) showcase("hearth${Village.hearth(s)}", s)
            d = d.plusDays(1)
        }
        showcase("end", s)
        log.forEach(::println)
        println("hearth levels reached on days $ageDay; places taken on days $takenDay; store ${s.store}; army ${s.army}; levels ${s.troopLevels}")
        println("buildings: " + s.buildings.groupBy { it.kind }.map { (k, v) -> "$k x${v.size} L${v.maxOf { it.level }}" })
        assertTrue("the Mire Mother's nest taken", "nest" in s.taken)
        val varn = takenDay["varn"]!!
        // Pacing targets from docs/CONTENT.md: Kindling on day 7, Ember on day 19.
        assertTrue("Hearth 2 on day ${ageDay[2]}", ageDay[2]!! in 6..9)
        assertTrue("Hearth 3 on day ${ageDay[3]}", ageDay[3]!! in 18..21)
        assertTrue("Varn and the Blight King fell on day $varn", varn in 40..52)
        // The plain player raises the Hearth to Flame after Varn; the marsh takes about three weeks, one drop.
        assertTrue("Hearth 4 on day ${ageDay[4]}", ageDay[4]!! in varn + 1..varn + 7)
        assertTrue("the Mire Mother fell on day $days", days in ageDay[4]!! + 17..ageDay[4]!! + 27)
    }
}
