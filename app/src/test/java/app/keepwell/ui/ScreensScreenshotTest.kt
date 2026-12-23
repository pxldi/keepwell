package app.keepwell.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import app.keepwell.core.Actions
import app.keepwell.core.Campaign
import app.keepwell.core.Showcase
import app.keepwell.core.Construction
import app.keepwell.core.FocusSession
import app.keepwell.core.Friend
import app.keepwell.core.GameState
import app.keepwell.core.GiftRules
import app.keepwell.core.Present
import app.keepwell.core.WhatsNew
import app.keepwell.core.Habit
import app.keepwell.core.Goal
import app.keepwell.core.GoalDays
import app.keepwell.core.Kind
import app.keepwell.core.Building
import app.keepwell.core.Res
import app.keepwell.core.Window
import app.keepwell.core.Playthrough
import app.keepwell.core.Prop
import app.keepwell.core.Suggestion
import app.keepwell.core.Week
import app.keepwell.core.Target
import app.keepwell.core.Troop
import app.keepwell.core.Training
import app.keepwell.core.Village
import app.keepwell.core.Wall
import app.keepwell.core.Battle
import app.keepwell.core.Spell
import app.keepwell.ui.kit.KwTheme
import app.keepwell.ui.kit.stillMotion
import app.keepwell.ui.kit.CoachTargets
import app.keepwell.ui.kit.ProvideCoachTargets
import app.keepwell.core.Onboarding
import androidx.compose.runtime.remember
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalTime

/**
 * One golden per screen, in src/test/screenshots/screens, drawn from a fake game with a fixed
 * village and date. The size matches the mockups in .impeccable/review/design (390 x 844 dp at 2x).
 * Godot does not run here, so a flat sky-and-grass backdrop stands in for the 3D village.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class ScreensScreenshotTest(private val name: String) {
    @Before fun still() = stillMotion()

    @Test
    fun screen() {
        val case = Cases.getValue(name)
        captureRoboImage("src/test/screenshots/screens/$name.png") { KwTheme { case() } }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun screens(): List<Array<Any>> = Cases.keys.map { arrayOf<Any>(it) }
    }
}

/** White cloud at the top fading into grass, roughly what the village scene shows behind the HUD. */
private val Scene = Brush.verticalGradient(
    0f to Color(0xFFE8EDEF), 0.14f to Color(0xFFD3DEE0), 0.3f to Color(0xFF7FA650), 0.7f to Color(0xFF4E7D32), 1f to Color(0xFF3B6526),
)

@Composable
private fun OverScene(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Scene), content = content)
}

// Every resource counts as seen, so no "new" moment shows except in the case made for it.
private val Base: GameState = Playthrough.villageAt(3).copy(seen = Res.entries.toSet())
private val Today: LocalDate = Base.activeDays.max().plusDays(1)
/** Inside the wake-up window of the timed habit some cases add, so its card and the trader show. */
private val Morning: LocalTime = LocalTime.of(6, 48)
private val Village3: GameState = Actions.checkHabit(Base, "food", Today).copy(
    walls = listOf(Wall(2, 2), Wall(3, 2), Wall(4, 2)),
    // The playthrough spends its army on its last attack, so the camps are filled here.
    army = mapOf(Troop.Warden to 8, Troop.Archer to 5),
)

/** Hearth 4 with every place of the Blight Lands won, so the Drowned Marsh is open. */
private val Finished: GameState = Playthrough.villageAt(4).let { s ->
    val vale = Campaign.of(1).map { it.id }
    s.copy(taken = s.taken + vale.filterNot { id -> Campaign.target(id)!!.repeatable }, stars = s.stars + vale.associateWith { 3 })
}

/** A timed habit with the Sleep goal, kept on five of the last six days. */
private val Wake = Habit(
    "wake", "Wake by 7:00", yields = Res.Timber, window = Window(LocalTime.of(7, 0)), goal = Goal.Sleep,
    doneOn = listOf(1L, 2L, 4L, 5L, 6L).map { Today.minusDays(it) }.toSet(),
)

