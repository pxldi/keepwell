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
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import app.keepwell.core.Actions
import app.keepwell.core.Defence
import app.keepwell.core.GameState
import app.keepwell.core.Habit
import app.keepwell.core.Hint
import app.keepwell.core.Kind
import app.keepwell.core.LocalSky
import app.keepwell.core.Onboarding
import app.keepwell.core.Tour
import app.keepwell.core.Town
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
 * the editor, Today, the build sheet and the placing bar, the map's Defend, the result, the sky's
 * opt-in and the farewell. The village plays by the real rules ([TourGame]); only the 3D scene and
 * the battle's frames are left out.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class TourWalkTest {
    @get:Rule val rule = createComposeRule()

    @Before fun still() = stillMotion()

    /** A sky that is off and stays off: the step shows its ask and the test answers Not now. */
    private class OffSky : SkyUi {
        override val sky: LocalSky? = null
        override val place: String? = null
        override fun allowed() = false
        override suspend fun locate() = false
        override suspend fun search(name: String): List<Town>? = emptyList()
        override fun use(town: Town) {}
        override fun turnOff() {}
    }

    /**
     * A village that plays by the real rules, as GameViewModel does: every change goes through
     * [Onboarding.advance], the tower goes up when the test moves the clock, and the defence is
     * fought to its end at once.
     */
    private class TourGame(start: GameState, override val sky: SkyUi?) : GameUi by FakeGame(start) {
        override var state by mutableStateOf(start)
        override var placing by mutableStateOf<Placement?>(null)
        override var fight by mutableStateOf<Fight?>(null)
        override val today: LocalDate = LocalDate.of(2026, 12, 7)
        override val timeOfDay: LocalTime = LocalTime.of(18, 0)
        private var now = 0L

        private fun update(s: GameState) { state = Onboarding.advance(s) }

        override fun newId() = "walk"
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

        override fun defend() {
            if (Defence.blocked(state) != null) return
            val f = Fight(Onboarding.defence(state, seed = 1), null, tour = state.tour == Tour.Defend)
            f.result = f.battle.run()
            f.held = f.battle.holding && !f.battle.retreated
            f.firstToday = state.defendedOn != today
            update(Onboarding.defended(state, today, f.battle))
            fight = f
        }

        override fun closeFight() { fight = null }
        override fun tourNext() = update(Onboarding.next(state))
        override fun replayTour() { state = Onboarding.start() }
    }

    private enum class On { Village, Map }

    private lateinit var targets: CoachTargets

    /** The screens and sheets the tour moves through, wired as MainActivity wires them. */
    @Composable
    private fun App(vm: TourGame) {
        val overlays = androidx.compose.runtime.remember { Overlays() }
        var on by androidx.compose.runtime.remember { mutableStateOf(On.Village) }
        ProvideCoachTargets(targets) {
            KwTheme {
                Box(Modifier.fillMaxSize()) {
                    when (on) {
                        On.Village -> VillageHud(vm, overlays, {}, {}, onBattle = { on = On.Map })
                        On.Map -> CampaignScreen(vm, { on = On.Village }, {}, card = if (vm.state.tour == Tour.Defend) MapCard.Home else MapCard.Place)
                    }
                    TodaySheet(vm, overlays.today, 0, {}, onClose = { overlays.today = false }, onEdit = {}, onFocus = {})
                    BuildSheet(vm, overlays.building, onClose = { overlays.building = false })
                    EditorSheet(
                        overlays.editing != null, overlays.editing,
                        onSaveHabit = { vm.saveHabit(it); overlays.editing = null }, onDelete = {}, onClose = { overlays.editing = null },
                        tip = if (vm.state.tour == Tour.Habit) { { HabitTip() } } else null, short = vm.state.tour == Tour.Habit,
                    )
                    if (vm.state.tour == Tour.Welcome) {
                        WelcomeScreen(onPick = { pick ->
                            vm.tourNext()
                            overlays.editing = Draft.HabitDraft(starterHabit(vm.newId(), pick), isNew = true)
                        })
                    } else {
                        TourLayer(vm, overlays, if (on == On.Map) TourScreen.Campaign else TourScreen.Village, onNewHabit = {})
                    }
                    // The tour's defence comes back to the village, as the app's battle screen does.
                    vm.fight?.let { f -> ResultCard(object : GameUi by vm { override fun closeFight() { vm.closeFight(); on = On.Village } }, f) }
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

    /** Taps through the tour from the welcome to its end. */
    private fun walk(vm: TourGame) {
        // The welcome: Walk is a starter with a goal, and "Start" opens the editor with it.
        noWayOut()
        rule.onNode(hasText("Walk") and hasClickAction()).performClick()
        tap("Start")
        rule.waitForIdle()
        assertEquals(Tour.Habit, vm.state.tour)
        tap("Add habit")
        rule.waitForIdle()
        assertEquals(Tour.Keep, vm.state.tour)

        // Keep it once: the coach points at Today, then at the habit's row.
        coach("Keep it for today", "Kept Walk? Open Today and tap it. The tour waits.", "today")
        rule.onNodeWithText("Today").performClick()
        coach("Tap Walk", "Tap it once you have kept it today.", "habit:walk")
        rule.onNode(hasText("Walk") and hasClickAction()).performClick()
        rule.waitForIdle()
        // The keep closes Today, so the village shows the villager and the lamp at the habit's home.
        assertTrue(vm.today in vm.state.habits.single().doneOn)
        coach("Walk kept", "Its villager goes to work, and its lamp is lit.", null)
        tap("Next")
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

        // The first defence, from the Battle tile to the map's Defend.
        assertEquals(Tour.Defend, vm.state.tour)
        coach("Raiders come once a day", "Your tower holds them off. Tap Battle.", "battle")
        rule.onNode(hasText("Battle") and hasClickAction()).performClick()
        rule.waitForIdle()
        coach("Defend the Hearth", "Tap Defend and watch your tower.", "defend")
        tap("Defend")
        rule.waitForIdle()
        rule.onNodeWithText("Defence held").assertExists()
        rule.onNodeWithText("Your tower drove them off").assertExists()
        assertEquals("the tour's defence is the day's defence", vm.today, vm.state.defendedOn)
        assertEquals(1, vm.state.ladder.step)
        rule.onNodeWithText("Today's spoils and a banner are yours.").assertExists()
        assertTrue(Hint.Defence in vm.state.hints)
        tap("Back to the village")
        rule.waitForIdle()

        // The local sky's opt-in, then the farewell at the habit's home.
        assertEquals(Tour.Sky, vm.state.tour)
        noWayOut()
        tap("Not now")
        rule.waitForIdle()
        assertEquals(Tour.Farewell, vm.state.tour)
        coach("Until tomorrow", "Keep Walk again and its villager goes back to work.", null)
        tap("To the village")
        rule.waitForIdle()
        assertEquals(Tour.Done, vm.state.tour)
        rule.onAllNodesWithText("Until tomorrow").assertCountEquals(0)
    }

    @Test fun aNewPlayerTapsThroughTheWholeTour() {
        targets = CoachTargets()
        val vm = TourGame(Onboarding.start(), OffSky())
        rule.setContent { App(vm) }
        walk(vm)
    }

    @Test fun aReplayedTourPlaysThroughAgain() {
        targets = CoachTargets()
        val vm = TourGame(Onboarding.start(), OffSky())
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
        val vm = TourGame(Onboarding.start().copy(tour = Tour.Done), OffSky())
        rule.setContent { App(vm) }
        rule.waitForIdle()
        rule.onAllNodesWithText("Start").assertCountEquals(0)
        rule.onAllNodesWithText("Make your first habit").assertCountEquals(0)
    }
}
