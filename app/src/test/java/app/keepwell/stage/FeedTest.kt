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
}