/** The village with [Wake] added, which raises the bell tower, and some embers saved. */
private val Timed: GameState = Actions.saveHabit(Village3, Wake).let { s ->
    s.copy(
        habits = listOf(s.habits.last()) + s.habits.dropLast(1),
        buildings = s.buildings.map { if (it.kind == Kind.BellTower) it.copy(level = 2) else it },
        store = s.store.copy(embers = 54),
        // One harder version taken, so the bell tower may grow past the base cap.
        goals = s.goals + (Goal.Sleep to (s.goals[Goal.Sleep] ?: GoalDays()).copy(raised = 1)),
    )
}

/** [Timed] after keeping [Wake] in its window, which pays embers and brings the trader. */
private val Kept: GameState = Actions.checkHabit(Timed, "wake", Today, LocalTime.of(6, 47))

/** The harder version the game would suggest for stretching. */
private val Stretch: Suggestion = Village3.habits.first { it.name == "Stretch" }.let { Suggestion(it.id, "Stretch for 10 minutes", it.copy(name = "Stretch for 10 minutes")) }

/** Installed apps for the screen time shots. Fakes have no icons, so each shows its letter. */
private val Apps = listOf(
    "Chess" to "com.chess", "Instagram" to "com.instagram.android", "Maps" to "com.google.android.apps.maps",
    "Reddit" to "com.reddit.frontpage", "TikTok" to "com.zhiliaoapp.musically", "YouTube" to "com.google.android.youtube",
).map { (label, pkg) -> app.keepwell.core.LockableApp(pkg, label) }

/** The lock on with Instagram and TikTok; removing TikTok and raising the minutes wait for tomorrow. */
private val Plan: app.keepwell.core.LockPlan = app.keepwell.core.ScreenLock.change(
    app.keepwell.core.LockPlan(app.keepwell.core.LockSettings(true, setOf("com.instagram.android", "com.zhiliaoapp.musically"))),
    app.keepwell.core.LockSettings(true, setOf("com.instagram.android", "com.reddit.frontpage"), perHabit = 25),
    Today,
)

internal class FakeScreen(
    override val plan: app.keepwell.core.LockPlan = Plan,
    override val usage: Boolean = true,
    override val overlay: Boolean = false,
    override val usedMinutes: Int = 14,
    override val focusMinutes: Int = 0,
) : ScreenTimeUi {
    override val apps: List<app.keepwell.core.LockableApp> = Apps
    override fun icon(pkg: String): androidx.compose.ui.graphics.ImageBitmap? = null
    override fun label(pkg: String) = Apps.firstOrNull { it.pkg == pkg }?.label ?: pkg
    override fun refresh() {}
    override fun change(wanted: app.keepwell.core.LockSettings) {}
    override fun loadApps() {}
    override fun grantUsage() {}
    override fun grantOverlay() {}
}

internal class FakeGame(
    override var state: GameState = Village3,
    override val focusSecondsLeft: Int? = null,
    override val fight: Fight? = null,
    override val suggestion: Suggestion? = null,
    override val screen: ScreenTimeUi? = null,
    override val focusOutcome: app.keepwell.core.FocusOutcome? = null,
    override val present: Present? = null,
) : GameUi {
    override val today: LocalDate = Today
    override val debug = false
    override val timeOfDay: LocalTime = Morning
    override val props: List<Prop> = emptyList()
    override fun buyOffer() {}
    override var growing: String? = null
    override fun acceptGrowth(next: Habit) {}
    override fun declineGrowth() {}
    override fun brew(spell: app.keepwell.core.Spell) {}
    override val chronicle: Week? = null
    override fun closeChronicle() {}
    override val outpostRaid: Target? = null
    override fun defendOutpost() {}
    override fun buildOutpost(id: String) {}
    override fun checkHabit(id: String) {}
    override fun newId() = "new"
    override fun saveHabit(habit: Habit) {}
    override fun deleteHabit(id: String) {}
    override var placing: Placement? = null
    override val placeFits = true
    override var selected: Int? = null
    override var wallDraft: WallDraft? = null
    override var selectedWall: Pair<Int, Int>? = null
    override fun beginWalls() {}
    override fun aimWall(x: Int, z: Int) {}
    override fun confirmWalls() {}
    override fun upgradeWalls(walls: List<app.keepwell.core.Wall>) {}
    override fun removeWall(x: Int, z: Int) {}
    override fun beginBuild(kind: Kind) {}
    override fun beginMove(id: Int) {}
    override fun aim(tileX: Int, tileZ: Int) {}
    override fun confirmPlace() {}
    override fun upgrade(id: Int) {}
    override fun train(t: Troop) {}
    override fun research(t: Troop) {}
    override fun attack(t: Target) {}
    override fun defend() {}
    override fun settleFight() {}
    override fun closeFight() {}
    override var focusPlanned = 25
    override val focusMinutes: Int get() = state.focus?.minutes ?: focusPlanned
    override fun startFocus() {}
    override fun leaveFocus() {}
    override fun tourNext() {}
    override fun tourEnd() {}
    override fun debugSamples() {}
    override fun debugGrant() {}
    override fun debugAddDay() {}
    override fun debugJump(age: Int) {}
    override fun debugShowcase(stage: Showcase.Stage) {}
}

