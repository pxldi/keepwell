package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The Army sheet says once that the camps or the shrine are full, and names what brings room only while something can. */
class RoomNotesTest {
    private fun village(hearth: Int, vararg extra: Building): GameState {
        val s = Start.village()
        return s.copy(
            buildings = s.buildings.map { if (it.kind == Kind.Hall) it.copy(level = hearth) else it } + Building(10, Kind.Barracks, 1, 2, 2) + extra,
            store = Stock(food = 2000, timber = 2000, iron = 100, embers = 300),
        )
    }

    private fun fill(s: GameState): GameState = s.copy(army = mapOf(Troop.Warden to Village.space(s)))

    @Test fun roomLeftSaysNothing() {
        assertNull(Training.roomNote(village(1, Building(20, Kind.Camp, 1, 20, 20))))
    }

    @Test fun aFullCampWithRoomToBuildSaysBuild() {
        val s = fill(village(2, Building(20, Kind.Camp, 1, 20, 20)))
        assertEquals("The camps are full. Build another army camp for more room.", Training.roomNote(s))
        assertEquals("No room in the camps", Training.blocked(s, Troop.Warden))
        assertEquals("before any camp", "The camps are full. Build an army camp for more room.", Training.roomNote(fill(village(1))))
    }

    @Test fun everyCampBuiltSaysUpgrade() {
        val s = fill(village(2, Building(20, Kind.Camp, 1, 20, 20), Building(21, Kind.Camp, 2, 24, 20)))
        assertEquals("The camps are full. Upgrade an army camp for more room.", Training.roomNote(s))
    }

    @Test fun campsAtTheirBestForTheHearthPointToTheNextHearth() {
        val s = fill(village(2, Building(20, Kind.Camp, 2, 20, 20), Building(21, Kind.Camp, 2, 24, 20)))
        assertEquals("The camps are full. More room at Hearth 3 · Ember.", Training.roomNote(s))
    }

    @Test fun campsAtTheirBestAtTheTopHearthGiveNoAdvice() {
        val camps = (0 until 4).map { Building(20 + it, Kind.Camp, 3, 20, 4 * it) }.toTypedArray()
        assertEquals("The camps are full.", Training.roomNote(fill(village(5, *camps))))
    }

    @Test fun aTroopTooBigForWhatIsLeftSaysSoOnItsOwnCard() {
        val s = village(2, Building(20, Kind.Camp, 1, 20, 20)).let { it.copy(buildings = it.buildings.map { b -> if (b.kind == Kind.Barracks) b.copy(level = 2) else b }) }
        val oneLeft = s.copy(army = mapOf(Troop.Warden to Village.space(s) - 1))
        assertEquals("Needs 2 camp places, 1 free", Training.blocked(oneLeft, Troop.Shield))
        assertNull("a warden still fits, so there is no note", Training.roomNote(oneLeft))
    }

    @Test fun aFullShrineAtItsBestGivesNoAdvice() {
        val s = village(5, Building(30, Kind.Shrine, 3, 20, 20)).copy(spells = mapOf(Spell.Rally to Spells.CAPACITY[3]))
        assertEquals("The shrine is full", Spells.blocked(s, Spell.Rally))
        assertEquals("The shrine is full.", Spells.fullNote(s))
        val low = s.copy(buildings = s.buildings.map { if (it.kind == Kind.Shrine) it.copy(level = 2) else it }, spells = mapOf(Spell.Rally to Spells.CAPACITY[2]))
        assertEquals("The shrine is full. Upgrade it to hold more.", Spells.fullNote(low))
        assertNull(Spells.fullNote(low.copy(spells = emptyMap())))
    }

    @Test fun whatHoldsAResourceAddsUpToTheCap() {
        val s = village(3, Building(40, Kind.Granary, 1, 20, 20), Building(41, Kind.Granary, 2, 24, 20))
        val holders = Storage.holders(s, Res.Food)
        assertEquals(Kind.Hall, holders.first().kind)
        assertEquals(2, holders.single { it.kind == Kind.Granary }.count)
        assertEquals(Storage.cap(s).food, holders.sumOf { it.amount })
        for (r in Res.entries) assertEquals(r.label, Storage.cap(s)[r], Storage.holders(s, r).sumOf { it.amount })
    }
}
