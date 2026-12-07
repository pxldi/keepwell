package app.keepwell.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollTo
import app.keepwell.core.Evening
import app.keepwell.core.Habit
import app.keepwell.core.HabitKind
import app.keepwell.core.Urges
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.keepwell.ui.kit.KwTheme
import app.keepwell.ui.kit.stillMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** Making a quit habit in the editor, and confirming or slipping it in the evening close. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class QuitFlowTest {
    @get:Rule val rule = createComposeRule()

    @Before fun still() = stillMotion()

    private val walk = Habit("w", "Walk")
    private val read = Habit("r", "Read")
    private val blank = Draft.HabitDraft(Habit("new", ""), true)

    private class Saved {
        var habit: Habit? = null
        var quit: Habit? = null
        var fresh: String? = null
        var quits = 0
    }

    private fun editor(start: Draft, short: Boolean = false, habits: List<Habit> = listOf(walk, read)): Saved {
        val saved = Saved()
        rule.setContent {
            KwTheme {
                EditorSheet(
                    true, start, { saved.habit = it }, {}, {}, short = short, habits = habits,
                    onSaveQuit = { h, name -> saved.quit = h; saved.fresh = name; saved.quits++ },
                )
            }
        }
        return saved
    }

    @Test fun aQuitHabitNeedsWhatTheOwnerDoesInstead() {
        val saved = editor(blank)
        rule.onNodeWithText("Quit").performClick()
        rule.onNodeWithText("When the urge comes, I").assertExists()
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("Smoking")
        rule.onNodeWithText("Add habit").performClick()
        assertEquals(0, saved.quits)
        rule.onNodeWithText("Walk").performScrollTo().performClick()
        rule.onNodeWithText("Add habit").performClick()
        assertEquals(1, saved.quits)
        val q = saved.quit!!
        assertEquals("Smoking", q.name)
        assertEquals(HabitKind.Quit, q.kind)
        assertEquals("w", q.replacement)
        assertNull(saved.fresh)
        assertNull(saved.habit)
    }

    @Test fun theReplacementCanBeMadeOnTheSpot() {
        val saved = editor(blank, habits = emptyList())
        rule.onNodeWithText("Quit").performClick()
        val wells = rule.onAllNodes(hasSetTextAction())
        wells[0].performTextInput("Doomscrolling")
        wells[1].performScrollTo().performTextInput("Stretch")
        rule.onNodeWithText("Add habit").performClick()
        assertEquals(1, saved.quits)
        assertEquals("Doomscrolling", saved.quit!!.name)
        assertEquals("Stretch", saved.fresh)
    }

    @Test fun aHabitToDoSavesAsBefore() {
        val saved = editor(blank)
        rule.onNodeWithText("Do").assertExists()
        rule.onAllNodesWithText("When the urge comes, I").assertCountEquals(0)
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("Cook")
        rule.onNodeWithText("Add habit").performClick()
        assertEquals("Cook", saved.habit!!.name)
        assertEquals(HabitKind.Do, saved.habit!!.kind)
        assertEquals(0, saved.quits)
    }

    @Test fun theToursShortEditorOffersNoQuit() {
        editor(blank, short = true)
        rule.onAllNodesWithText("Quit").assertCountEquals(0)
    }

    @Test fun aQuitHabitWhoseReplacementWasDeletedAsksForANewOne() {
        val smoking = Habit("q", "Smoking", kind = HabitKind.Quit, replacement = null)
        val saved = editor(Draft.HabitDraft(smoking, false), habits = listOf(read))
        rule.onNodeWithText("What you did instead was deleted. Pick a new habit.").assertExists()
        rule.onAllNodesWithText("Do").assertCountEquals(0)
        rule.onNodeWithText("Save habit").performClick()
        assertEquals(0, saved.quits)
        rule.onNodeWithText("Read").performScrollTo().performClick()
        rule.onNodeWithText("Save habit").performClick()
        assertEquals("r", saved.quit!!.replacement)
    }

    @Test fun theEveningCloseAsksAboutEachQuitHabit() {
        val smoking = Habit("q", "Smoking", kind = HabitKind.Quit, doneOn = setOf(LocalDate.of(2026, 12, 6)))
        val e = Evening(LocalDate.of(2026, 12, 7), kept = emptyList(), left = listOf(read), due = 1, built = emptyList(), open = emptyList(), quits = listOf(smoking), line = "Kept 0 of 2.")
        val confirmed = mutableListOf<String>()
        val slipped = mutableListOf<String>()
        rule.setContent { KwTheme { EveningSheet(e, true, onClose = {}, onNotToday = { confirmed += it }, onSlip = { slipped += it }) } }
        rule.onNodeWithText("How did today go?").assertExists()
        rule.onNodeWithText("1 day without").assertExists()
        rule.onNodeWithText("Not today").performClick()
        assertEquals(listOf("q"), confirmed)
        rule.onNodeWithText("I slipped").performClick()
        assertEquals(listOf("q"), slipped)
    }

    /** A village with one quit habit whose urge timer the test runs by hand. */
    private class UrgeGame(base: FakeGame = FakeGame()) : GameUi by base {
        private val smoking = Habit("q", "Smoking", kind = HabitKind.Quit, replacement = "w")
        override var state by mutableStateOf(base.state.copy(habits = listOf(Habit("w", "Walk"), smoking)))
        override var urgeSecondsLeft by mutableStateOf<Int?>(600)
        var stopped = 0
        override fun stopUrge() { stopped++; urgeSecondsLeft = null }
        fun hold() {
            urgeSecondsLeft = null
            state = state.copy(habits = state.habits.map { if (it.quit) it.copy(urges = Urges(today, 1)) else it })
        }
    }

    @Test fun stoppingAnUrgeClosesTheSheetAndClaimsNothing() {
        val vm = UrgeGame()
        var open by mutableStateOf(true)
        rule.setContent { KwTheme { UrgeSheet(vm, "q", open, onClose = { open = false }) } }
        rule.onNodeWithText("10:00").assertExists()
        rule.onNodeWithText("Walk").assertExists()
        rule.onNodeWithText("Stop").performClick()
        assertEquals(1, vm.stopped)
        assertEquals(false, open)
        rule.onAllNodesWithText("It passed", substring = true).assertCountEquals(0)
    }

    @Test fun anUrgeHeldToTheEndSaysItPassed() {
        val vm = UrgeGame()
        rule.setContent { KwTheme { UrgeSheet(vm, "q", true, onClose = {}) } }
        rule.onNodeWithText("10:00").assertExists()
        vm.hold()
        rule.onNodeWithText("It passed", substring = true).assertExists()
        rule.onNodeWithText("Held today: 1").assertExists()
        rule.onAllNodesWithText("Stop").assertCountEquals(0)
    }

    @Test fun anEveningWithoutQuitHabitsAsksNothing() {
        val e = Evening(LocalDate.of(2026, 12, 7), kept = listOf(walk), left = emptyList(), due = 1, built = emptyList(), open = emptyList(), line = "Kept 1 of 1.")
        rule.setContent { KwTheme { EveningSheet(e, true, onClose = {}) } }
        rule.onAllNodesWithText("How did today go?").assertCountEquals(0)
    }
}
