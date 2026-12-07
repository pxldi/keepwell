package app.keepwell.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.keepwell.core.Actions
import app.keepwell.core.Goal
import app.keepwell.core.Goals
import app.keepwell.core.Habit
import app.keepwell.core.Start
import app.keepwell.ui.kit.KwTheme
import app.keepwell.ui.kit.stillMotion
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Each goal building's sheet says plainly which part of the game it owns. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class GoalSheetTest {
    @get:Rule val rule = createComposeRule()

    @Before fun still() = stillMotion()

    private val village = Goal.entries.fold(Start.village()) { s, g -> Actions.saveHabit(s, Habit(g.name, g.label, goal = g)) }

    @Test fun eachSheetNamesWhatItsBuildingOwns() {
        val vm = FakeGame(village)
        var goal by mutableStateOf(Goal.Sleep)
        rule.setContent {
            KwTheme {
                val b = Goals.building(vm.state, goal)!!
                SelectionSheet(vm, b.id, true, {}, {})
            }
        }
        for (g in Goal.entries) {
            goal = g
            rule.waitForIdle()
            rule.onNodeWithText(goalNow(g)).assertExists()
        }
    }

    @Test fun theLinesSayWhatEachDoesInWords() {
        assertTrue(goalNow(Goal.Sleep).startsWith("Towers hit harder"))
        assertTrue(goalNow(Goal.Exercise).startsWith("Your troops have more health"))
        assertTrue(goalNow(Goal.Study).startsWith("Forge research costs less"))
        assertTrue(goalNow(Goal.Other).startsWith("Every harvest and tribute"))
        // docs/VOICE.md: no percentages or formulas on a sheet.
        for (g in Goal.entries) for (line in listOf(goalNow(g), goalNext(g))) assertFalse(line, line.any { it == '%' || it.isDigit() })
    }
}
