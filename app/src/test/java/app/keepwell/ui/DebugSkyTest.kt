package app.keepwell.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import app.keepwell.core.DayPhase
import app.keepwell.core.Village
import app.keepwell.core.Weather
import app.keepwell.ui.kit.KwTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The debug tools behind a long press on the profile badge force a time of day and a weather. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class DebugSkyTest {
    @get:Rule val rule = createComposeRule()

    private class DebugGame : GameUi by FakeGame() {
        override val debug = true
        override var debugSky by mutableStateOf(ForcedSky())
    }

    @Test fun eachTapMovesToTheNextTimeOfDayAndWeather() {
        val vm = DebugGame()
        rule.setContent { KwTheme { Profile(vm, Modifier, onSound = {}) } }
        rule.onNodeWithText(Village.hearthName(Village.hearth(vm.state))).performTouchInput { longClick() }
        rule.onNodeWithText("Time: Clock").performClick()
        assertEquals(DayPhase.Dawn, vm.debugSky.phase)
        rule.onNodeWithText("Time: Dawn").performClick()
        assertEquals(DayPhase.Day, vm.debugSky.phase)
        rule.onNodeWithText("Weather: Sky").performClick()
        rule.onNodeWithText("Weather: Clear").performClick()
        assertEquals(ForcedSky(DayPhase.Day, Weather.Cloudy), vm.debugSky)
    }
}