/** The village HUD with [sheet] drawn over it, as the app stacks them. */
@Composable
private fun Village(vm: GameUi = FakeGame(), overlays: Overlays = Overlays(), sheet: @Composable () -> Unit = {}) {
    OverScene {
        Mist()
        VillageHud(vm, overlays, {}, {})
        sheet()
    }
}

private fun farm(s: GameState) = s.buildings.first { it.kind == Kind.Farm }

/** One habit's history on parchment, as the editor shows it under the fields. */
@Composable
private fun History(h: Habit) {
    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(app.keepwell.ui.kit.KwColors.Page).padding(16.dp)) { HabitHistory(h, Today) }
}

/** [Village3] with every camp place taken and the shrine full, so the Army sheet says so once. */
private val Full: GameState = Village3.let { s ->
    val shrine = if (s.buildings.any { it.kind == Kind.Shrine }) s else s.copy(buildings = s.buildings + Building(901, Kind.Shrine, 1, 20, 4))
    shrine.copy(army = mapOf(Troop.Warden to Village.space(shrine)), spells = mapOf(app.keepwell.core.Spell.Rally to app.keepwell.core.Spells.capacity(shrine)))
}

/** [Village3] with the Hearth at its top level for now. */
private val Top: GameState = Village3.copy(buildings = Village3.buildings.map { if (it.kind == Kind.Hall) it.copy(level = Kind.Hall.levels.size) else it })

/** A new farm a third of the way up, so the site sheet has something to show. */
private val WithSite: GameState = Village3.let { s ->
    val level = Kind.Farm.levels[0]
    s.copy(sites = s.sites + Construction(900, Kind.Farm, 1, 2, 12, left = level.minutes * 60_000L * 2 / 3))
}

private val Den: Target = Campaign.target("den")!!
private val Mill: Target = Campaign.target("mill")!!

private fun attack(t: Target, army: Map<Troop, Int>) = Fight(Battle(t.sites, t.posts, army, emptyMap(), seed = 7, field = Campaign.FIELD), t)

private fun won(): Fight {
    val army = mapOf(Troop.Warden to 14, Troop.Archer to 10)
    return attack(Den, army).apply {
        result = Playthrough.attackWest(Den, army, emptyMap(), seed = 7)
        paid = Den.spoils
    }
}

private fun lost(): Fight {
    val army = mapOf(Troop.Warden to 2)
    return attack(Mill, army).apply {
        result = Playthrough.attackWest(Mill, army, emptyMap(), seed = 7)
    }
}

private fun held(): Fight {
    val b = Campaign.defence(Village3, seed = 7)
    return Fight(b, null).apply {
        result = b.run()
        held = true
        firstToday = true
        // Settled as the app does: the food goes to the farm piles, the iron to the store.
        val o = app.keepwell.core.Defence.outcome(b)
        val after = Actions.settleDefence(Village3, Today, held = true, standing = o.standing, whole = o.whole)
        paid = app.keepwell.core.Piles.gained(Village3, after)
        piled = app.keepwell.core.Piles.piled(Village3, after)
        ladder = 0 to 1
    }
}

// The first-run tour, one state per step, made with the real rules from a new game.

