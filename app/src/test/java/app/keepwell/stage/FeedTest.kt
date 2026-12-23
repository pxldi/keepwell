package app.keepwell.stage

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class FeedTest {
    private val owners = ArrayList<Any>()

    @After fun closeAll() {
        owners.forEach { Feed.close(it) }
    }

    /**
     * Godot's side as godot/main.gd reads it: the version, then the scene if the version moved.
     * The two reads are separate calls, so the app may change the feed between them.
     */
    private class Reader {
        var have = -1
        var seen = -1
        var drawn = ""

        fun readVersion() { seen = Feed.version() }

        fun readScene() {
            if (seen != have) {
                drawn = Feed.scene()
                have = seen
            }
        }

        fun frame() { readVersion(); readScene() }
    }

    @Test fun godotEndsOnTheTopLayersLatestScene() {
        repeat(2000) { run ->
            val rnd = Random(run)
            val open = ArrayList<Any>()
            val latest = HashMap<Any, String>()
            val godot = Reader()
            repeat(rnd.nextInt(1, 40)) { step ->
                // Godot may be half way through a frame when the app changes the feed.
                if (rnd.nextBoolean()) godot.readVersion()
                when (rnd.nextInt(4)) {
                    0 -> Any().also { open += it; owners += it; Feed.open(it); latest[it] = "{}" }
                    1 -> if (open.isNotEmpty()) open.removeAt(rnd.nextInt(open.size)).also { Feed.close(it) }
                    else -> if (open.isNotEmpty()) {
                        val o = open[rnd.nextInt(open.size)]
                        val json = "scene $run.$step"
                        Feed.scene(o, json)
                        latest[o] = json
                    }
                }
                godot.readScene()
                if (rnd.nextBoolean()) godot.frame()
            }
            godot.frame()
            godot.frame()
            val want = open.lastOrNull()?.let { latest[it] } ?: "{}"
            assertEquals("run $run", want, godot.drawn)
            open.forEach { Feed.close(it) }
        }
    }

    @Test fun effectsReachGodotOnceAndOnlyFromTheTopLayer() {
        val under = Any().also { owners += it; Feed.open(it) }
        val top = Any().also { owners += it; Feed.open(it) }
        Feed.fx(under, floatArrayOf(Fx.POOF.toFloat(), 1f, 0f, 0f, 0f, 1f))
        Feed.fx(top, floatArrayOf(Fx.HURT.toFloat(), 2f, 0f, 1f, 0f, 1f))
        assertEquals(listOf(Fx.HURT.toFloat(), 2f, 0f, 1f, 0f, 1f), Feed.takeFx().toList())
        assertEquals(0, Feed.takeFx().size)
    }

    /** Godot's side of the pins as godot/marks.gd reads them: the pictures it holds, by pin. */
    private class Labels {
        var have = -1
        val held = HashMap<Int, Pair<Float, ByteArray>>()

        fun frame(): List<Int> {
            val v = Feed.pinsVersion()
            val p = Feed.pins()
            val ids = (0 until p.size / Pin.STRIDE).map { i ->
                val o = i * Pin.STRIDE
                val id = p[o].toInt()
                if (held[id]?.first != p[o + 1]) held[id] = p[o + 1] to Feed.picture(id)
                assertEquals("the picture fits its size", (p[o + 2] * p[o + 3] * 4).toInt(), held.getValue(id).second.size)
                id
            }
            have = v
            return ids
        }
    }

    @Test fun aPinShowsOnceItHasItsPictureAndLeavesWithItsLayer() {
        val village = Any().also { owners += it; Feed.open(it) }
        val godot = Labels()
        Feed.pin(village, 1, Pin(4f, 1f, 5f, dy = -20f))
        assertEquals("nothing to draw yet", emptyList<Int>(), godot.frame())
        Feed.picture(village, 1, 2, 3, ByteArray(24) { 7 })
        assertEquals(listOf(1), godot.frame())
        assertEquals(listOf(4f, 1f, 5f, -1f, 0f, -20f, 1f, 1f), Feed.pins().toList().drop(4))

        // Standing still sends nothing; a step and a new picture do.
        Feed.pin(village, 1, Pin(4f, 1f, 5f, dy = -20f))
        assertEquals(godot.have, Feed.pinsVersion())
        Feed.pin(village, 1, Pin(4f, 1f, 6f, dy = -20f))
        assertEquals(6f, Feed.pins()[6])
        Feed.picture(village, 1, 1, 1, ByteArray(4) { 9 })
        godot.frame()
        assertEquals(9, godot.held.getValue(1).second[0].toInt())

        // A battle over the village hides its labels, and they are back with it.
        val battle = Any().also { owners += it; Feed.open(it) }
        assertEquals(emptyList<Int>(), godot.frame())
        Feed.close(battle)
        assertEquals(listOf(1), godot.frame())
        Feed.unpin(village, 1)
        assertEquals(emptyList<Int>(), godot.frame())
        // A picture that comes after its pin has gone is dropped.
        Feed.picture(village, 1, 1, 1, ByteArray(4))
        assertEquals(emptyList<Int>(), godot.frame())
    }
}
