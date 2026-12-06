package app.keepwell.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeeperTest {
    private val day = LocalDate.of(2026, 12, 7)

    private fun village(hearth: Int = 2): GameState {
        val s = Start.village()
        return s.copy(
            buildings = s.buildings.map { if (it.kind == Kind.Hall) it.copy(level = hearth) else it },
            habits = listOf(Habit("read", "Read"), Habit("walk", "Walk"), Habit("gym", "Gym", schedule = Schedule.TimesPerWeek(3))),
        )
    }

    @Test fun aSteadyDayKeepsEveryDailyHabitAndCountsOnce() {
        var s = Actions.checkHabit(village(), "read", day)
        assertEquals("one daily habit left: not steady yet", 0, s.steady.days)
        s = Actions.checkHabit(s, "walk", day)
        assertEquals(1, s.steady.days)
        // The weekly habit kept the same day does not count the day twice.
        s = Actions.checkHabit(s, "gym", day)
        assertEquals(1, s.steady.days)
    }

    @Test fun sevenSteadyDaysRaiseALevelAndMissesTakeNothing() {
        var s = village()
        for (i in 0 until 7) {
            val d = day.plusDays(i.toLong() * 2) // Every other day: the misses between change nothing.
            s = Actions.checkHabit(Actions.checkHabit(s, "read", d), "walk", d)
        }
        assertEquals(7, s.steady.days)
        assertEquals(2, Keeper.level(s))
        assertEquals(7, Keeper.toNext(s))
    }

    @Test fun heSleepsUntilKindling() {
        assertEquals(0, Keeper.fighting(village(hearth = 1)))
        assertEquals(1, Keeper.fighting(village(hearth = 2)))
        assertTrue(Keeper.posts(village(hearth = 1)).isEmpty())
        assertEquals(UnitKind.Keeper, Keeper.posts(village(hearth = 2)).single().kind)
    }

    @Test fun heJoinsTheAttackWithTheFirstTroopAndIsNotSpent() {
        val t = Campaign.TARGETS.first()
        val b = Battle(t.sites, t.posts, mapOf(Troop.Warden to 2), emptyMap(), seed = 3, field = Campaign.FIELD, keeper = 3)
        assertTrue(b.deploy(Troop.Warden, -1f, -1f))
        assertEquals(1, b.fighters.count { it.kind == UnitKind.Keeper })
        assertTrue(b.deploy(Troop.Warden, -1f, 0f))
        assertEquals("only one Keeper", 1, b.fighters.count { it.kind == UnitKind.Keeper })
        val r = b.run()
        assertEquals(mapOf(Troop.Warden to 2), r.spent)
        // His level makes him stronger than at level 1.
        val k = b.fighters.first { it.kind == UnitKind.Keeper }
        assertEquals((UnitKind.Keeper.hp * Keeper.mult(3)).toInt(), k.maxHp)
    }

    @Test fun hisRallyHealsTheTroopsRoundHim() {
        // One far, harmless hut keeps the battle going while the two walk to it.
        val hut = Site("hut", 15f, 15f, 1, 100_000)
        val b = Battle(listOf(hut), emptyList(), mapOf(Troop.Warden to 1), emptyMap(), seed = 1, field = Campaign.FIELD, keeper = 1)
        b.deploy(Troop.Warden, 0f, 0f)
        val w = b.fighters.first { it.troop == Troop.Warden }
        w.hp = w.maxHp / 2
        // The rally beat comes at 8 seconds; nothing on the field fights back.
        repeat((Battle.RALLY_EVERY / Battle.DT).toInt() + 1) { b.step() }
        assertTrue(w.hp > w.maxHp / 2)
    }

    @Test fun spellsAreBrewedAtTheShrineCastOnceAndSpent() {
        var s = village(hearth = 3).let { it.copy(store = it.store + Stock(embers = 200)) }
        val embers = s.store.embers
        assertNotNull(Spells.blocked(s, Spell.Rally))
        s = s.copy(buildings = s.buildings + Building(50, Kind.Shrine, 1, 4, 4))
        assertNull(Spells.blocked(s, Spell.Rally))
        assertEquals("the burst needs a level 2 shrine", "Needs ember shrine level 2", Spells.blocked(s, Spell.Burst))
        s = s.copy(buildings = s.buildings.map { if (it.kind == Kind.Shrine) it.copy(level = 2) else it })
        s = Spells.brew(Spells.brew(Spells.brew(s, Spell.Rally, 0L)!!, Spell.Burst, 0L)!!, Spell.Rally, 0L)!!
        assertEquals("level 2 holds three, brewing or not", "The shrine is full", Spells.blocked(s, Spell.Rally))
        assertEquals("the hearth must rise before the shrine can", "The shrine is full. It holds more from Hearth 4 · Flame.", Spells.fullNote(s))
        assertTrue("they brew first", s.spells.isEmpty())
        s = Actions.advance(s, (2 * Spell.Rally.seconds + Spell.Burst.seconds) * 1000L)
        assertEquals(mapOf(Spell.Rally to 2, Spell.Burst to 1), s.spells)
        assertEquals(embers - 2 * Spell.Rally.cost - Spell.Burst.cost, s.store.embers)
        assertNotNull("fog lift opens at Flame", Spells.blocked(s.copy(spells = emptyMap()), Spell.Lift))

        val t = Campaign.TARGETS.first()
        val b = Battle(t.sites, t.posts, mapOf(Troop.Warden to 3), emptyMap(), seed = 2, field = Campaign.FIELD, spells = s.spells)
        val main = b.structures.first { it.site.main }
        val hp = main.hp
        assertTrue(b.cast(Spell.Burst, main.x, main.z))
        assertTrue(main.hp < hp)
        assertFalse("only one burst was brewed", b.cast(Spell.Burst, main.x, main.z))
        b.deploy(Troop.Warden, -1f, -1f)
        val r = b.run()
        assertEquals(mapOf(Spell.Burst to 1), r.cast)
        val after = Actions.settleRaid(s, t.id, r)
        assertEquals(mapOf(Spell.Rally to 2), after.spells)
    }

    @Test fun aFogLiftClearsWebs() {
        val b = Battle(emptyList(), emptyList(), mapOf(Troop.Warden to 1), emptyMap(), seed = 1, field = Campaign.FIELD, spells = mapOf(Spell.Lift to 1))
        b.deploy(Troop.Warden, 5f, 5f)
        val w = b.fighters.first { it.troop == Troop.Warden }
        w.webbedUntil = 5f
        assertTrue(b.slowed(w))
        b.cast(Spell.Lift, 5f, 5f)
        assertFalse(b.slowed(w))
    }

    @Test fun theNewFieldsSurviveASave() {
        val s = village().copy(steady = Steady(9, day), spells = mapOf(Spell.Rally to 2), keeperGear = 2)
        val back = Save.decode(Save.encode(s))
        assertEquals(s.steady, back.steady)
        assertEquals(s.spells, back.spells)
        assertEquals(2, back.keeperGear)
    }

    @Test fun temperGatesCheckKindlingForgeHearthCapAndIron() {
        assertEquals("The Keeper joins at Kindling", Keeper.blockedTemper(village(hearth = 1)))
        assertEquals("Build a forge first", Keeper.blockedTemper(village(hearth = 2)))

        val withForge = village(hearth = 2).let { it.copy(buildings = it.buildings + Building(50, Kind.Forge, 1, 4, 4)) }
        assertEquals("Needs 25 more iron", Keeper.blockedTemper(withForge))
        assertEquals("Needs 10 more iron", Keeper.blockedTemper(withForge.copy(store = withForge.store + Stock(iron = 15))))

        val ready = withForge.copy(store = withForge.store + Stock(iron = 30))
        assertNull(Keeper.blockedTemper(ready))

        // Hearth 2 caps gear at rank 1.
        val tempered = Keeper.temper(ready)!!
        assertEquals(1, tempered.keeperGear)
        assertEquals(5, tempered.store.iron)
        assertEquals("Raise the Hearth first", Keeper.blockedTemper(tempered.copy(store = tempered.store + Stock(iron = 50))))
        assertNull(Keeper.temper(tempered.copy(store = tempered.store + Stock(iron = 50))))

        // Highest rank reached.
        val maxed = withForge.copy(keeperGear = Keeper.GEAR_COSTS.size)
        assertNull(Keeper.nextGearCost(maxed))
        assertEquals("Keeper gear is at its highest rank", Keeper.blockedTemper(maxed))
    }

    @Test fun temperedGearBoostsKeeperHpAndDamageInAttackAndDefence() {
        val t = Campaign.TARGETS.first()
        val baseAttack = Battle(t.sites, t.posts, mapOf(Troop.Warden to 1), emptyMap(), seed = 3, field = Campaign.FIELD, keeper = 3, keeperGear = 0)
        baseAttack.deploy(Troop.Warden, -1f, -1f)
        val baseKeeper = baseAttack.fighters.first { it.kind == UnitKind.Keeper }

        val gearedAttack = Battle(t.sites, t.posts, mapOf(Troop.Warden to 1), emptyMap(), seed = 3, field = Campaign.FIELD, keeper = 3, keeperGear = 2)
        gearedAttack.deploy(Troop.Warden, -1f, -1f)
        val gearedKeeper = gearedAttack.fighters.first { it.kind == UnitKind.Keeper }

        assertEquals((UnitKind.Keeper.hp * Keeper.mult(3, 2)).toInt(), gearedKeeper.maxHp)
        assertEquals((UnitKind.Keeper.damage * Keeper.mult(3, 2)).toInt(), gearedKeeper.damage)
        assertTrue(gearedKeeper.maxHp > baseKeeper.maxHp)
        assertTrue(gearedKeeper.damage > baseKeeper.damage)

        // Defence posts also carry the iron gear boost.
        val s = village(hearth = 4).copy(keeperGear = 2)
        val defence = Battle(emptyList(), Keeper.posts(s), seed = 1, field = Village.SIZE)
        val defender = defence.fighters.single { it.kind == UnitKind.Keeper }
        assertEquals((UnitKind.Keeper.hp * Keeper.mult(1, 2)).toInt(), defender.maxHp)
        assertEquals((UnitKind.Keeper.damage * Keeper.mult(1, 2)).toInt(), defender.damage)
    }

    @Test fun saveDecodeDefaultsOmittedKeeperGearToZero() {
        val encoded = Save.encode(village()).replace("\"keeperGear\":0,", "").replace(",\"keeperGear\":0", "")
        assertFalse(encoded.contains("keeperGear"))
        val decoded = Save.decode(encoded)
        assertEquals(0, decoded.keeperGear)
    }
}