private val TourWalk = Onboarding.habit("walk", Onboarding.STARTERS[0])
private val TourHabit: GameState = Onboarding.next(Onboarding.start())
private val TourKeep: GameState = Onboarding.advance(Actions.saveHabit(TourHabit, TourWalk))
private val TourKept: GameState = Actions.checkHabit(TourKeep, "walk", Today, Morning)
private val TourGift: GameState = Onboarding.next(TourKept)
private val TourBuild: GameState = Onboarding.advance(GiftRules.open(TourGift)!!.first)
private val TourSpot = Village.freeSpot(TourBuild, Onboarding.BUILD)!!
private val TourSite: GameState = Onboarding.quick(Actions.build(TourBuild, Onboarding.BUILD, TourSpot.first, TourSpot.second, 0L)!!)
    .let { it.copy(sites = it.sites.map { c -> c.copy(left = c.left / 3) }) }
private val TourFarewell: GameState = Onboarding.advance(Actions.advance(TourSite, Onboarding.QUICK_MS))

/** [Village3] with [won] gifts, [opened] of them open. */
private fun gifts(won: Int, opened: Int) = Village3.copy(gifts = app.keepwell.core.Gifts(won, opened, Today))

/** The village HUD with [sheet] and the tour's coach mark over it, pointers and all. */
@Composable
private fun Toured(vm: GameUi, overlays: Overlays = Overlays(), sheet: @Composable () -> Unit = {}) {
    val targets = remember { CoachTargets() }
    ProvideCoachTargets(targets) {
        Village(vm, overlays) {
            sheet()
            TourLayer(vm, overlays, TourScreen.Village) {}
        }
    }
}

