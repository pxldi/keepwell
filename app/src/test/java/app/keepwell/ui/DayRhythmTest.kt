package app.keepwell.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.keepwell.core.Evening
import app.keepwell.core.Habit
import app.keepwell.core.Rhythms
import app.keepwell.core.Open
import app.keepwell.ui.kit.KwTheme
import app.keepwell.ui.kit.stillMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalTime

/** The morning line and the evening close as the village shows them, and the setting for the day's start. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class DayRhythmTest {
    @get:Rule val rule = createComposeRule()

    @Before fun still() = stillMotion()

    private val cook = Habit("c", "Cook")
    private val read = Habit("r", "Read")
    private val evening = Evening(
        LocalDate.of(2026, 12, 7), kept = listOf(cook), left = listOf(read), due = 2,
        built = listOf("a farm", "the bell tower to level 2"), open = listOf(Open.Defence), line = "Kept 1 of 2.",
    )

    /** A fake village with an evening close. */
    private class RhythmGame(override val evening: Evening?) : GameUi by FakeGame()

    @Test fun theBoardSaysWhatIsOpenAndATapOpensToday() {
        val vm = FakeGame()
        val overlays = Overlays()
        rule.setContent { KwTheme { VillageHud(vm, overlays, {}, {}) } }
        rule.onNodeWithText(Rhythms.boardLine(vm.state, vm.today, vm.timeOfDay)).assertExists().performClick()
        assertTrue(overlays.today)
    }

    @Test fun theEveningTrayOpensTheClose() {
        val vm = RhythmGame(evening)
        val overlays = Overlays()
        rule.setContent { KwTheme { VillageHud(vm, overlays, {}, {}) } }
        rule.onNodeWithText("1/2 kept").assertExists()
        rule.onNodeWithContentDescription("Open the evening summary").performClick()
        assertTrue(overlays.evening)
    }

    @Test fun noEveningTrayWithoutAClose() {
        rule.setContent { KwTheme { VillageHud(FakeGame(), Overlays(), {}, {}) } }
        rule.onAllNodesWithText("Evening").assertCountEquals(0)
    }

    @Test fun theCloseListsTheDayAndGoesBackToTheVillage() {
        var closed = 0
        var today = 0
        rule.setContent { KwTheme { EveningSheet(evening, true, onClose = { closed++ }, onToday = { today++ }) } }
        rule.onNodeWithText("Kept 1 of 2.").assertExists()
        rule.onNodeWithText("A farm").assertExists()
        rule.onNodeWithText("The bell tower to level 2").assertExists()
        rule.onNodeWithText("Today's defence").assertExists()
        rule.onNodeWithText("Read").performClick()
        assertEquals(1, today)
        rule.onNodeWithText("Back to the village").performClick()
        assertEquals(1, closed)
    }

    @Test fun theDaysStartStepsByTheHourWithinItsRange() {
        var picked: LocalTime? = null
        rule.setContent { KwTheme { DayStartsRow(LocalTime.of(4, 0), onChange = { picked = it }) } }
        rule.onNodeWithText("04:00").assertExists()
        val steps = rule.onAllNodes(hasClickAction())
        steps.assertCountEquals(2)
        steps[1].performClick()
        assertEquals(LocalTime.of(5, 0), picked)
        steps[0].performClick()
        assertEquals(LocalTime.of(3, 0), picked)
    }
}
