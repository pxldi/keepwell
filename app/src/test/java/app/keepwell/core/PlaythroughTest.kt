package app.keepwell.core

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PlaythroughTest {
    /** Saves the state for screenshots of the art: push build/showcase/<name>.json as files/keepwell.json. */
    private fun showcase(name: String, s: GameState) {
        java.io.File("build/showcase").apply { mkdirs() }.resolve("$name.json").writeText(Save.encode(s))
    }

    @Test fun aPlainPlayerWinsTheCampaign() {
        var s = Playthrough.start()
        var d = LocalDate.of(2026, 1, 1)
        val log = mutableListOf<String>()
        var days = 0
        val ageDay = mutableMapOf<Int, Int>()
        while (days < 200 && "varn" !in s.taken) {
            s = Playthrough.day(s, d, log)
            days++
            if (ageDay.putIfAbsent(Village.hearth(s), days) == null) showcase("hearth${Village.hearth(s)}", s)
            d = d.plusDays(1)
        }
        showcase("end", s)
        log.forEach(::println)
        println("hearth levels reached on days $ageDay; Varn taken after $days days; store ${s.store}; army ${s.army}; levels ${s.troopLevels}")
        println("buildings: " + s.buildings.groupBy { it.kind }.map { (k, v) -> "$k x${v.size} L${v.maxOf { it.level }}" })
        assertTrue("varn taken", "varn" in s.taken)
        // Pacing targets from docs/CONTENT.md: Kindling on day 9, Ember on day 19.
        assertTrue("Hearth 2 on day ${ageDay[2]}", ageDay[2]!! in 8..10)
        assertTrue("Hearth 3 on day ${ageDay[3]}", ageDay[3]!! in 17..21)
        assertTrue("Varn and the Blight King fell on day $days", days in 40..55)
    }
}
