package app.keepwell.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.IntSize
import app.keepwell.core.Ground
import app.keepwell.ui.kit.KwTheme
import app.keepwell.ui.kit.NoticeMs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class VillagerNameTest {
    @get:Rule val rule = createComposeRule()

    @Test fun theHabitsNameShowsOverItsVillagerAndGoesByItself() {
        var shown by mutableStateOf(true)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            KwTheme {
                Box(Modifier.fillMaxSize()) {
                    if (shown) VillagerName(IsoCam(app.keepwell.core.IsoView(targetX = 16f, targetZ = 16f, halfHeight = 11f), 6f, 22f, 0f..32f), IntSize(1080, 2340), "Read 20 pages", { 16f }, { 16f }, mutableFloatStateOf(0f)) { shown = false }
                }
            }
        }
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithText("Read 20 pages").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(NoticeMs + 100)
        rule.waitForIdle()
        assertEquals(false, shown)
    }

    @Test fun aTapClosesIt() {
        var shown by mutableStateOf(true)
        rule.setContent {
            KwTheme {
                Box(Modifier.fillMaxSize()) {
                    if (shown) VillagerName(IsoCam(app.keepwell.core.IsoView(targetX = 16f, targetZ = 16f, halfHeight = 11f), 6f, 22f, 0f..32f), IntSize(1080, 2340), "Stretch", { 16f }, { 16f }, mutableFloatStateOf(0f)) { shown = false }
                }
            }
        }
        rule.onNodeWithText("Stretch").performClick()
        assertEquals(false, shown)
    }

    @Test fun aTapFindsTheVillagerItLandsOnAndMissesTheGrass() {
        val spots = floatArrayOf(10f, 10f, 14f, 12f)
        // The ground under a villager's feet, and the ground behind its head, where the ray passes it higher up.
        assertEquals(0, pickVillager(spots, 2, Ground(10f, 10f)))
        assertEquals(1, pickVillager(spots, 2, Ground(13.5f, 11.5f)))
        assertNull(pickVillager(spots, 2, Ground(12f, 14f)))
        assertNull(pickVillager(spots, 1, Ground(14f, 12f)))
    }
}
