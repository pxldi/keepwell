package app.keepwell

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import app.keepwell.stage.Feed
import app.keepwell.stage.Stage
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import app.keepwell.ui.FocusScreen
import app.keepwell.ui.VillageScreen
import app.keepwell.ui.ArmyScreen
import app.keepwell.ui.CampaignScreen
import app.keepwell.ui.BattleScreen
import app.keepwell.ui.BuildSheet
import app.keepwell.ui.BuildingCard
import app.keepwell.ui.SiteCard
import app.keepwell.ui.TraderSheet
import app.keepwell.ui.GrowthSheet
import app.keepwell.ui.WallCard
import app.keepwell.ui.Overlays
import app.keepwell.ui.GameViewModel
import app.keepwell.ui.Glass
import app.keepwell.ui.KeepwellTheme
import app.keepwell.ui.Glyph
import app.keepwell.ui.GlyphKind
import app.keepwell.ui.Draft
import app.keepwell.ui.EditorContent
import app.keepwell.ui.GlassSheet
import app.keepwell.ui.GroundGradient
import app.keepwell.ui.LocalHaze
import app.keepwell.ui.pane
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.rememberHazeState
import android.os.PowerManager
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import app.keepwell.focus.Focus
import kotlinx.coroutines.launch
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver

class MainActivity : FragmentActivity() {
    private val vm: GameViewModel by viewModels()

