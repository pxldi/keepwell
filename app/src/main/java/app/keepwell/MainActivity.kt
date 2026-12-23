package app.keepwell

import android.os.Bundle
import android.os.PowerManager
import android.widget.FrameLayout
import app.keepwell.stage.Feed
import androidx.activity.addCallback
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import app.keepwell.focus.Focus
import app.keepwell.audio.Audio
import app.keepwell.audio.Cues
import app.keepwell.audio.Mood
import app.keepwell.audio.Sfx
import app.keepwell.core.Kind
import app.keepwell.stage.Stage
import org.godotengine.godot.utils.ProcessPhoenix
import app.keepwell.ui.ArmyScreen
import app.keepwell.ui.BattleScreen
import app.keepwell.ui.BuildSheet
import app.keepwell.ui.CampaignScreen
import app.keepwell.ui.Celebrations
import app.keepwell.ui.NewsCard
import app.keepwell.ui.LocalVeil
import app.keepwell.ui.Veil
import app.keepwell.ui.VeilLayer
import app.keepwell.ui.Draft
import app.keepwell.ui.EditorSheet
import app.keepwell.ui.FocusScreen
import app.keepwell.ui.GameViewModel
import app.keepwell.ui.ChronicleSheet
import app.keepwell.ui.EveningSheet
import app.keepwell.ui.GrowthSheet
import app.keepwell.ui.KeepwellTheme
import app.keepwell.ui.kit.FlightLayer
import app.keepwell.ui.kit.NoticeHost
import app.keepwell.ui.kit.NoticeTop
import app.keepwell.ui.kit.Notices
import app.keepwell.ui.kit.ProvideNotices
import app.keepwell.ui.kit.FramedPanel
import app.keepwell.ui.kit.GhostButton
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwMotion
import app.keepwell.ui.kit.kwClickable
import app.keepwell.ui.kit.kwReducedMotion
import app.keepwell.ui.Overlays
import app.keepwell.ui.SelectionSheet
import app.keepwell.ui.SoundSheet
import app.keepwell.ui.ScreenTimeSheet
import app.keepwell.ui.AppPickerSheet
import app.keepwell.ui.TodaySheet
import app.keepwell.ui.TraderSheet
import app.keepwell.ui.VillageScreen
import app.keepwell.ui.TrapSheet
import app.keepwell.ui.KeepsakeSheet
import app.keepwell.ui.CairnSheet
import app.keepwell.ui.UrgeSheet
import app.keepwell.ui.WallSheet
import app.keepwell.ui.HabitTip
import app.keepwell.ui.MapCard
import app.keepwell.ui.MomentLayer
import app.keepwell.ui.TourLayer
import app.keepwell.ui.GiftLayer
import app.keepwell.ui.FriendsSheet
import app.keepwell.core.Defence
import app.keepwell.core.Habit
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableIntStateOf
import app.keepwell.ui.momentBuild
import app.keepwell.ui.TourScreen
import app.keepwell.ui.WelcomeScreen
import app.keepwell.ui.kit.CoachTargets
import app.keepwell.ui.kit.ProvideCoachTargets
import app.keepwell.core.Tour
import kotlinx.coroutines.launch
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import android.graphics.Color
import androidx.activity.SystemBarStyle
import app.keepwell.ui.GameUi

class MainActivity : FragmentActivity() {
    private val vm: GameViewModel by viewModels()

