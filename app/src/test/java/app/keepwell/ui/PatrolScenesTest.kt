package app.keepwell.ui

import app.keepwell.core.Battle
import app.keepwell.core.Building
import app.keepwell.core.Camps
import app.keepwell.core.Campaign
import app.keepwell.core.GameState
import app.keepwell.core.Kind
import app.keepwell.core.Patrol
import app.keepwell.core.Showcase
import app.keepwell.core.Troop
import app.keepwell.core.Side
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
 * The patrol post as fixtures for godot/dev/shot.tscn: the late showcase village with a post, its
 * brute and archer on their round, and a defence at the moment they meet the raiders. Written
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
        for (stage in listOf(Showcase.Stage.Late)) {
            val s = posted(stage)
            val post = s.buildings.last { it.kind == Kind.PatrolPost }
            val noon = LocalDate.of(2026, 12, 6).atTime(12, 0)
            val village = villageScene(s, now = noon)
            for (t in listOf(14f, 20f)) {
                val walkers = Poses()
                for (a in village.actors.filter { it.i < PATROL_ID_BASE }) {
                    val p = Camps.pose(s, a.i, t)
                    walkers.add(a.i, p.x, 0f, p.z, Math.toDegrees(p.facing.toDouble()).toFloat(), clip = if (p.moving) Poses.WALK else Poses.IDLE, time = a.i * 0.61f)
                }
                posePatrol(Patrol.walkers(s), t, walkers)
                poseVillagers(s, Villagers.of(s, noon, village.actors.count { it.i >= VILLAGER_ID_BASE }), t, walkers)
                write("patrol_${stage.label}_${t.toInt()}.json", village, listOf(post.cx, post.cz, 45f, 35f, 5f, 40f, 0f, 0f, 1f, 1f), walkers)
            }

            // The defence at the first tick on which both troops fight, or else the archer alone, over
            // the first few seeds. A second run reaches that tick again, as a battle plays the same for
            // the same seed.
            fun patrol(b: Battle) = b.fighters.filter { it.side == Side.Defend && it.troop != null }
            fun score(b: Battle): Int {
                val p = patrol(b).filter { it.alive && it.target != null }
                return if (p.any { it.troop == Troop.Archer }) p.size else 0
            }
            var best = 0
            var seed = 3L
            var tick = 0
            for (sd in 1L..8L) {
                val probe = Campaign.defence(s, seed = sd)
                var n = 0
                while (!probe.ended && probe.time < 45f) {
                    probe.step(); n++
                    if (score(probe) > best) { best = score(probe); seed = sd; tick = n }
                }
                if (best == 2) break
            }
            val b = Campaign.defence(s, seed = seed)
            repeat(tick) { if (!b.ended) b.step() }
            val patrol = patrol(b)
            println("$stage defence seed $seed at ${b.time} s: fighting ${patrol.filter { it.alive && it.target != null }.map { it.troop }}")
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
