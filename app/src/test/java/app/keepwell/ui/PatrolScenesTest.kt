package app.keepwell.ui

import app.keepwell.core.Battle
import app.keepwell.core.Building
import app.keepwell.core.Camps
import app.keepwell.core.Campaign
import app.keepwell.core.GameState
import app.keepwell.core.Kind
import app.keepwell.core.Patrol
import app.keepwell.core.Showcase
import app.keepwell.core.Side
import app.keepwell.core.UnitKind
import app.keepwell.core.Village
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
 * The patrol post as fixtures for godot/dev/shot.tscn: the mid and late showcase villages with a
 * post, its brutes on their round, and a defence at the moment the brutes meet the raiders. Written
 * only with -Pkeepwell.showcase=<dir>, as ShowcaseScenesTest's are.
 */
class PatrolScenesTest {
    private val dir: String = System.getProperty("keepwell.showcase").orEmpty()

    @Before fun wanted() = assumeTrue("Set -Pkeepwell.showcase=<dir> to write the patrol fixtures", dir.isNotEmpty())

    private fun posted(stage: Showcase.Stage): GameState {
        val s = Showcase.village(stage, LocalDate.of(2026, 12, 6), 0L)
        val spot = Village.freeSpot(s, Kind.PatrolPost)!!
        return s.copy(buildings = s.buildings + Building(s.nextId, Kind.PatrolPost, Village.maxLevel(s, Kind.PatrolPost), spot.first, spot.second), nextId = s.nextId + 1)
    }

    @Test fun writeFixtures() {
        File(dir).mkdirs()
        for (stage in listOf(Showcase.Stage.Mid, Showcase.Stage.Late)) {
            val s = posted(stage)
            val post = s.buildings.last { it.kind == Kind.PatrolPost }
            val noon = LocalDate.of(2026, 12, 6).atTime(12, 0)
            val village = villageScene(s, now = noon)
            for (t in listOf(4f, 9f)) {
                val walkers = Poses()
                for (a in village.actors.filter { it.i < PATROL_ID_BASE }) {
                    val p = Camps.pose(s, a.i, t)
                    walkers.add(a.i, p.x, 0f, p.z, Math.toDegrees(p.facing.toDouble()).toFloat(), clip = if (p.moving) Poses.WALK else Poses.IDLE, time = a.i * 0.61f)
                }
                posePatrol(Patrol.walkers(s), t, walkers)
                poseVillagers(s, Villagers.of(s, noon, village.actors.count { it.i >= VILLAGER_ID_BASE }), t, walkers)
                write("patrol_${stage.label}_${t.toInt()}.json", village, listOf(post.cx, post.cz, 45f, 35f, 5f, 40f, 0f, 0f, 1f, 1f), walkers)
            }

            // The defence at the first tick on which the most brutes fight, found on a first run and
            // reached again on a second, as the battle plays the same for the same seed.
            fun brutes(b: Battle) = b.fighters.filter { it.side == Side.Defend && it.kind == UnitKind.Warden }
            val probe = Campaign.defence(s, seed = 3)
            var best = 0
            var tick = 0
            var n = 0
            while (!probe.ended && probe.time < 45f) {
                probe.step(); n++
                val fighting = brutes(probe).count { it.alive && it.target != null }
                if (fighting > best) { best = fighting; tick = n }
            }
            val b = Campaign.defence(s, seed = 3)
            repeat(tick + 3) { if (!b.ended) b.step() }
            val brutes = brutes(b)
            println("$stage defence at ${b.time} s: ${brutes.count { it.alive }} of ${brutes.size} brutes standing, ${brutes.count { it.target != null }} fighting")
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
            write("patrol_${stage.label}_defence.json", fight, listOf(post.cx, post.cz, 45f, 35f, 7f, 40f, 0f, 0f, 1f, 1f), fighters)
        }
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
}