    /** The app has composed its screens, so any 3D view they show has opened its layer. */
    @Volatile private var shown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Godot draws under the Compose UI, which is transparent wherever a scene should show.
        val stage = FragmentContainerView(this).apply { id = R.id.stage }
        val ui = ComposeView(this).apply { setContent { KeepwellTheme { App(vm, onShown = { shown = true }) } } }
        setContentView(FrameLayout(this).apply { addView(stage); addView(ui) })
        if (savedInstanceState == null) supportFragmentManager.beginTransaction().replace(stage.id, Stage()).commitNow()
        holdSplash()
        lifecycle.addObserver(
            LifecycleEventObserver { _, e ->
                when (e) {
                    Lifecycle.Event.ON_START -> { Focus.appVisible = true; vm.onAppStart() }
                    Lifecycle.Event.ON_STOP -> {
                        Focus.appVisible = false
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

private enum class Tab(val label: String, val glyph: GlyphKind) {
    Village("Village", GlyphKind.Village), Focus("Focus", GlyphKind.Focus), Army("Army", GlyphKind.Army), Campaign("Campaign", GlyphKind.Campaign)
}

@Composable
private fun App(vm: GameViewModel, onShown: () -> Unit) {
    // The save loads in a few milliseconds; until then the window background shows and no
    // screen can act on an empty state.
    if (!vm.loaded) return
    SideEffect(onShown)
    var tab by rememberSaveable { mutableStateOf(Tab.Village) }
    val snackbar = remember { SnackbarHostState() }
    val haze = rememberHazeState()
    val overlays = remember { Overlays() }
    // The last draft and building stay composed while their sheets slide away.
    var lastDraft by remember { mutableStateOf<Draft?>(null) }
    overlays.editing?.let { lastDraft = it }
    var lastBuilding by remember { mutableStateOf<Int?>(null) }
    vm.selected?.let { lastBuilding = it }
    var lastWall by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    vm.selectedWall?.let { lastWall = it }

    LaunchedEffect(vm.message) {
        vm.message?.let { snackbar.showSnackbar(it); vm.message = null }
    }
    LaunchedEffect(vm.dayMessage) {
        vm.dayMessage?.let { snackbar.showSnackbar(it); vm.dayMessage = null }
    }
    BackHandler(enabled = tab != Tab.Village && vm.fight == null) { tab = Tab.Village }
    BackHandler(enabled = vm.placing != null) { vm.placing = null }

    // Keepwell is dark only; the glass takes its light or dark response from uiMode, so it is
    // told night here whatever the phone is set to.
    val base = LocalConfiguration.current
    val night = remember(base) {
        Configuration(base).apply { uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES }
    }
    // Godot draws the 3D scenes under this window, so the tabs that show one let it through.
    val see = tab != Tab.Campaign
    CompositionLocalProvider(LocalHaze provides haze, LocalConfiguration provides night) { Box(Modifier.fillMaxSize()) {
        // A battle draws its own scene over everything; the app under it is hidden but stays composed.
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (vm.fight == null) 1f else 0f }) {
            Scaffold(
                containerColor = if (see) Color.Transparent else Glass.Deep,
                bottomBar = {
                    if (vm.placing == null) NavigationBar(Modifier.pane(RoundedCornerShape(0.dp), tint = Glass.Deep.copy(alpha = 0.6f)), containerColor = Color.Transparent, tonalElevation = 0.dp) {
                        Tab.entries.forEach { t ->
                            NavigationBarItem(
                                selected = tab == t,
                                onClick = { tab = t },
                                icon = { Glyph(t.glyph, if (tab == t) Glass.Moss else Glass.Muted) },
                                label = { Text(t.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedTextColor = Glass.Moss,
                                    unselectedTextColor = Glass.Muted,
                                    indicatorColor = Glass.Moss.copy(alpha = 0.16f),
                                ),
                            )
                        }
                    }
                },
            ) { pad ->
                Box(if (see) Modifier.fillMaxSize() else Modifier.fillMaxSize().background(GroundGradient)) {
                    AnimatedContent(tab, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) }, label = "tab") { t ->
                        when (t) {
                            Tab.Village -> VillageScreen(vm, insets = pad, overlays = overlays)
                            Tab.Focus -> FocusScreen(vm, insets = pad)
                            Tab.Army -> ArmyScreen(vm, insets = pad)
                            Tab.Campaign -> CampaignScreen(vm, insets = pad)
                        }
                    }
                }
            }
            GlassSheet(visible = overlays.editing != null, onDismiss = { overlays.editing = null; vm.growing = null }) {
                lastDraft?.let { d ->
                    EditorContent(
                        start = d,
                        newId = vm::newId,
                        onSaveHabit = { vm.saveHabit(it); overlays.editing = null },
                        onSaveTask = { vm.saveTask(it); overlays.editing = null },
                        onDelete = { del ->
                            when (del) {
                                is Draft.HabitDraft -> vm.deleteHabit(del.habit.id)
                                is Draft.TaskDraft -> vm.deleteTask(del.task.id)
                            }
                            overlays.editing = null
                        },
                    )
                }
            }
            GlassSheet(visible = overlays.building, onDismiss = { overlays.building = false }) {
                BuildSheet(vm, onClose = { overlays.building = false })
            }
            GlassSheet(visible = overlays.growth, onDismiss = { overlays.growth = false }) {
                GrowthSheet(vm, onEdit = { overlays.editing = it }, onClose = { overlays.growth = false })
            }
            GlassSheet(visible = overlays.trading, onDismiss = { overlays.trading = false }) {
                TraderSheet(vm)
            }
            GlassSheet(visible = vm.selected != null, onDismiss = { vm.selected = null }) {
                val b = vm.state.buildings.firstOrNull { it.id == lastBuilding }
                val c = vm.state.sites.firstOrNull { it.id == lastBuilding && !it.upgrade }
                when {
                    b != null -> BuildingCard(vm, b, onClose = { vm.selected = null })
                    c != null -> SiteCard(vm, c, onFocus = { vm.selected = null; tab = Tab.Focus })
                }
            }
            GlassSheet(visible = vm.selectedWall != null, onDismiss = { vm.selectedWall = null }) {
                lastWall?.let { (x, z) -> WallCard(vm, x, z, onClose = { vm.selectedWall = null }) }
            }
        }
        vm.fight?.let { BattleScreen(vm, it) }
        // Messages sit under the header. Material's Snackbar would draw its own surface inside
        // the pane, so the message is set directly.
        SnackbarHost(snackbar, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 112.dp)) {
            Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().pane(RoundedCornerShape(18.dp)).padding(horizontal = 20.dp, vertical = 16.dp)) {
                Text(it.visuals.message, style = MaterialTheme.typography.bodyMedium, color = Glass.Ink)
            }
        }
    } }
}
