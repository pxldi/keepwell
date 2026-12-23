package app.keepwell.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import app.keepwell.core.Ground
import app.keepwell.core.IsoView
import app.keepwell.stage.Feed
import app.keepwell.stage.Scene
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The camera under a finger: how it follows, coasts on after a throw, and gives at its edges. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class CameraTouchTest {
    @get:Rule val rule = createComposeRule()
    private val cam = IsoCam(IsoView(targetX = 16f, targetZ = 16f, halfHeight = 10f), 6f, 22f, 6f..26f)
    private var taps = 0

    private fun show() {
        rule.mainClock.autoAdvance = false
        rule.setContent { IsoStage(cam, Scene(), Modifier.fillMaxSize(), onTap = { _, _, _: Ground -> taps++ }) }
        repeat(3) { rule.mainClock.advanceTimeByFrame() }
    }

    private fun touch(block: TouchInjectionScope.() -> Unit) = rule.onRoot().performTouchInput(block)

    /** Drags by [by] in 8 moves 8 ms apart and leaves the finger down. */
    private fun TouchInjectionScope.drag(by: Offset) {
        down(center)
        repeat(8) { moveBy(by / 8f, 8) }
    }

    @Test fun aThrownCameraCoastsOnAndRests() {
        show()
        touch { drag(Offset(0f, 300f)) }
        assertTrue("Godot draws at its full rate under the finger", Feed.touched)
        val held = cam.view
        touch { up() }
        assertFalse(Feed.touched)
        rule.mainClock.advanceTimeBy(100)
        val on = cam.view
        assertTrue("it coasts the way it was dragged", on.targetX < held.targetX - 0.5f && on.targetZ < held.targetZ - 0.5f)
        rule.mainClock.advanceTimeBy(4000)
        val end = cam.view
        assertTrue(end.targetX < on.targetX)
        rule.mainClock.advanceTimeBy(500)
        assertEquals(end, cam.view)
        assertEquals("a drag is no tap", 0, taps)
    }

    @Test fun aFingerThatRestsBeforeItLeavesThrowsNothing() {
        show()
        touch { drag(Offset(0f, 200f)); advanceEventTime(120); up() }
        val held = cam.view
        rule.mainClock.advanceTimeBy(500)
        assertEquals(held.targetX, cam.view.targetX, 0.01f)
    }

    @Test fun aFingerCatchesTheCoast() {
        show()
        touch { drag(Offset(0f, 300f)); up() }
        rule.mainClock.advanceTimeBy(60)
        touch { down(center) }
        rule.mainClock.advanceTimeByFrame()
        val caught = cam.view
        rule.mainClock.advanceTimeBy(300)
        assertEquals(caught, cam.view)
        touch { up() }
    }

    @Test fun theEdgeGivesAndTheCameraComesBack() {
        show()
        touch { down(center); repeat(20) { moveBy(Offset(0f, 200f), 8) }; advanceEventTime(100) }
        assertTrue("pulled past its edge to ${cam.view.targetX}", cam.view.targetX < 5.5f)
        assertTrue("but not far", cam.view.targetX > 3.4f)
        touch { up() }
        rule.mainClock.advanceTimeBy(1500)
        assertEquals(6f, cam.view.targetX, 0f)
        assertEquals(6f, cam.view.targetZ, 0f)
    }

    @Test fun aPinchPastTheWidestViewSpringsBack() {
        show()
        touch {
            down(0, center - Offset(300f, 0f)); down(1, center + Offset(300f, 0f))
            repeat(28) { updatePointerBy(0, Offset(10f, 0f)); updatePointerBy(1, Offset(-10f, 0f)); move(8) }
        }
        assertTrue("stretched to ${cam.view.halfHeight}", cam.view.halfHeight > 22.2f && cam.view.halfHeight < 23.8f)
        touch { up(0); up(1) }
        rule.mainClock.advanceTimeBy(1500)
        assertEquals(22f, cam.view.halfHeight, 0f)
    }
}
