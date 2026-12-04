package app.keepwell.core

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PlaythroughTest {
    @Test fun aPlainPlayerFinishesTheGame() {
        var s = Playthrough.start()
        var d = LocalDate.of(2026, 1, 1)
        val log = mutableListOf<String>()
        var days = 0
        val ageDay = mutableMapOf<Int, Int>()
        while (days < 200 && !(s.buildings.any { it.kind == Kind.Wonder } && "varn" in s.taken)) {
            s = Playthrough.day(s, d, log)
            days++
            ageDay.putIfAbsent(Village.age(s), days)
            d = d.plusDays(1)
        }
        log.forEach(::println)
        println("ages reached on days $ageDay; finished after $days days; store ${s.store}; army ${s.army}; levels ${s.troopLevels}")
        println("buildings: " + s.buildings.groupBy { it.kind }.map { (k, v) -> "$k x${v.size} L${v.maxOf { it.level }}" })
        assertTrue("varn taken", "varn" in s.taken)
        assertTrue("wonder built", s.buildings.any { it.kind == Kind.Wonder })
        assertTrue("took $days days", days in 20..120)
    }
}
