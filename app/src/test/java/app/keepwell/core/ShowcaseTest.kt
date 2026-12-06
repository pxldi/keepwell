package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The showcase villages keep every rule a village built by hand would have to keep. */
class ShowcaseTest {
    private val today = LocalDate.of(2026, 12, 6)
    private val now = 1_796_000_000_000L
    private val villages = Showcase.Stage.entries.associateWith { Showcase.village(it, today, now) }

    private fun each(check: (Showcase.Stage, GameState) -> Unit) = villages.forEach { (stage, s) -> check(stage, s) }

    @Test fun eachStandsAtItsHearthLevel() {
        assertEquals(2, Village.hearth(villages.getValue(Showcase.Stage.Early)))
        assertEquals(3, Village.hearth(villages.getValue(Showcase.Stage.Mid)))
        assertEquals(5, Village.hearth(villages.getValue(Showcase.Stage.Late)))
    }

    /** Laid one by one on empty ground, every building, wall and trap passes [Village.fits]. */
    @Test fun everythingFitsWherePlayerCouldPlaceIt() = each { stage, s ->
        var g = s.copy(buildings = emptyList(), walls = emptyList(), traps = emptyList(), sites = emptyList())
        // The Hearth goes first so the open ground is the one its level gives.
        for (b in s.buildings.sortedBy { it.kind != Kind.Hall }) {
            assertTrue("$stage: ${b.kind} at ${b.x},${b.z}", g.buildings.isEmpty() || Village.fits(g, b.kind.size, b.x, b.z))
            g = g.copy(buildings = g.buildings + b)
        }
        assertTrue("$stage: the Hearth is in the open", Village.inOpen(g, 3, s.buildings.first().x, s.buildings.first().z))
        for (w in s.walls) {
            assertTrue("$stage: wall at ${w.x},${w.z}", Walls.free(g, w.x, w.z))
            g = g.copy(walls = g.walls + w)
        }
        for (t in s.traps) {
            assertTrue("$stage: trap at ${t.x},${t.z}", Traps.fits(g, t.x, t.z))
            g = g.copy(traps = g.traps + t)
        }
        for (c in s.sites) {
            val b = s.buildings.firstOrNull { it.id == c.id }
            assertTrue("$stage: a site is an upgrade of a building in place", c.upgrade && b != null && b.x == c.x && b.z == c.z && c.level == b.level + 1)
        }
        assertEquals("$stage: ids are unique", s.buildings.size, s.buildings.map { it.id }.toSet().size)
        assertTrue("$stage: the next id is free", s.buildings.all { it.id < s.nextId })
    }

    @Test fun countsAndLevelsStayWithinTheHearth() = each { stage, s ->
        for (k in Kind.entries) {
            assertTrue("$stage: ${Village.count(s, k)} of $k", Village.count(s, k) <= Village.maxCount(s, k))
            for (b in s.buildings.filter { it.kind == k }) {
                val cap = Goals.goalOf(k)?.let { Goals.cap(s, it) } ?: Village.maxLevel(s, k)
                assertTrue("$stage: $k at level ${b.level}", b.level in 1..cap)
            }
        }
        for (c in s.sites) assertTrue("$stage: site of ${c.kind}", c.level <= Village.maxLevel(s, c.kind))
        assertTrue("$stage: builders for every site", s.sites.size <= Village.builders(s))
        assertTrue("$stage: ${s.walls.size} walls", s.walls.size <= Walls.max(s))
        assertTrue("$stage: wall levels", s.walls.all { it.level in 1..Walls.maxLevel(s) })
        for (k in TrapKind.entries) assertTrue("$stage: $k traps", Traps.count(s, k) <= Traps.limit(k, Village.hearth(s)))
    }

    @Test fun theArmyResearchAndSpellsAreAllowed() = each { stage, s ->
        assertTrue("$stage: army and queues fit the camps", Village.used(s) + Training.queuedSpace(s) <= Village.space(s))
        for ((t, n) in s.army) {
            assertTrue("$stage: $n $t", n > 0 && Village.level(s, t.building) >= t.level || t == Troop.Warden)
        }
        for ((k, q) in s.queues) for (t in q.troops) assertTrue("$stage: $t queued at $k", t.building == k && Village.level(s, k) >= t.level)
        for (r in Res.entries) assertTrue("$stage: $r within its store", s.store[r] <= Storage.cap(s)[r])
        for ((t, level) in s.troopLevels) {
            // Every step up from level 1 had to pass the forge's gate.
            for (from in 1 until level) assertEquals("$stage: $t to ${from + 1}", null, Village.researchGate(s, t, from))
        }
        assertTrue("$stage: spells fit the shrine", Spells.held(s) + Training.queuedSpells(s) <= Spells.capacity(s))
        assertTrue("$stage: spells are open", (s.spells.keys + Training.queue(s, Kind.Shrine).spells).all { Village.level(s, Kind.Shrine) >= it.shrine })
    }

