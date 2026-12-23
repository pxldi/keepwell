package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoastTest {
    private fun run(c: Coast, dt: Float): Pair<Float, Float> {
        var far = c.at
        var t = 0f
        while (c.step(dt)) {
            if (c.at > far) far = c.at
            t += dt
            assertTrue("it comes to rest", t < 5f)
        }
        return far to t
    }

    @Test fun aGlideEndsAtTheSamePlaceAtEveryFrameRate() {
        val ends = listOf(1 / 30f, 1 / 60f, 1 / 120f).map { dt -> Coast(0f, 18f, -20f, 20f, 0.01f).also { run(it, dt) }.at }
        for (e in ends) assertEquals(18f / Coast.DRAG, e, 0.02f)
    }

    @Test fun aGlideIntoTheEdgeOvershootsALittleAndComesBack() {
        val c = Coast(8f, 40f, -10f, 10f, 0.01f)
        val (far, t) = run(c, 1 / 60f)
        assertTrue("it runs past the edge, to $far", far > 10.2f)
        assertTrue("but not far, to $far", far < 12f)
        assertEquals(10f, c.at, 0f)
        assertTrue("and is home soon, after $t s", t < 1f)
    }

    @Test fun aCameraLetGoPastItsEdgeReturnsWithoutSwingingOver() {
        val c = Coast(-13f, 0f, -10f, 10f, 0.01f)
        while (c.step(1 / 60f)) assertTrue(c.at <= -10f)
        assertEquals(-10f, c.at, 0f)
    }

    @Test fun aDragPastTheEdgeGivesLessAndLess() {
        assertEquals(5f, Coast.drag(3f, 2f, -10f, 10f, 3f), 1e-4f)
        val one = Coast.drag(10f, 2f, -10f, 10f, 3f)
        val two = Coast.drag(one, 2f, -10f, 10f, 3f)
        assertTrue(one in 10.5f..12f)
        assertTrue(two - one < one - 10f)
        assertTrue(Coast.drag(two, 500f, -10f, 10f, 3f) < 13f)
        // In one pull or in two, and back by the way it came.
        assertEquals(Coast.drag(10f, 4f, -10f, 10f, 3f), two, 1e-3f)
        assertEquals(10f, Coast.drag(two, -4f, -10f, 10f, 3f), 1e-3f)
    }
}
