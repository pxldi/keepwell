package app.keepwell.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import app.keepwell.core.Actions
import app.keepwell.core.DayCall
import app.keepwell.core.Friend
import app.keepwell.core.GameState
import app.keepwell.core.GiftRules
import app.keepwell.core.Present
import app.keepwell.core.Starter
import app.keepwell.core.Habit
import app.keepwell.core.Kind
import app.keepwell.core.Onboarding
import app.keepwell.core.Tour
import app.keepwell.core.Village
import app.keepwell.ui.kit.CoachTargets
import app.keepwell.ui.kit.KwTheme
import app.keepwell.ui.kit.ProvideCoachTargets
import app.keepwell.ui.kit.stillMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

/**
 * Walks the whole first-run tour through its screens with taps, as a new player does: the welcome,
 * a hold on a medal, the gift, the build sheet and the placing bar, and the farewell. The village
 * plays by the real rules ([TourGame]); only the 3D scene is left out.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class TourWalkTest {
    @get:Rule val rule = createComposeRule()

    @Before fun still() = stillMotion()

    /**
     * A village that plays by the real rules, as GameViewModel does: every change goes through
     * [Onboarding.advance], and the tower goes up when the test moves the clock.
     */
    private class TourGame(start: GameState) : GameUi by FakeGame(start) {
        override var state by mutableStateOf(start)
        override var placing by mutableStateOf<Placement?>(null)
        override var present by mutableStateOf<Present?>(null)
        var called: LocalTime? = null
        private var ids = 0
        override val today: LocalDate = LocalDate.of(2026, 12, 7)
        override val timeOfDay: LocalTime = LocalTime.of(18, 0)
        private var now = 0L

        private fun update(s: GameState) { state = Onboarding.advance(s) }

        override fun newId() = "h${ids++}"
        override fun begin(picks: List<Starter>, call: LocalTime?) {
            called = call
            update(Onboarding.begin(state, picks.map { Onboarding.habit(newId(), it) }, today))
        }
        override fun openGift() { GiftRules.open(state)?.let { (s, p) -> update(s); present = p } }
        override fun closePresent() { present = null }
        override fun saveHabit(habit: Habit) = update(Actions.saveHabit(state, habit, today))
        override fun checkHabit(id: String) = update(Actions.checkHabit(state, id, today, timeOfDay, now))
        override fun beginBuild(kind: Kind) {
            val spot = Village.freeSpot(state, kind)!!
            placing = Placement(kind, spot.first, spot.second)
        }
        override val placeFits: Boolean get() = placing != null
        override fun confirmPlace() {
            val p = placing ?: return
            update(Onboarding.quick(Actions.build(state, p.kind, p.x, p.z, now)!!))
            placing = null
        }

        /** The builders' clock moves on by [ms]. */
        fun pass(ms: Long) {
            now += ms
            update(Actions.advance(state, now))
        }

        override fun tourNext() = update(Onboarding.next(state))
        override fun replayTour() { state = Onboarding.start() }
    }

    private lateinit var targets: CoachTargets

    /** The screens and sheets the tour moves through, wired as MainActivity wires them. */
    @Composable
    private fun App(vm: TourGame) {
        val overlays = androidx.compose.runtime.remember { Overlays() }
        ProvideCoachTargets(targets) {
            KwTheme {
                Box(Modifier.fillMaxSize()) {
                    VillageHud(vm, overlays, {}, {})
                    TodaySheet(vm, overlays.today, 0, {}, onClose = { overlays.today = false }, onEdit = {}, onFocus = {})
                    BuildSheet(vm, overlays.building, onClose = { overlays.building = false })
                    EditorSheet(
                        overlays.editing != null, overlays.editing,
                        onSaveHabit = { vm.saveHabit(it); overlays.editing = null }, onDelete = {}, onClose = { overlays.editing = null },
                        tip = if (vm.state.tour == Tour.Habit) { { HabitTip() } } else null, short = vm.state.tour == Tour.Habit,
                    )
                    if (vm.state.tour == Tour.Welcome) {
                        WelcomeScreen(vm::begin, onOwn = {
                            vm.tourNext()
                            overlays.editing = Draft.HabitDraft(Habit(vm.newId(), ""), isNew = true)
                        })
                    } else TourLayer(vm, overlays, TourScreen.Village, onNewHabit = {})
                    GiftLayer(vm, overlays.gift, onClose = { overlays.gift = false })
                }
            }
        }
    }

    /** The lines [text] takes on screen. */
    private fun lines(text: String): Int {
        val node = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        val out = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(out)
        return out.first().lineCount
    }

    /** The coach mark shows [title] and [body] in at most two lines, rings [target], and offers no way out. */
    private fun coach(title: String, body: String, target: String?) {
        rule.waitForIdle()
        rule.onNodeWithText(title).assertExists()
        rule.onNodeWithText(body).assertExists()
        assertEquals("$title: one line", 1, lines(title))
        assertTrue("$body: at most two lines", lines(body) <= 2)
        if (target != null) assertNotNull("$title rings $target", targets[target])
        noWayOut()
    }

    private fun noWayOut() {
        for (word in listOf("Skip", "End", "End tour", "Skip tour")) rule.onAllNodesWithText(word).assertCountEquals(0)
    }

    private fun tap(text: String) = rule.onNodeWithText(text).performClick()

    private val WALK = "Walk"

    /** Taps through the tour from the welcome to its end. */
    private fun walk(vm: TourGame) {
        // The welcome: nothing is picked for the owner, and Start waits for a pick.
        noWayOut()
        tap("Start")
        rule.waitForIdle()
        assertEquals(Tour.Welcome, vm.state.tour)
        rule.onNodeWithText(WALK).performScrollTo().performClick()
        rule.onNodeWithText("Read").performScrollTo().performClick()
        tap("At ${clockText(DayCall.MORNING)}")
        tap("Start with 2 habits")
        rule.waitForIdle()
        assertEquals(DayCall.MORNING, vm.called)
        assertEquals(listOf(WALK, "Read"), vm.state.habits.map { it.name })
        assertEquals(Tour.Keep, vm.state.tour)

        // Keep it once: the coach points at its medal, and a hold keeps it.
        val id = vm.state.habits.first().id
        coach("Keep it for today", "Did Walk today? Hold its medal. The tour waits.", "habit:$id")
        rule.onNodeWithContentDescription(WALK).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        assertTrue(vm.today in vm.state.habits.first().doneOn)
        coach("Walk kept", "Its villager goes to work, and its lamp is lit.", null)
        tap("Next")
        rule.waitForIdle()

        // The gift it brought, with the first animal in it.
        assertEquals(Tour.Gift, vm.state.tour)
        coach("It brought a gift", "Every full day brings one. Tap the box.", "gift")
        rule.onNodeWithContentDescription("1 gift waits").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Your first gift").assertExists()
        rule.onNodeWithContentDescription("A gift").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Hedgehog").assertExists()
        assertEquals(listOf(Friend.Hedgehog), GiftRules.friends(vm.state))
        tap("Welcome")
        rule.waitForIdle()

        // Spend the deed on a tower.
        assertEquals(Tour.Build, vm.state.tour)
        coach("Spend your deed", "Keeping Walk gave you a deed. Tap Build.", "build")
        val deeds = vm.state.deeds
        rule.onNode(hasText("Build") and hasClickAction()).performClick()
        coach("The tower", "Tap it. It shoots raiders.", "row:${Kind.Tower.name}")
        rule.onNode(hasText("Tower") and hasClickAction()).performClick()
        rule.waitForIdle()
        // The card closes the sheet and starts placing.
        assertNotNull(vm.placing)
        coach("A spot for the tower", "Tap Build here.", "place")
        tap("Build here")
        rule.waitForIdle()
        assertEquals("the tower took the deed", deeds - 1, vm.state.deeds)
        coach("Builders at work", "This first tower is quick. Later buildings take longer.", null)
        vm.pass(Onboarding.QUICK_MS)
        rule.waitForIdle()

        // The farewell at the habit's home.
        assertEquals(Tour.Farewell, vm.state.tour)
        coach("Until tomorrow", "Keep all 2 on one day and the next gift comes.", null)
        tap("To the village")
        rule.waitForIdle()
        assertEquals(Tour.Done, vm.state.tour)
        rule.onAllNodesWithText("Until tomorrow").assertCountEquals(0)
    }

    @Test fun aNewPlayerTapsThroughTheWholeTour() {
        targets = CoachTargets()
        val vm = TourGame(Onboarding.start())
        rule.setContent { App(vm) }
        walk(vm)
    }

    @Test fun anOwnerCanWriteTheFirstHabit() {
        targets = CoachTargets()
        val vm = TourGame(Onboarding.start())
        rule.setContent { App(vm) }
        rule.onNodeWithText("Write my own instead").performScrollTo()
        rule.waitForIdle()
        tap("Write my own instead")
        rule.waitForIdle()
        assertEquals(Tour.Habit, vm.state.tour)
        rule.onNodeWithText("Add habit").assertExists()
    }

    @Test fun theWelcomeStopsAtFourHabits() {
        targets = CoachTargets()
        val vm = TourGame(Onboarding.start())
        rule.setContent { App(vm) }
        for (s in Onboarding.STARTERS.take(Onboarding.MOST + 1)) rule.onNodeWithText(s.name).performScrollTo().performClick()
        rule.waitForIdle()
        tap("Start with ${Onboarding.MOST} habits")
        rule.waitForIdle()
        assertEquals(Onboarding.MOST, vm.state.habits.size)
    }

    @Test fun aReplayedTourPlaysThroughAgain() {
        targets = CoachTargets()
        val vm = TourGame(Onboarding.start())
        rule.setContent { App(vm) }
        walk(vm)
        // Settings, "Replay the tour": a new village at the welcome.
        vm.replayTour()
        rule.waitForIdle()
        walk(vm)
    }

    /** A village at a fixed moment. */
    private class At(s: GameState, override val today: LocalDate, override val timeOfDay: LocalTime) : GameUi by FakeGame(s) {
        override var placing: Placement? = null
    }

    private val day = LocalDate.of(2026, 12, 7)
    private val evening = LocalTime.of(18, 0)
    private val long = Habit("long", "Walk the dog round the whole park", goal = app.keepwell.core.Goal.Exercise)

    private fun habit(h: Habit) = Actions.saveHabit(Onboarding.start().copy(tour = Tour.Keep), h, day)

    @Test fun theEditorsTipFits() {
        rule.setContent { KwTheme { HabitTip() } }
        rule.waitForIdle()
        assertTrue(lines("Change the name if you like. Its goal adds a building. Then tap Add habit.") <= 2)
    }

    @Test fun theCameraTurnsToTheHomeOnceKeptAndAtTheFarewell() {
        val open = habit(long)
        val kept = Actions.checkHabit(open, long.id, day, evening)
        val yard = kept.buildings.single { it.kind == Kind.TrainingYard }
        assertNull("not before the keep", tourHome(At(open, day, evening), todayOpen = false))
        assertEquals("kept, with Today closed", yard, tourHome(At(kept, day, evening), todayOpen = false))
        assertNull("not while Today covers it", tourHome(At(kept, day, evening), todayOpen = true))
        assertNull("not while building", tourHome(At(Onboarding.next(kept), day, evening), todayOpen = false))
        assertEquals("at the farewell", yard, tourHome(At(kept.copy(tour = Tour.Farewell), day, evening), todayOpen = false))
        assertNull("not after the tour", tourHome(At(kept.copy(tour = Tour.Done), day, evening), todayOpen = false))
    }

    @Test fun aFinishedTourNeverShowsAgain() {
        targets = CoachTargets()
        val vm = TourGame(Onboarding.start().copy(tour = Tour.Done))
        rule.setContent { App(vm) }
        rule.waitForIdle()
        rule.onAllNodesWithText("Start").assertCountEquals(0)
        rule.onAllNodesWithText("Make your first habit").assertCountEquals(0)
    }
}