    /** The app has composed its screens, so any 3D view they show has opened its layer. */
    @Volatile private var shown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // Godot runs once per process, so a second activity in a living process would show a black
        // village. The manifest takes most changes itself; for the rest (a new theme overlay, say)
        // the app starts again in a fresh process, from the save.
        if (Stage.started) {
            super.onCreate(null)
            ProcessPhoenix.triggerRebirth(this)
            return
        }
        super.onCreate(savedInstanceState)
        // Back in the village leaves the app as Home does. Finished, it would have to start cold.
        // Every BackHandler of the screens is added later and goes first.
        onBackPressedDispatcher.addCallback(this) { moveTaskToBack(true) }
        // Dark status bar icons in dark mode too: the village and the map are pale at the top.
        // The dark screens turn them light while they show (ui/SystemBars.kt).
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT))
        // Godot draws under the Compose UI, which is transparent wherever a scene should show.
        val stage = FragmentContainerView(this).apply { id = R.id.stage }
        val ui = ComposeView(this).apply { setContent { KeepwellTheme { App(vm, onShown = { shown = true }) } } }
        setContentView(FrameLayout(this).apply { addView(stage); addView(ui) })
        if (savedInstanceState == null) supportFragmentManager.beginTransaction().replace(stage.id, Stage()).commitNow()
        holdSplash()
        Audio.init(this)
        lifecycle.addObserver(
            LifecycleEventObserver { _, e ->
                when (e) {
                    Lifecycle.Event.ON_START -> { Focus.appVisible = true; Audio.resume(); vm.onAppStart() }
                    Lifecycle.Event.ON_STOP -> {
                        Focus.appVisible = false
                        // Nothing plays while the app is out of sight, even for a turn of the screen.
                        Audio.pause()
                        // A configuration change stops and restarts the activity without anyone leaving.
                        if (!isChangingConfigurations) vm.onAppStop(screenOn = getSystemService(PowerManager::class.java).isInteractive)
                    }
                    else -> {}
                }
            },
        )
        // While a session runs, waking the phone shows the app over the lock screen. Leaving from
        // there stops the activity with the screen on, which ends the session early.
        lifecycleScope.launch { snapshotFlow { vm.focusSecondsLeft != null }.collect { setShowWhenLocked(it) } }
    }

    /**
     * Keeps the lantern splash up until Godot has drawn the village, so the launch goes from the
     * splash straight to the village. The window skips its draws until then. A tab without a 3D
     * view (the app may come back on one) has nothing to wait for, and a stuck engine lets the app
     * show after [SPLASH_LIMIT_MS] anyway.
     */
    private fun holdSplash() {
        val content = findViewById<View>(android.R.id.content)
        val until = SystemClock.uptimeMillis() + SPLASH_LIMIT_MS
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                val ready = Stage.drawn || (shown && Feed.isEmpty())
                if (!ready && SystemClock.uptimeMillis() < until) return false
                content.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
    }

    private companion object {
        const val SPLASH_LIMIT_MS = 20_000L
    }
}

/** How long a keep plays out before the gift it brought comes up. */
private const val GIFT_AFTER_MS = 1700L

/** The full screens. Everything else is a sheet over the village. */
private enum class Screen { Village, Focus, Army, Campaign }

