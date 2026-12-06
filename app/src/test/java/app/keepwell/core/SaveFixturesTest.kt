package app.keepwell.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Frozen saves from version 0.5.0 (save version 7), the first version played for real. Every
 * later version must load them with nothing lost. A change to the save format migrates in
 * [Save.decode]; it never edits these files. Where a later version keeps a thing somewhere new
 * (a resource in a new store, a troop in a training queue), widen the check here, not the file.
 */
class SaveFixturesTest {
    private val names = listOf("early", "mid", "late")

    private fun raw(name: String): JsonObject =
        Json.parseToJsonElement(javaClass.getResource("/saves/v7-$name.json")!!.readText()).jsonObject.getValue("state").jsonObject

    private fun load(name: String): GameState = Save.decode(javaClass.getResource("/saves/v7-$name.json")!!.readText())

    private fun JsonObject.list(key: String) = this[key]?.jsonArray ?: emptyList()

    private fun stock(o: JsonObject?, key: String): Map<String, Int> =
        o?.get(key)?.jsonObject?.mapValues { it.value.jsonPrimitive.int } ?: emptyMap()

    @Test fun everyFixtureIsVersion7() {
        for (n in names) {
            val v = Json.parseToJsonElement(javaClass.getResource("/saves/v7-$n.json")!!.readText()).jsonObject.getValue("version").jsonPrimitive.int
            assertEquals(n, 7, v)
        }
    }

    @Test fun habitsKeepTheirHistory() {
        for (n in names) {
            val was = raw(n).list("habits").associate { h ->
                val o = h.jsonObject
                o.getValue("id").jsonPrimitive.content to (o.getValue("name").jsonPrimitive.content to o.list("doneOn").map { it.jsonPrimitive.content }.toSet())
            }
            val now = load(n).habits.associate { it.id to (it.name to it.doneOn.map(Any::toString).toSet()) }
            assertEquals(n, was, now)
        }
    }

    @Test fun noBuildingIsLost() {
        for (n in names) {
            val was = raw(n).list("buildings").associate { b -> b.jsonObject.getValue("id").jsonPrimitive.int to (b.jsonObject["level"]?.jsonPrimitive?.int ?: 1) }
            val now = load(n).buildings.associate { it.id to it.level }
            for ((id, level) in was) {
                assertTrue("$n: building $id is gone", id in now)
                assertTrue("$n: building $id lost levels", now.getValue(id) >= level)
            }
        }
    }

    @Test fun noResourceIsLost() {
        for (n in names) {
            val r = raw(n)
            val was = Res.entries.associateWith { res ->
                val key = res.name.lowercase()
                (stock(r, "store")[key] ?: 0) + (stock(r, "pile")[key] ?: 0)
            }
            val s = load(n)
            for ((res, amount) in was) {
                assertTrue("$n: ${res.label} fell from $amount", s.store[res] + s.pile[res] >= amount)
            }
        }
    }

    @Test fun theArmyAndTheDefenceStay() {
        for (n in names) {
            val r = raw(n)
            val s = load(n)
            val troops = r["army"]?.jsonObject?.values?.sumOf { it.jsonPrimitive.int } ?: 0
            assertEquals("$n: troops", troops, s.army.values.sum())
            assertEquals("$n: walls", r.list("walls").size, s.walls.size)
            assertEquals("$n: traps", r.list("traps").size, s.traps.size)
        }
    }

    @Test fun theCampaignStays() {
        for (n in names) {
            val r = raw(n)
            val s = load(n)
            assertEquals("$n: taken", r.list("taken").map { it.jsonPrimitive.content }.toSet(), s.taken)
            assertEquals("$n: stars", stock(r, "stars"), s.stars)
        }
    }
}
