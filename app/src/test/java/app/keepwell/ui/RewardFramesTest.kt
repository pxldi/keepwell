package app.keepwell.ui

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import app.keepwell.core.Actions
import app.keepwell.core.Battle
import app.keepwell.core.Campaign
import app.keepwell.core.GameState
import app.keepwell.core.Kind
import app.keepwell.core.Playthrough
import app.keepwell.core.Troop
import app.keepwell.ui.kit.FlightLayer
import app.keepwell.ui.kit.KwTheme
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Key frames of the reward animations, drawn on the paused test clock, for checking the motion
 * without a device. They are not goldens: they render only with -Pkeepwell.frames=<dir>, into
 * that folder, and tools/ui/reward_sheet.py lays them out as strips.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class RewardFramesTest {
    @get:Rule val rule = createComposeRule()
    private val dir: String = System.getProperty("keepwell.frames").orEmpty()

    @Before fun moving() {
        assumeTrue("Set -Pkeepwell.frames=<dir> to draw the reward frames", dir.isNotEmpty())
        Settings.Global.putFloat(RuntimeEnvironment.getApplication().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    /** A fake game whose habits can really be kept. */
    private class LiveGame(start: GameState) : GameUi by FakeGame(start) {
        override var state by mutableStateOf(start)
        override fun checkHabit(id: String) {
            state = Actions.checkHabit(state, id, today, timeOfDay, 0L)
        }
    }

    private val base: GameState = Playthrough.villageAt(3)
    private val today = base.activeDays.max().plusDays(1)

    /** Cook kept today, the timed habit kept, and Stretch kept the two days before, so keeping it makes three. */
    private val morning: GameState = Actions.checkHabit(base, "food", today).let { s ->
        s.copy(habits = s.habits.map {
            when (it.id) {
                "wake" -> it.copy(doneOn = it.doneOn + today)
                "stone" -> it.copy(doneOn = setOf(today.minusDays(1), today.minusDays(2)))
                else -> it
            }
        })
    }

    /** Everything kept but Read, which with Cook makes the routine "After coffee". */
    private val lastOne: GameState = morning.copy(
        habits = morning.habits.map {
            when (it.id) {
                "food", "lore" -> it.copy(routine = "After coffee")
                "timber", "stone" -> it.copy(doneOn = it.doneOn + today)
                else -> it
            }
        },
    )

    @Composable
    private fun Scene(content: @Composable () -> Unit) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to Color(0xFFE8EDEF), 0.14f to Color(0xFFD3DEE0), 0.3f to Color(0xFF7FA650), 0.7f to Color(0xFF4E7D32), 1f to Color(0xFF3B6526)),
            ),
        ) { FlightLayer { content() } }
    }

    private fun shoot(name: String, times: List<Long>) {
        var at = 0L
        for (t in times) {
            rule.mainClock.advanceTimeBy(t - at)
            at = t
            rule.onRoot().captureRoboImage("$dir/${name}_%04d.png".format(t), roborazziOptions = RoborazziOptions(taskType = RoborazziTaskType.Record))
        }
    }

    private fun today(vm: GameUi) {
        rule.setContent {
            KwTheme {
                Scene {
                    Mist()
                    VillageHud(vm, Overlays().apply { today = true }, {}, {})
                    TodaySheet(vm, true, 0, {}, {}, {}, {})
                    Celebrations(vm)
                }
            }
        }
    }

    @Test fun keepAHabit() {
        rule.mainClock.autoAdvance = false
        today(LiveGame(morning))
        rule.mainClock.advanceTimeBy(1500)
        rule.onNodeWithText("Stretch").performClick()
        shoot("m1_keep", listOf(0, 50, 120, 200, 300, 450, 650, 900, 1200))
    }

    @Test fun keepTheLastHabitOfTheDay() {
        rule.mainClock.autoAdvance = false
        today(LiveGame(lastOne))
        rule.mainClock.advanceTimeBy(1500)
        rule.onNodeWithText("Read", substring = false).performClick()
        // The routine's festival fanfare follows from 0.9 s.
        shoot("m1_last", listOf(0, 120, 250, 400, 600, 900, 1100, 1300, 1700, 2300, 2900, 3400))
    }

    @Test fun aNewHearthLevel() {
        rule.mainClock.autoAdvance = false
        val vm = LiveGame(morning)
        rule.setContent {
            KwTheme {
                Scene {
                    Mist()
                    VillageHud(vm, Overlays(), {}, {})
                    Celebrations(vm)
                }
            }
        }
        rule.mainClock.advanceTimeBy(500)
        vm.state = vm.state.copy(buildings = vm.state.buildings.map { if (it.kind == Kind.Hall) it.copy(level = it.level + 1) else it })
        shoot("m3_hearth", listOf(0, 100, 250, 450, 700, 1100, 1600, 2150, 2350, 2600))
    }

    @Test fun victory() {
        rule.mainClock.autoAdvance = false
        val den = Campaign.target("den")!!
        val army = mapOf(Troop.Warden to 14, Troop.Archer to 10)
        val f = Fight(Battle(den.sites, den.posts, army, emptyMap(), seed = 7, field = Campaign.FIELD), den).apply {
            result = Playthrough.attackWest(den, army, emptyMap(), seed = 7)
            paid = den.spoils
        }
        rule.setContent { KwTheme { ResultCard(FakeGame(), f) } }
        shoot("m5_victory", listOf(0, 120, 250, 400, 550, 700, 900, 1100, 1300, 1600))
    }
}