@Composable
private fun App(vm: GameViewModel, onShown: () -> Unit) {
    // The save loads in a few milliseconds; until then the window background shows and no
    // screen can act on an empty state.
    if (!vm.loaded) return
    SideEffect(onShown)
    var screen by rememberSaveable { mutableStateOf(Screen.Village) }
    val notices = remember { Notices() }
    val overlays = remember { Overlays() }
    // The last draft, building and wall stay composed while their sheets slide away.
    var lastDraft by remember { mutableStateOf<Draft?>(null) }
    overlays.editing?.let { lastDraft = it }
    var lastBuilding by remember { mutableStateOf<Int?>(null) }
    vm.selected?.let { lastBuilding = it }
    var lastWall by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    vm.selectedWall?.let { lastWall = it }
    var lastTrap by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    vm.selectedTrap?.let { lastTrap = it }
    var lastKeepsake by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // Urge on a quit habit starts its timer, or shows the one that runs, over whatever sheet is open.
    val urge: (String) -> Unit = { id -> vm.startUrge(id); overlays.urge = vm.state.urge?.habit ?: id }
    vm.selectedKeepsake?.let { lastKeepsake = it }
    var lastHint by remember { mutableStateOf<String?>(null) }
    vm.hintMessage?.let { lastHint = it }

    LaunchedEffect(vm.notice) {
        vm.notice?.let { notices.show(it); vm.notice = null }
    }
    // The new day's yield waits for the notice of the action that began the day.
    LaunchedEffect(vm.dayNotice) {
        vm.dayNotice?.let { notices.later(it); vm.dayNotice = null }
    }
    // The music and the beds follow what is on screen.
    val fight = vm.fight
    val mood = when {
        fight != null -> Cues.battleMood(fight.battle, defence = fight.target == null)
        screen == Screen.Focus -> Mood.Focus
        screen == Screen.Campaign -> Mood.Map
        vm.state.habits.isEmpty() -> Mood.Welcome
        else -> Mood.Village
    }
    val forge = vm.state.buildings.any { it.kind == Kind.Forge }
    val beds = Cues.beds(mood, vm.timeOfDay.hour, forge, building = vm.state.sites.isNotEmpty())
    SideEffect { Audio.mood(mood); Audio.ambience(beds) }
    LaunchedEffect(overlays.trading) { if (overlays.trading) Audio.play(Sfx.TraderBell) }
    val veil = remember { Veil() }
    val reduced = kwReducedMotion()
    val scope = rememberCoroutineScope()
    // The village and the map are both Godot scenes, so a move between them passes through cloud:
    // the camera climbs to the map and sinks back to the village.
    fun go(to: Screen) {
        if (screen == Screen.Campaign || to == Screen.Campaign) scope.launch { veil.across(reduced, up = to == Screen.Campaign) { screen = to } }
        else screen = to
    }
    BackHandler(enabled = screen != Screen.Village && vm.fight == null) { go(Screen.Village) }
    // A battle closed over the map passes through the cloud too, climbing from the field to the map:
    // Godot puts the map back while it hides the window, which showed a blank sky for a moment
    // (longer when a won place's landmark had to load).
    val battleUi = remember(vm, reduced) {
        object : GameUi by vm {
            override fun closeFight() {
                if (screen == Screen.Campaign) scope.launch { veil.across(reduced, up = true) { vm.closeFight() } } else vm.closeFight()
            }
        }
    }
    BackHandler(enabled = vm.placing != null) { vm.placing = null }
    BackHandler(enabled = vm.wallDraft != null) { vm.wallDraft = null }
    BackHandler(enabled = vm.trapping != null) { vm.trapping = null }

    val targets = remember { CoachTargets() }
    val home = { go(Screen.Village) }
    val map = { go(Screen.Campaign) }
    val focus = { overlays.today = false; screen = Screen.Focus }
    val army = { go(Screen.Army) }
    CompositionLocalProvider(LocalVeil provides veil) { ProvideNotices(notices) { ProvideCoachTargets(targets) { FlightLayer {
        // A battle draws its own scene over everything; the app under it is hidden but stays composed.
        // The controls fade out as the veil comes in: the camera moves under them, and labels on
        // the scene would slide off what they name.
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (vm.fight == null) 1f - (veil.cover / 0.6f).coerceAtMost(1f) else 0f }) {
            // Godot draws every screen's scene under this window, so the window lets it through.
            Box(Modifier.fillMaxSize()) {
                AnimatedContent(
                    screen,
                    transitionSpec = {
                        // A move to or from the map already passes through the veil, so it swaps at once.
                        if (initialState == Screen.Campaign || targetState == Screen.Campaign) EnterTransition.None togetherWith ExitTransition.None
                        else fadeIn(KwMotion.enter(KwMotion.Slow)) togetherWith fadeOut(KwMotion.exit(KwMotion.Base))
                    },
                    label = "screen",
                ) { t ->
                    when (t) {
                        Screen.Village -> VillageScreen(vm, overlays, onArmy = army, onFocus = focus, onBattle = map)
                        Screen.Focus -> FocusScreen(vm, onBack = home, onBuild = { overlays.building = true; go(Screen.Village) }, onTrain = army)
                        Screen.Army -> ArmyScreen(vm, onClose = home)
                        // With no troops the defence is all there is to do, so the map opens on it.
                        Screen.Campaign -> CampaignScreen(
                            vm, onBack = home, onArmy = army,
                            card = if (Defence.waits(vm.state, vm.today) && vm.state.army.isEmpty()) MapCard.Home else MapCard.Place,
                        )
                    }
                }
            }
            TodaySheet(
                vm, overlays.today, overlays.todayTab, { overlays.todayTab = it },
                onClose = { overlays.today = false },
                onEdit = { overlays.editing = it },
                onFocus = focus,
                onTrader = { overlays.today = false; overlays.trading = true },
                onBuild = { overlays.today = false; overlays.building = true },
                onTrain = { overlays.today = false; army() },
                onUrge = urge,
            )
            BuildSheet(vm, overlays.building, overlays.buildTab, { overlays.buildTab = it }, next = momentBuild(vm.moment), onClose = { overlays.building = false })
            SelectionSheet(
                vm, lastBuilding, vm.selected != null, onClose = { vm.selected = null },
                onFocus = { vm.selected = null; overlays.todayTab = 1; overlays.today = true },
                onTrader = { overlays.trading = true },
            )
            TraderSheet(vm, overlays.trading, onClose = { overlays.trading = false })
            SoundSheet(vm, overlays.sound, onClose = { overlays.sound = false }, onScreenTime = { overlays.sound = false; overlays.screen = true })
            ScreenTimeSheet(
                vm.screen, vm.state.habits.size, vm.today, overlays.screen,
                onClose = { overlays.screen = false }, onPick = { overlays.apps = true },
            )
            AppPickerSheet(vm.screen, vm.today, overlays.apps, onClose = { overlays.apps = false })
            GrowthSheet(vm, overlays.growth, onEdit = { overlays.editing = it }, onClose = { overlays.growth = false })
            ChronicleSheet(vm.chronicle, onClose = vm::closeChronicle)
            EveningSheet(
                vm.evening, overlays.evening,
                onClose = { overlays.evening = false; vm.closeEvening() },
                onToday = { overlays.evening = false; vm.closeEvening(); overlays.todayTab = 0; overlays.today = true },
                onBattle = { overlays.evening = false; vm.closeEvening(); map() },
                onCollect = vm::collect,
                onNotToday = vm::confirmQuit,
                onSlip = vm::slipQuit,
            )
            WallSheet(vm, lastWall, vm.selectedWall != null, onClose = { vm.selectedWall = null })
            TrapSheet(vm, lastTrap, vm.selectedTrap != null, onClose = { vm.selectedTrap = null })
            KeepsakeSheet(vm, lastKeepsake, vm.selectedKeepsake != null, onClose = { vm.selectedKeepsake = null })
            CairnSheet(vm, vm.selectedCairn, vm.selectedCairn != null, onClose = { vm.selectedCairn = null }, onUrge = urge)
            UrgeSheet(vm, overlays.urge, overlays.urge != null, onClose = { overlays.urge = null })
            EditorSheet(
                visible = overlays.editing != null,
                start = lastDraft,
                today = vm.today,
                cues = vm.state.habits.mapNotNull { it.routine }.distinct(),
                onSaveHabit = { vm.saveHabit(it); overlays.editing = null },
                onSaveQuit = { h, fresh -> vm.saveQuit(h, fresh); overlays.editing = null },
                habits = vm.state.habits,
                onDelete = { vm.deleteHabit(it.id); overlays.editing = null },
                // Closing the editor drops a harder version the owner was writing.
                onClose = { overlays.editing = null; vm.growing = null },
                tip = if (vm.state.tour == Tour.Habit) { { HabitTip() } } else null,
                short = vm.state.tour == Tour.Habit,
                pushed = overlays.today,
            )
            if (vm.state.tour == Tour.Welcome) {
                WelcomeScreen(
                    onStart = vm::begin,
                    onOwn = {
                        vm.tourNext()
                        overlays.editing = Draft.HabitDraft(Habit(vm.newId(), ""), isNew = true)
                    },
                )
            } else {
                val on = when (screen) {
                    Screen.Village -> TourScreen.Village
                    Screen.Army -> TourScreen.Army
                    Screen.Campaign -> TourScreen.Campaign
                    Screen.Focus -> TourScreen.Other
                }
                TourLayer(vm, overlays, on, onNewHabit = { overlays.editing = Draft.HabitDraft(Habit(vm.newId(), ""), isNew = true) })
                MomentLayer(vm, overlays, on, vm.moment, onShown = vm::showMoment, onDone = vm::closeMoment)
            }
            FriendsSheet(vm, overlays.friends, onClose = { overlays.friends = false })
            // A gift that comes while the owner looks opens the layer itself, once the keep has had its
            // moment. During the tour the box is pointed out instead, so its place is learned.
            var won by remember { mutableIntStateOf(vm.state.gifts.won) }
            LaunchedEffect(vm.state.gifts.won) {
                val fresh = vm.state.gifts.won > won
                won = vm.state.gifts.won
                if (!fresh || vm.state.tour != Tour.Done) return@LaunchedEffect
                delay(GIFT_AFTER_MS)
                overlays.today = false
                overlays.gift = true
            }
            GiftLayer(vm, overlays.gift, onClose = { overlays.gift = false })
            Celebrations(vm)
            NewsCard(vm.news, onClose = vm::closeNews)
        }
        vm.fight?.let { f ->
            BattleScreen(battleUi, f, back = if (screen == Screen.Campaign) "Back to the map" else "Back to the village")
        }
        // Over the battle, so the cloud rolls in over its result before the map comes back.
        VeilLayer(veil)
        // One-time system hints stay visible in their own dismissible banner so snackbars never overwrite them.
        AnimatedVisibility(
            visible = vm.hintMessage != null && vm.fight == null && !overlays.gift && vm.present == null,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp, start = 16.dp, end = 16.dp),
            enter = fadeIn(KwMotion.enter(KwMotion.Base)) + slideInVertically(KwMotion.enter(KwMotion.Base)) { -it / 2 },
            exit = fadeOut(KwMotion.exit(KwMotion.Fast)) + slideOutVertically(KwMotion.exit(KwMotion.Fast)) { -it / 2 },
        ) {
            lastHint?.let { HintBanner(it, onDismiss = { vm.hintMessage = null }) }
        }
        // Notices sit just under the HUD's top row: below the storage chips, clear of the profile
        // and of a sheet's header.
        NoticeHost(notices, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = NoticeTop, start = 16.dp, end = 16.dp))
    } } } }
}

/** A dismissible card for one-time system hints, separate from transient snackbars. */
@Composable
private fun HintBanner(text: String, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    FramedPanel(
        modifier.fillMaxWidth().kwClickable(onClickLabel = "Dismiss", onClick = onDismiss),
        contentPadding = 14.dp,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(text, Modifier.weight(1f), style = Kw.type.body.copy(color = KwColors.Ink))
            GhostButton("OK", onClick = onDismiss, color = KwColors.CoralDeep)
        }
    }
}
