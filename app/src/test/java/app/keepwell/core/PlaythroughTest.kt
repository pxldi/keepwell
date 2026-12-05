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
        // Pacing targets from docs/CONTENT.md: Kindling on day 9, Ember on day 19.
        assertTrue("Hearth 2 on day ${ageDay[2]}", ageDay[2]!! in 8..10)
        assertTrue("Hearth 3 on day ${ageDay[3]}", ageDay[3]!! in 17..21)
        assertTrue("Varn and the Blight King fell on day $varn", varn in 40..55)
        // The plain player raises the Hearth to Flame after Varn, then takes the marsh within weeks.
        assertTrue("Hearth 4 on day ${ageDay[4]}", ageDay[4]!! in varn + 1..varn + 14)
        assertTrue("the Mire Mother fell on day $days", days in ageDay[4]!! + 14..ageDay[4]!! + 45)
    }
}
