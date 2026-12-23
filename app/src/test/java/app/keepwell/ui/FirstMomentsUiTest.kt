package app.keepwell.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import app.keepwell.core.Actions
import app.keepwell.core.GameState
import app.keepwell.core.Hint
import app.keepwell.core.Hints
import app.keepwell.core.Kind
import app.keepwell.core.Target
import app.keepwell.core.Tour
import app.keepwell.core.Troop
import app.keepwell.core.Village
import app.keepwell.core.touredVillage
import app.keepwell.ui.kit.COACH_RING
import app.keepwell.ui.kit.CoachTargets
import app.keepwell.ui.kit.KwTheme
import app.keepwell.ui.kit.ProvideCoachTargets
import app.keepwell.ui.kit.stillMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
 * The first-time moments on screen, at 390 dp: each rings the control that starts its system, on
 * the village and then in the sheet or screen that control opens. A moment counts as shown only
 * once its ring is drawn, so one due while Today is open waits for Today to close.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class FirstMomentsUiTest {
    @get:Rule val rule = createComposeRule()

    @Before fun still() = stillMotion()

    private val tourDay = LocalDate.of(2026, 12, 7)

    /** A village the day after its tour, which plays the moments as GameViewModel does. */
    private class Game(start: GameState) : GameUi by FakeGame(start) {
        override var state by mutableStateOf(start)
        override var placing by mutableStateOf<Placement?>(null)
        override var today: LocalDate by mutableStateOf(LocalDate.of(2026, 12, 8))
        override val timeOfDay: LocalTime = LocalTime.of(18, 0)
        var moment by mutableStateOf<Hint?>(null)
        var attacked: Target? = null

        fun show(h: Hint) { moment = h; state = Hints.shown(state, h, today) }

        override fun beginBuild(kind: Kind) {
            val spot = Village.freeSpot(state, kind)!!
            placing = Placement(kind, spot.first, spot.second)
        }
        override val placeFits: Boolean get() = placing != null
        override fun confirmPlace() {
            val p = placing ?: return
            state = Actions.build(state, p.kind, p.x, p.z, 1L)!!
            placing = null
        }
        override fun train(t: Troop) { Actions.train(state, t, 1L)?.let { state = it } }
        override fun attack(t: Target) { attacked = t }
    }

    private enum class On { Village, Army, Map }

    private val targets = CoachTargets()

    /** The village, its Today and Build sheets, the army and the map, wired as MainActivity wires them. */
    @Composable
    private fun App(vm: Game, overlays: Overlays) {
        var on by remember { mutableStateOf(On.Village) }
        ProvideCoachTargets(targets) {
            KwTheme {
                Box(Modifier.fillMaxSize()) {
                    when (on) {
                        On.Village -> VillageHud(vm, overlays, onArmy = { on = On.Army }, onFocus = {}, onBattle = { on = On.Map })
                        On.Army -> ArmyHud(vm, onClose = { on = On.Village })
                        On.Map -> CampaignScreen(vm, { on = On.Village }, {})
                    }
                    TodaySheet(vm, overlays.today, 0, {}, onClose = { overlays.today = false }, onEdit = {}, onFocus = {})
                    BuildSheet(vm, overlays.building, next = momentBuild(vm.moment), onClose = { overlays.building = false })
                    val screen = when (on) {
                        On.Village -> TourScreen.Village
                        On.Army -> TourScreen.Army
                        On.Map -> TourScreen.Campaign
                    }
                    MomentLayer(vm, overlays, screen, vm.moment, onShown = vm::show, onDone = { vm.moment = null })
                }
            }
        }
    }

    private fun start(s: GameState, overlays: Overlays = Overlays()): Game {
        val vm = Game(s)
        rule.setContent { App(vm, overlays) }
        rule.waitForIdle()
        return vm
    }

    private fun noRing() = rule.onAllNodesWithTag(COACH_RING, useUnmergedTree = true).assertCountEquals(0)

    /** The ring is drawn round the control tagged [key], 4 dp out from it on every side. */
    private fun ringOn(key: String) {
        rule.waitForIdle()
        val target: Rect = targets[key] ?: error("nothing is tagged $key")
        val ring = rule.onNodeWithTag(COACH_RING, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val pad = 4f * rule.density.density
        val want = target.inflate(pad)
        for ((side, got, exp) in listOf(Triple("left", ring.left, want.left), Triple("top", ring.top, want.top), Triple("right", ring.right, want.right), Triple("bottom", ring.bottom, want.bottom))) {
            assertEquals("$key ring, $side", exp, got, 1.5f)
        }
    }

    private fun lines(text: String): Int {
        val node = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        val out = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(out)
        return out.first().lineCount
    }

    /** The moment's card shows [title] on one line and [body] on two at most, and offers no Skip. */
    private fun card(title: String, body: String) {
        rule.waitForIdle()
        assertEquals("$title: one line", 1, lines(title))
        assertTrue("$body: at most two lines", lines(body) <= 2)
        rule.onAllNodesWithText("Skip").assertCountEquals(0)
    }

    private fun tapLabel(label: String) =
        rule.onNode(SemanticsMatcher("click label $label") { it.config.getOrNull(SemanticsActions.OnClick)?.label == label }).performClick()

    private fun village() = touredVillage(tourDay)

    @Test fun theCampWaitsForTodayToCloseThenFollowsTheBuild() {
        val overlays = Overlays().apply { today = true }
        val vm = start(village(), overlays)
        noRing()
        assertFalse("not spent while Today covers the Build tile", Hint.Camp in vm.state.hints)

        overlays.today = false
        ringOn("build")
        assertTrue(Hint.Camp in vm.state.hints)
        assertEquals("no other hint today", vm.today, vm.state.hintedOn)
        card("An army camp", "It holds the troops you train. Tap Build.")

        rule.onNode(hasText("Build") and hasClickAction()).performClick()
        ringOn("row:${Kind.Camp.name}")
        card("An army camp", "It holds the troops you train. Tap Army camp.")

        rule.onNode(hasText("Army camp") and hasClickAction()).performClick()
        rule.waitForIdle()
        assertEquals(Kind.Camp, vm.placing?.kind)
        ringOn("place")
        rule.onAllNodesWithText("An army camp").assertCountEquals(0)

        rule.onNodeWithText("Build here").performClick()
        rule.waitForIdle()
        noRing()
    }

    /** A moment whose system was started gives way to the next one on a later day, with the app still open. */
    @Test fun theNextDayBringsTheNextMoment() {
        val vm = start(village())
        ringOn("build")
        rule.onNode(hasText("Build") and hasClickAction()).performClick()
        rule.onNode(hasText("Army camp") and hasClickAction()).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Build here").performClick()
        rule.waitForIdle()
        noRing()
        // The builders finish the camp overnight.
        vm.state = Actions.advance(vm.state, 3_600_000L)
        vm.today = vm.today.plusDays(1)
        ringOn("build")
        card("A workshop", "It trains troops for your attacks. Tap Build.")
        assertEquals(Hint.Workshop, vm.moment)
    }

    @Test fun okPutsTheMomentAway() {
        val vm = start(village())
        ringOn("build")
        rule.onNodeWithText("OK").performClick()
        rule.waitForIdle()
        noRing()
        rule.onAllNodesWithText("An army camp").assertCountEquals(0)
        assertTrue("it stays shown", Hint.Camp in vm.state.hints)
    }

    @Test fun theWorkshopRingsBuildThenItsCard() {
        start(village().copy(hints = setOf(Hint.Camp)))
        ringOn("build")
        card("A workshop", "It trains troops for your attacks. Tap Build.")
        rule.onNode(hasText("Build") and hasClickAction()).performClick()
        ringOn("row:${Kind.Barracks.name}")
        card("A workshop", "It trains troops for your attacks. Tap Workshop.")
    }

    @Test fun trainingRingsTheArmyThenTheFirstTroop() {
        val s = village().let { v ->
            val (x, z) = Village.freeSpot(v, Kind.Barracks)!!
            Actions.advance(Actions.build(v.copy(hints = setOf(Hint.Camp, Hint.Workshop)), Kind.Barracks, x, z, 1L)!!, 3_600_000L)
        }
        val vm = start(s)
        ringOn("army")
        card("Train your first troops", "The workshop trains them, even while you are away. Tap Army.")
        rule.onNode(hasText("Army") and hasClickAction()).performClick()
        ringOn("train:${Troop.Warden.name}")
        rule.onAllNodesWithText("Train your first troops").assertCountEquals(0)
        rule.onNodeWithContentDescription("Train a clay brute").performClick()
        rule.waitForIdle()
        assertEquals(1, vm.state.queues.values.sumOf { it.troops.size })
        noRing()
    }

    @Test fun theRaidRingsBattleThenTheDensAttack() {
        val vm = start(village().copy(hints = setOf(Hint.Camp, Hint.Workshop, Hint.Train), army = mapOf(Troop.Warden to 4)))
        ringOn("battle")
        card("Attack the wolf den", "Your troops are ready. Tap Battle.")
        rule.onNode(hasText("Battle") and hasClickAction()).performClick()
        ringOn(DEN_ATTACK)
        card("Attack the wolf den", "Tap Attack and watch your troops.")
        rule.onNodeWithText("Attack").performClick()
        assertNotNull(vm.attacked)
        assertEquals(Hints.DEN.id, vm.attacked?.id)
    }

    @Test fun nothingDuringTheTour() {
        val vm = start(village().copy(tour = Tour.Farewell, hintedOn = null))
        noRing()
        assertFalse(Hint.Camp in vm.state.hints)
    }
}
