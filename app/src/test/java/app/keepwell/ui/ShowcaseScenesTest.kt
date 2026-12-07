package app.keepwell.ui

import app.keepwell.core.Cairns
import app.keepwell.core.Camps
import app.keepwell.core.Habit
import app.keepwell.core.HabitKind
import app.keepwell.core.Urges
import app.keepwell.core.Campaign
import app.keepwell.core.Patrol
import app.keepwell.core.Showcase
import app.keepwell.core.Villagers
import app.keepwell.stage.Poses
import app.keepwell.stage.Scene
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * The showcase villages as fixtures for godot/dev/shot.tscn: the village with the camera the app
 * opens on, the whole village for a 16:9 frame, and a defence a few seconds in. They are not
 * goldens: they are written only with -Pkeepwell.showcase=<dir>, into that folder.
 */
class ShowcaseScenesTest {
    private val dir: String = System.getProperty("keepwell.showcase").orEmpty()

    @Before fun wanted() = assumeTrue("Set -Pkeepwell.showcase=<dir> to write the showcase fixtures", dir.isNotEmpty())

    @Test fun writeFixtures() {
        File(dir).mkdirs()
        for (stage in Showcase.Stage.entries) {
            val s = Showcase.village(stage, LocalDate.of(2026, 12, 6), 0L)
            // At noon, so the light and the lamps do not depend on when the fixtures are written.
            val noon = LocalDate.of(2026, 12, 6).atTime(12, 0)
            val village = villageScene(s, now = noon)
            val walkers = Poses()
            for (a in village.actors.filter { it.i < PATROL_ID_BASE }) {
                val p = Camps.pose(s, a.i, 4f)
                walkers.add(a.i, p.x, 0f, p.z, Math.toDegrees(p.facing.toDouble()).toFloat(), clip = if (p.moving) Poses.WALK else Poses.IDLE, time = a.i * 0.61f)
            }
            posePatrol(Patrol.walkers(s), 4f, walkers)
            poseVillagers(s, Villagers.of(s, noon, village.actors.count { it.i >= VILLAGER_ID_BASE }), 4f, walkers)
            write("${stage.label}.json", village, VillageCam, walkers)
            write("${stage.label}_wide.json", village, WideCam, walkers)

            val b = Campaign.defence(s, seed = 3)
            repeat(DEFENCE_TICKS) { if (!b.ended) b.step() }
            val razed = b.structures.filter { !it.alive }.associate { it.id to true }
            val fight = battleScene(b, razed, b.sprung.associateWith { true }, b.fighters.size, defence = true, ground = null)
            val fighters = Poses()
            for (f in b.fighters) {
                val yaw = Math.toDegrees(f.facing.toDouble()).toFloat()
                when {
                    !f.alive -> fighters.add(f.id, f.x, 0f, f.z, yaw, visible = false)
                    f.moving -> fighters.add(f.id, f.x, 0f, f.z, yaw, clip = Poses.WALK, time = f.id * 0.37f)
                    f.target != null -> fighters.add(f.id, f.x, 0f, f.z, yaw, clip = Poses.ATTACK, time = 0.5f)
                    else -> fighters.add(f.id, f.x, 0f, f.z, yaw, clip = Poses.IDLE, time = f.id * 0.61f)
                }
            }
            write("${stage.label}_defence.json", fight, DefenceCam, fighters)
        }
    }

    /** The cairns of quit habits at each stage, from no kept day to 90, close up and at noon. */
    @Test fun writeCairns() {
        File(dir).mkdirs()
        val today = LocalDate.of(2026, 12, 6)
        val base = Showcase.village(Showcase.Stage.Mid, today, 0L)
        val quits = listOf(0, 1, 3, 7, 14, 30, 90).mapIndexed { i, n ->
            Habit(
                "quit$i", "Quit $i", kind = HabitKind.Quit,
                doneOn = (0 until n).map { today.minusDays(it.toLong()) }.toSet(),
                urges = Urges(today, i % 4),
            )
        }
        val s = Cairns.settle(base.copy(habits = base.habits + quits))
        val noon = today.atTime(12, 0)
        val village = villageScene(s, now = noon)
        val poses = Poses()
        poseVillagers(s, Villagers.of(s, noon, village.actors.count { it.i >= VILLAGER_ID_BASE }), 4f, poses)
        val cx = s.cairns.map { it.cx }.average().toFloat()
        val cz = s.cairns.map { it.cz }.average().toFloat()
        write("cairns.json", village, listOf(cx, cz, 45f, 35f, 6f, 40f, 0f, 0f, 1f, 1f), poses)
    }

    private fun write(name: String, scene: Scene, camera: List<Float>, poses: Poses) {
        val o = Json.parseToJsonElement(scene.json()).jsonObject
        val out = JsonObject(
            o + mapOf(
                "camera" to JsonArray(camera.map { JsonPrimitive(it) }),
                "poses" to JsonArray(poses.toArray().map { JsonPrimitive(it) }),
            ),
        )
        File(dir, name).writeText(out.toString())
    }

    private companion object {
        /** VillageScreen's camera: centre, yaw, pitch, half height, distance and the full window. */
        val VillageCam = listOf(18.5f, 18.5f, 45f, 35f, 12f, 40f, 0f, 0f, 1f, 1f)
        /** The whole open ground, for a landscape frame of 16 by 9. */
        val WideCam = listOf(16f, 16f, 45f, 35f, 10.5f, 40f, 0f, 0f, 1f, 1f)
        /** BattleScreen's camera in a defence. */
        val DefenceCam = listOf(16f, 16f, 45f, 35f, 15f, 40f, 0f, 0f, 1f, 1f)
        const val DEFENCE_TICKS = 140
    }
}
