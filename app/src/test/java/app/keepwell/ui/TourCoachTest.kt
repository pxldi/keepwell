package app.keepwell.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import app.keepwell.core.Actions
import app.keepwell.core.GameState
import app.keepwell.core.Goal
import app.keepwell.core.Habit
import app.keepwell.core.Onboarding
import app.keepwell.core.Tour
import app.keepwell.core.Village
import app.keepwell.core.Window
import app.keepwell.ui.kit.CoachTargets
import app.keepwell.ui.kit.KwTheme
import app.keepwell.ui.kit.ProvideCoachTargets
import app.keepwell.ui.kit.stillMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalTime

/**
 * Each of the tour's coach marks at 390 dp, with a long habit name: the title stays on one line and
 * every other text on two at most (docs/VOICE.md), whatever the owner called the habit.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class TourCoachTest(private val name: String) {
    @get:Rule val rule = createComposeRule()

    @Before fun still() = stillMotion()

    /** A village at a fixed moment. */
    private class At(s: GameState, override val today: LocalDate, override val timeOfDay: LocalTime) : GameUi by FakeGame(s) {
        override var placing: Placement? = null
    }

    @Test fun theCoachMarkFits() {
        val (vm, overlays, screen) = cases.getValue(name)()
        rule.setContent { ProvideCoachTargets(CoachTargets()) { KwTheme { Box(Modifier.fillMaxSize()) { TourLayer(vm, overlays, screen) {} } } } }
        rule.waitForIdle()
        val texts = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("$name shows a coach mark", texts.size >= 3)
        for ((i, n) in texts.withIndex()) {
            val out = mutableListOf<TextLayoutResult>()
            n.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(out)
            val r = out.first()
            val text = r.layoutInput.text.text
            // The kicker, then the title, then the body and the action.
            if (i == 1) assertEquals("$name, title \"$text\"", 1, r.lineCount)
            else assertTrue("$name, \"$text\" takes ${r.lineCount} lines", r.lineCount <= 2)
        }
    }

    companion object {
        private val day = LocalDate.of(2026, 12, 7)
        private val evening = LocalTime.of(18, 0)
        private val long = Habit("long", "Walk the dog round the whole park", goal = Goal.Exercise)
        private val wake = Habit("wake", "Wake up", window = Window(LocalTime.of(7, 0)), goal = Goal.Sleep)

        private fun habit(h: Habit) = Actions.saveHabit(Onboarding.start().copy(tour = Tour.Keep), h, day)

        private val kept = Actions.checkHabit(habit(long), long.id, day, evening)
        private val build = Onboarding.next(kept)
        private val spot = Village.freeSpot(build, Onboarding.BUILD)!!
        private val site = Onboarding.quick(Actions.build(build, Onboarding.BUILD, spot.first, spot.second, 0L)!!)
        private val defend = Onboarding.advance(Actions.advance(site, Onboarding.QUICK_MS))

        private fun on(s: GameState, at: LocalTime = evening, overlays: Overlays = Overlays(), screen: TourScreen = TourScreen.Village): () -> Triple<GameUi, Overlays, TourScreen> =
            { Triple(At(s, day, at), overlays, screen) }

        private val cases: Map<String, () -> Triple<GameUi, Overlays, TourScreen>> = linkedMapOf(
            "habit" to on(Onboarding.next(Onboarding.start())),
            "keep" to on(habit(long)),
            "keep in Today" to on(habit(long), overlays = Overlays().apply { today = true }),
            "before its window" to on(habit(wake), LocalTime.of(5, 0)),
            "after its window" to on(habit(wake), LocalTime.of(20, 0)),
            "kept" to on(kept),
            "kept before the day starts" to on(Actions.checkHabit(habit(long), long.id, day, LocalTime.of(2, 0)), LocalTime.of(2, 0)),
            "build" to on(build),
            "build sheet" to on(build, overlays = Overlays().apply { building = true }),
            "placing" to { Triple(At(build, day, evening).apply { placing = Placement(Onboarding.BUILD, spot.first, spot.second) }, Overlays(), TourScreen.Village) },
            "site" to on(site),
            "defend" to on(defend),
            "defend on the map" to on(defend, screen = TourScreen.Campaign),
            "away on the army" to on(build, screen = TourScreen.Army),
            "farewell" to on(Onboarding.next(Onboarding.defended(defend, held = true))),
        )

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun data(): List<Array<Any>> = cases.keys.map { arrayOf<Any>(it) }
    }
}
