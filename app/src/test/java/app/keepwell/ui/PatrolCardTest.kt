package app.keepwell.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.keepwell.core.GameState
import app.keepwell.core.Kind
import app.keepwell.core.Start
import app.keepwell.core.Stock
import app.keepwell.core.Village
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

/** The patrol post's card on the Build sheet: locked before Flame, then built from it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class PatrolCardTest {
    @get:Rule val rule = createComposeRule()

    @Before fun still() = stillMotion()

    private fun at(level: Int): GameState {
        val s = Start.village()
        return s.copy(
            buildings = s.buildings.map { if (it.kind == Kind.Hall) it.copy(level = level) else it },
            store = Stock(food = 600, timber = 600, iron = 50, embers = 100),
        )
    }

    private class BuildGame(s: GameState) : GameUi by FakeGame(s) {
        val begun = mutableListOf<Kind>()
        override fun beginBuild(kind: Kind) { begun += kind }
    }

    private fun card() = rule.onNode(hasContentDescription("Patrol post", substring = true))

    @Test fun beforeFlameTheCardSaysWhereItOpens() {
        val vm = BuildGame(at(3))
        rule.setContent { KwTheme { BuildSheet(vm, visible = true, onClose = {}) } }
        card().performScrollTo().assertIsDisplayed()
        rule.onNode(hasContentDescription("Patrol post. A brute and an archer on patrol. Opens at ${Village.hearthTitle(4)}")).assertExists()
    }

    @Test fun atFlameTheCardOffersABruteAndAnArcherAndStartsTheBuild() {
        val vm = BuildGame(at(4))
        rule.setContent { KwTheme { BuildSheet(vm, visible = true, onClose = {}) } }
        card().performScrollTo().assertIsDisplayed()
        rule.onNode(hasContentDescription("Patrol post. A brute and an archer on patrol. 0/1", substring = true)).assertExists()
        card().performClick()
        assertEquals(listOf(Kind.PatrolPost), vm.begun)
    }
}
