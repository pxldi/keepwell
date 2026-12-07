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
import app.keepwell.core.Morning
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
    private val line = "Cook and Read are due. Each one brings a deed."
    private val evening = Evening(
        LocalDate.of(2026, 12, 7), kept = listOf(cook), left = listOf(read), due = 2,
        built = listOf("a farm", "the bell tower to level 2"), open = listOf(Open.Defence), line = "Kept 1 of 2.",
    )

    /** A fake village with a morning line and an evening close, counting what the owner does with them. */
    private class RhythmGame(override val morning: Morning?, override val evening: Evening?) : GameUi by FakeGame() {
        var greeted = 0
        override fun greet() { greeted++ }
    }

    @Test fun theMorningLineShowsInTheVillageAndATapPutsItAway() {
        val vm = RhythmGame(Morning(listOf(cook, read), line), null)
        rule.setContent { KwTheme { VillageHud(vm, Overlays(), {}, {}) } }
        rule.onNodeWithText(line).assertExists()
        rule.onNodeWithText(line).performClick()
        assertEquals(1, vm.greeted)
        rule.onAllNodesWithText("Evening").assertCountEquals(0)
    }

    @Test fun theEveningTrayOpensTheClose() {
        val vm = RhythmGame(null, evening)
        val overlays = Overlays()
        rule.setContent { KwTheme { VillageHud(vm, overlays, {}, {}) } }
        rule.onNodeWithText("1/2 kept").assertExists()
        rule.onAllNodesWithText(line).assertCountEquals(0)
        rule.onNodeWithContentDescription("Open the evening summary").performClick()
        assertTrue(overlays.evening)
    }

    @Test fun neitherShowsWhenTheGameHasNone() {
        rule.setContent { KwTheme { VillageHud(FakeGame(), Overlays(), {}, {}) } }
        rule.onAllNodesWithText("Evening").assertCountEquals(0)
        rule.onAllNodesWithText(line).assertCountEquals(0)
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
