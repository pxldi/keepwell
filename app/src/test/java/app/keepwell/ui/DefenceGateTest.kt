package app.keepwell.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.keepwell.core.Building
import app.keepwell.core.GameState
import app.keepwell.core.Kind
import app.keepwell.core.Start
import app.keepwell.ui.kit.KwTheme
import app.keepwell.ui.kit.stillMotion
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The daily defence is offered only once a tower stands: on the Battle tile and on the map. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class DefenceGateTest {
    @get:Rule val rule = createComposeRule()

    @Before fun still() = stillMotion()

    private val bare = Start.village()
    private val towered = bare.copy(buildings = bare.buildings + Building(50, Kind.Tower, 1, 10, 10))

    /** A fake village that counts the defences it is asked for. */
    private class DefendGame(s: GameState) : GameUi by FakeGame(s) {
        var defended = 0
        override fun defend() { defended++ }
    }

    @Test fun withoutATowerTheMapRefusesTheDefenceAndSaysWhy() {
        val vm = DefendGame(bare)
        rule.setContent { KwTheme { CampaignScreen(vm, {}, {}, card = MapCard.Home, expanded = true) } }
        rule.onNodeWithText("Build a tower first").assertExists()
        rule.onNodeWithText("Defend").performClick()
        assertEquals(0, vm.defended)
    }

    @Test fun withATowerTheMapOffersTheDefence() {
        val vm = DefendGame(towered)
        rule.setContent { KwTheme { CampaignScreen(vm, {}, {}, card = MapCard.Home, expanded = true) } }
        rule.onAllNodesWithText("Build a tower first").assertCountEquals(0)
        rule.onNodeWithText("Defend").performClick()
        assertEquals(1, vm.defended)
    }

    @Test fun theBattleTileHasNoDefendTagWithoutATower() {
        rule.setContent { KwTheme { VillageHud(FakeGame(bare), Overlays(), {}, {}) } }
        rule.onAllNodesWithText("Defend").assertCountEquals(0)
    }

    @Test fun theBattleTileTagsTheDefenceOnceATowerStands() {
        rule.setContent { KwTheme { VillageHud(FakeGame(towered), Overlays(), {}, {}) } }
        rule.onAllNodesWithText("Defend").assertCountEquals(1)
    }
}