private val Cases: Map<String, @Composable () -> Unit> = linkedMapOf(
    "tour_welcome" to { OverScene { Mist(); VillageHud(FakeGame(Onboarding.start()), Overlays(), {}, {}); WelcomeScreen({ _, _ -> }, {}) } },
    "tour_welcome_picked" to { OverScene { Mist(); WelcomeScreen({ _, _ -> }, {}, chosen = listOf(0, 4, 11).map { Onboarding.STARTERS[it] }) } },
    "tour_habit" to {
        val draft = Draft.HabitDraft(TourWalk, isNew = true)
        Village(FakeGame(TourHabit), Overlays().apply { editing = draft }) {
            EditorSheet(true, draft, {}, {}, {}, tip = { HabitTip() }, short = true)
        }
    },
    "tour_keep" to { Toured(FakeGame(TourKeep)) },
    "tour_keep_today" to {
        val vm = FakeGame(TourKeep)
        val o = Overlays().apply { today = true }
        Toured(vm, o) { TodaySheet(vm, true, 0, {}, {}, {}, {}) }
    },
    "tour_kept" to { Toured(FakeGame(TourKept)) },
    "tour_gift" to { Toured(FakeGame(TourGift)) },
    "gift_closed" to { Village(FakeGame(gifts(1, 0))) { GiftLayer(FakeGame(gifts(1, 0)), true) {} } },
    "gift_opened" to { val vm = FakeGame(gifts(9, 8), present = Present(8, GiftRules.holds(Village3, 8), null)); Village(vm) { GiftLayer(vm, true) {} } },
    "gift_friend" to { val vm = FakeGame(gifts(6, 6), present = Present(6, GiftRules.holds(Village3, 6), Friend.Fox)); Village(vm) { GiftLayer(vm, true) {} } },
    "friends" to { val vm = FakeGame(gifts(12, 12)); Village(vm, Overlays().apply { friends = true }) { FriendsSheet(vm, true) {} } },
    "tour_build" to {
        val vm = FakeGame(TourBuild)
        val o = Overlays().apply { building = true }
        Toured(vm, o) { BuildSheet(vm, true) {} }
    },
    "tour_build_place" to { Toured(FakeGame(TourBuild).apply { placing = Placement(Onboarding.BUILD, TourSpot.first, TourSpot.second) }) },
    "tour_build_wait" to { Toured(FakeGame(TourSite)) },
    "tour_farewell" to { Toured(FakeGame(TourFarewell)) },
    "village" to { Village() },
    "news" to {
        Box(Modifier.fillMaxSize()) {
            Village()
            NewsCard(WhatsNew.RELEASES.last(), {})
        }
    },
    "village_new_iron" to { Village(FakeGame(Village3.copy(seen = setOf(Res.Food, Res.Timber, Res.Embers)))) },
    "village_placing" to {
        val vm = FakeGame().apply { placing = Placement(Kind.Farm, 2, 12) }
        Village(vm)
    },
    // The three kinds of notice, stacked where the one shown at a time sits.
    "village_notices" to {
        Village {
            Box(Modifier.fillMaxSize()) {
                androidx.compose.foundation.layout.Column(
                    Modifier.align(Alignment.TopCenter).padding(top = app.keepwell.ui.kit.NoticeTop, start = 16.dp, end = 16.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    app.keepwell.ui.kit.KwNotice(app.keepwell.ui.kit.Notice(app.keepwell.ui.kit.NoticeKind.Reward, "Cook kept", amounts = listOf(app.keepwell.ui.kit.NoticeAmount(app.keepwell.ui.kit.KwIcon.Seal, 1, "deed"), app.keepwell.ui.kit.NoticeAmount(app.keepwell.ui.kit.KwIcon.Food, 12, "dew"))))
                    app.keepwell.ui.kit.KwNotice(app.keepwell.ui.kit.Notice(app.keepwell.ui.kit.NoticeKind.Info, "Wall laid · 6 tiles", app.keepwell.ui.kit.KwIcon.Wall))
                    app.keepwell.ui.kit.KwNotice(app.keepwell.ui.kit.Notice(app.keepwell.ui.kit.NoticeKind.Blocked, "Needs a deed"))
                    app.keepwell.ui.kit.KwNotice(app.keepwell.ui.kit.Notice(app.keepwell.ui.kit.NoticeKind.Reward, "A new day", app.keepwell.ui.kit.KwIcon.Day, listOf(app.keepwell.ui.kit.NoticeAmount(app.keepwell.ui.kit.KwIcon.Food, 40, "dew"), app.keepwell.ui.kit.NoticeAmount(app.keepwell.ui.kit.KwIcon.Timber, 25, "gold"))))
                }
            }
        }
    },
    "today_habits" to {
        val o = Overlays().apply { today = true }
        Village(overlays = o) { TodaySheet(FakeGame(), true, 0, {}, {}, {}, {}) }
    },
    "today_focus" to {
        val o = Overlays().apply { today = true; todayTab = 1 }
        Village(overlays = o) { TodaySheet(FakeGame(), true, 1, {}, {}, {}, {}, onBuild = {}, onTrain = {}) }
    },
    "today_timed" to {
        val vm = FakeGame(Timed)
        Village(vm, Overlays().apply { today = true }) { TodaySheet(vm, true, 0, {}, {}, {}, {}) }
    },
    "village_trader" to { Village(FakeGame(Kept)) },
    "trader" to {
        val vm = FakeGame(Kept)
        Village(vm, Overlays().apply { trading = true }) { TraderSheet(vm, true) {} }
    },
    "sound" to {
        val vm = FakeGame(Kept)
        Village(vm, Overlays().apply { sound = true }) { SoundSheet(vm, true, {}) }
    },
    "screen_time" to {
        val vm = FakeGame(Kept, screen = FakeScreen())
        Village(vm, Overlays().apply { screen = true }) { ScreenTimeSheet(vm.screen, vm.state.habits.size, Today, true, {}, {}) }
    },
    "screen_apps" to {
        val vm = FakeGame(Kept, screen = FakeScreen())
        Village(vm, Overlays().apply { apps = true }) { AppPickerSheet(vm.screen, Today, true) {} }
    },
    "screen_today" to {
        val vm = FakeGame(screen = FakeScreen(overlay = true, usedMinutes = 14, focusMinutes = 25))
        Village(vm, Overlays().apply { today = true }) { TodaySheet(vm, true, 0, {}, {}, {}, {}) }
    },
    "screen_today_off" to {
        val vm = FakeGame(screen = FakeScreen(usage = false, overlay = true))
        Village(vm, Overlays().apply { today = true }) { TodaySheet(vm, true, 0, {}, {}, {}, {}) }
    },
    "lock_screen" to { LockScreen("Instagram", bankMinutes = 20, perHabit = 20, open = listOf("Read", "Stretch", "Wake by 7:00"), onOpen = {}) },
    "belltower" to {
        val vm = FakeGame(Timed)
        val bell = Timed.buildings.first { it.kind == Kind.BellTower }
        vm.selected = bell.id
        Village(vm) { SelectionSheet(vm, bell.id, true, {}, {}) }
    },
    "village_events" to { Village(FakeGame(Kept, suggestion = Stretch)) },
    "growth" to {
        val vm = FakeGame(suggestion = Stretch)
        Village(vm, Overlays().apply { growth = true }) { GrowthSheet(vm, true, {}, {}) }
    },
    "belltower_capped" to {
        val s = Timed.copy(goals = Timed.goals + (Goal.Sleep to (Timed.goals[Goal.Sleep] ?: GoalDays()).copy(raised = 0)))
        val vm = FakeGame(s)
        val bell = s.buildings.first { it.kind == Kind.BellTower }
        vm.selected = bell.id
        Village(vm) { SelectionSheet(vm, bell.id, true, {}, {}) }
    },
    "build" to {
        val vm = FakeGame(WithSite)
        Village(vm, Overlays().apply { building = true }) { BuildSheet(vm, true) {} }
    },
    "build_walls" to {
        val vm = FakeGame(WithSite)
        Village(vm, Overlays().apply { building = true; buildTab = 1 }) { BuildSheet(vm, true, tab = 1) {} }
    },
    "building" to {
        val vm = FakeGame()
        Village(vm) { SelectionSheet(vm, farm(vm.state).id, true, {}, {}) }
    },
    "site" to {
        val vm = FakeGame(WithSite)
        Village(vm) { SelectionSheet(vm, 900, true, {}, {}) }
    },
    "wall" to {
        val vm = FakeGame()
        Village(vm) { WallSheet(vm, 3 to 2, true) {} }
    },
    "campaign" to { CampaignScreen(FakeGame(), {}, {}) },
    "campaign_open" to { CampaignScreen(FakeGame(), {}, {}, expanded = true) },
    "campaign_defend" to { CampaignScreen(FakeGame(), {}, {}, card = MapCard.Home, expanded = true) },
    // The defence's plaque above the closed card, as a tap on the camp leaves it.
    "campaign_siege" to { CampaignScreen(FakeGame(), {}, {}, card = MapCard.Home) },
    // Every place of the Blight Lands taken: no place is Next there, and the title points at the Marsh.
    "campaign_done" to { CampaignScreen(FakeGame(Finished), {}, {}, start = "camp") },
    // The cloud between the village, a battle and the map: closed, and thinning over the scene.
    "veil" to { OverScene { VeilCloud(1f) } },
    "veil_parting" to { OverScene { VeilCloud(0.45f, drift = 0.3f) } },
    "army" to { Box(Modifier.fillMaxSize().background(Backdrop)) { ArmyHud(FakeGame()) {} } },
    "army_full" to { Box(Modifier.fillMaxSize().background(Backdrop)) { ArmyHud(FakeGame(Full)) {} } },
    "army_forge" to { Box(Modifier.fillMaxSize().background(Backdrop)) { ArmyHud(FakeGame(), startTab = 1) {} } },
    "army_shrine_full" to { Box(Modifier.fillMaxSize().background(Backdrop)) { ArmyHud(FakeGame(Full), startTab = 2) {} } },
    "village_store" to {
        OverScene {
            Mist()
            StoreBars(Village3, BarsOn.Village.bars(Village3), Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 12.dp), startOpen = Res.Food)
        }
    },
    "hearth_top" to {
        val vm = FakeGame(Top)
        Village(vm) { SelectionSheet(vm, Top.buildings.first { it.kind == Kind.Hall }.id, true, {}, {}) }
    },
    "history_new" to { History(Village3.habits.first().copy(doneOn = setOf(Today), since = Today)) },
    "history_young" to {
        History(Village3.habits.first().copy(doneOn = listOf(0L, 1L, 3L, 4L, 8L).map { Today.minusDays(it) }.toSet(), since = Today.minusDays(9)))
    },
    "focus" to { OverScene { Mist(); FocusHud(FakeGame(WithSite), onBack = {}, onBuild = {}, onTrain = {}) } },
    "focus_running" to {
        val vm = FakeGame(WithSite.copy(focus = FocusSession(25, 0)), focusSecondsLeft = 17 * 60 + 48)
        OverScene { Mist(); FocusHud(vm, onBack = {}) }
    },
    // Nothing is being built or trained, so the session would speed nothing up.
    "focus_idle" to {
        val vm = FakeGame(Village3.copy(sites = emptyList(), queues = emptyMap()))
        OverScene { Mist(); FocusHud(vm, onBack = {}, onBuild = {}, onTrain = {}) }
    },
    "focus_idle_running" to {
        val vm = FakeGame(Village3.copy(sites = emptyList(), queues = emptyMap(), focus = FocusSession(25, 0)), focusSecondsLeft = 17 * 60 + 48)
        OverScene { Mist(); FocusHud(vm, onBack = {}) }
    },
    "focus_result" to {
        val o = app.keepwell.core.Rules.focusOutcome(app.keepwell.core.FocusResult(25, 25), WithSite.sites, trained = true)
        OverScene { Mist(); FocusHud(FakeGame(focusOutcome = o), onBack = {}) }
    },
    "editor_habit" to {
        val h = Village3.habits.first().copy(remindAt = java.time.LocalTime.of(7, 30))
        Village(overlays = Overlays().apply { editing = Draft.HabitDraft(h, false) }) {
            EditorSheet(true, Draft.HabitDraft(h, false), {}, {}, {}, pushed = true)
        }
    },
    "editor_timed" to {
        Village(overlays = Overlays().apply { editing = Draft.HabitDraft(Wake, false) }) {
            EditorSheet(true, Draft.HabitDraft(Wake, false), {}, {}, {})
        }
    },
    "fight_attack" to {
        val f = attack(Mill, mapOf(Troop.Warden to 8, Troop.Archer to 6))
        OverScene {
            Box(Modifier.align(Alignment.TopCenter)) { TopBar(f, f.battle, 0, defence = false) }
            Box(Modifier.align(Alignment.BottomCenter)) { DeployBar(f.battle, 0, Troop.Warden, false, false, {}, {}, {}) }
        }
    },
    "fight_attack_full" to {
        // Every troop and spell, with the slingers all sent in and the fog lift spent, so the bar shows empty tiles too.
        val army = Troop.entries.associateWith { 2 + it.ordinal % 4 } + (Troop.Slinger to 1)
        val b = Battle(Mill.sites, Mill.posts, army, emptyMap(), seed = 7, field = Campaign.FIELD, spells = Spell.entries.associateWith { 1 })
        b.deploy(Troop.Slinger, -1f, 8f)
        b.cast(Spell.Lift, 8f, 8f)
        val f = Fight(b, Mill)
        OverScene {
            Box(Modifier.align(Alignment.TopCenter)) { TopBar(f, b, 0, defence = false) }
            Box(Modifier.align(Alignment.BottomCenter)) { DeployBar(b, 0, Troop.Archer, true, false, {}, {}, {}) }
        }
    },
    // "End attack" with troops on the field asks first: they do not come back.
    "fight_attack_end" to {
        val f = attack(Mill, mapOf(Troop.Warden to 8, Troop.Archer to 6))
        repeat(5) { f.battle.deploy(Troop.Warden, -1f, 6f + it) }
        OverScene {
            Box(Modifier.align(Alignment.TopCenter)) { TopBar(f, f.battle, 0, defence = false) }
            Box(Modifier.align(Alignment.BottomCenter)) { EndConfirm(f.battle, {}, {}) }
        }
    },
    "fight_defence" to {
        val f = Fight(Campaign.defence(Village3, seed = 7), null)
        OverScene {
            Box(Modifier.align(Alignment.TopCenter)) { TopBar(f, f.battle, 0, defence = true) }
            Box(Modifier.align(Alignment.BottomCenter)) { DefenceBar(f.battle, 0, false, {}, {}) }
        }
    },
    "victory" to { ResultCard(FakeGame(), won()) },
    "defeat" to { ResultCard(FakeGame(), lost()) },
    "defence_held" to { ResultCard(FakeGame(), held()) },
)