    @Test fun theHistoryIsLongEnoughForTheHearth() = each { stage, s ->
        val hall = s.buildings.first { it.kind == Kind.Hall }
        assertTrue("$stage: ${s.activeDays.size} active days", s.activeDays.size >= hall.kind.levels[hall.level - 1].activeDays)
        assertTrue("$stage: every kept day is an active day", s.habits.all { s.activeDays.containsAll(it.doneOn) })
        assertTrue("$stage: kept today", today in s.activeDays)
        assertTrue("$stage: nothing after today", s.activeDays.all { !it.isAfter(today) })
        assertEquals("$stage: no harder version is due", null, Growth.first(s, today))
        assertEquals("$stage: no hint is due", null, Hints.due(s, today))
        assertEquals("$stage: no chronicle is due", null, Chronicle.due(s, today))
    }

    @Test fun goalBuildingsMatchTheirHabits() = each { stage, s ->
        assertEquals("$stage: every live goal has its building and the right level", s, Goals.settle(s, s))
        for (k in Kind.entries.filter { Goals.goalOf(it) != null }) {
            val b = s.buildings.firstOrNull { it.kind == k } ?: continue
            assertTrue("$stage: $k belongs to a goal with a habit", Goals.goalOf(k) in Goals.live(s))
            assertTrue("$stage: $k", b.level <= Goals.cap(s, Goals.goalOf(k)!!))
        }
    }

    @Test fun theCampaignIsOneThatCouldHaveBeenPlayed() = each { stage, s ->
        for (id in s.taken) {
            val t = Campaign.target(id)!!
            assertTrue("$stage: $id was open", t.after == null || t.after in s.taken)
            assertTrue("$stage: $id has stars", (s.stars[id] ?: 0) > 0)
            assertTrue("$stage: $id at Hearth ${t.age}", t.campaign == 1 || Village.hearth(s) >= t.age)
        }
        for ((id, n) in s.stars) assertTrue("$stage: $id", n in 0..3 && (Campaign.target(id)!!.repeatable || id in s.taken))
        for (id in s.outposts) assertTrue("$stage: outpost $id", id in s.taken && !Campaign.target(id)!!.tribute.isEmpty && Village.hearth(s) >= Outposts.HEARTH)
    }

    @Test fun eachLoadsThroughTheSave() = each { stage, s ->
        assertEquals("$stage", s, Save.decode(Save.encode(s)))
    }

    @Test fun eachSurvivesADefence() = each { stage, s ->
        val b = Campaign.defence(s, seed = 7)
        val r = b.run()
        assertTrue("$stage: the defence ends", b.ended && r.seconds > 0)
        val after = Actions.settleDefence(s, today, b.holding, b.sprung)
        assertTrue("$stage: sprung traps stay put", after.traps.map { it.x to it.z } == s.traps.map { it.x to it.z })
    }

    @Test fun eachSurvivesARaid() = each { stage, s ->
        // The next place of the campaign, or the bog camp once every place is taken.
        val t = Campaign.TARGETS.firstOrNull { Campaign.open(s, it) && !Campaign.taken(s, it) && !it.repeatable } ?: Campaign.target("bogcamp")!!
        val ready = Troop.entries.associateWith { Village.ready(s, it) }.filterValues { it > 0 }
        val b = Battle(
            t.sites, t.posts, ready, s.troopLevels, seed = 11, field = Campaign.FIELD, toughness = Goals.toughness(s),
            keeper = Keeper.fighting(s), spells = s.spells,
        )
        var i = 0
        for ((troop, n) in ready) repeat(n) { b.deploy(troop, -1f, 8f + (i++ % 7 - 3) * 0.8f) }
        s.spells.keys.firstOrNull()?.let { b.cast(it, 8f, 8f) }
        val r = b.run()
        assertTrue("$stage: the raid ends", b.ended)
        val after = Actions.settleRaid(s, t.id, r)
        assertTrue("$stage: troops sent in are spent", Village.used(after) <= Village.used(s))
    }
}
