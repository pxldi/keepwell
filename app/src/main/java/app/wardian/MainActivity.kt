package app.wardian

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import app.wardian.ui.FocusScreen
import app.wardian.ui.GameViewModel
import app.wardian.ui.Glass
import app.wardian.ui.WardianTheme
import app.wardian.ui.Glyph
import app.wardian.ui.GlyphKind
import app.wardian.ui.GroundGradient
import app.wardian.ui.LocalHaze
import app.wardian.ui.pane
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.rememberHazeState
import app.wardian.ui.RubReveal
import app.wardian.ui.ShelfScreen
import app.wardian.ui.VesselScreen
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { WardianTheme { App(vm) } }
    }
}

private enum class Tab(val label: String, val glyph: GlyphKind) {
    Jar("Jar", GlyphKind.Jar), Focus("Focus", GlyphKind.Focus), Glasshouse("Glasshouse", GlyphKind.Glasshouse)
}

@Composable
private fun App(vm: GameViewModel) {
    // The save loads in a few milliseconds; until then the window background shows and no
    // screen can act on an empty state.
    if (!vm.loaded) return
    // One Filament engine for every screen: each SceneView would otherwise build its own.
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    var tab by rememberSaveable { mutableStateOf(Tab.Jar) }
    val snackbar = remember { SnackbarHostState() }
    val haze = rememberHazeState()

    LaunchedEffect(vm.message) {
        vm.message?.let { snackbar.showSnackbar(it); vm.message = null }
    }
    BackHandler(enabled = tab != Tab.Jar) { tab = Tab.Jar }

    // The reveal covers the navigation bar too: it is modal until the item is planted.
    // Wardian is dark only; the glass takes its light or dark response from uiMode, so it is
    // told night here whatever the phone is set to.
    val base = LocalConfiguration.current
    val night = remember(base) {
        Configuration(base).apply { uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES }
    }
    CompositionLocalProvider(LocalHaze provides haze, LocalConfiguration provides night) { Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Glass.Deep,
            snackbarHost = {
                // Material's Snackbar draws its own surface inside the pane, so the message is set directly.
                // On the Jar tab it sits above the Start pill, so a message never hides the step button.
                SnackbarHost(snackbar, Modifier.padding(bottom = if (tab == Tab.Jar) 84.dp else 0.dp)) {
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().pane(RoundedCornerShape(18.dp)).padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text(it.visuals.message, style = MaterialTheme.typography.bodyMedium, color = Glass.Ink)
                    }
                }
            },
            bottomBar = {
                // Glass over the world: on the Jar screen the scene runs on behind it.
                NavigationBar(Modifier.pane(RoundedCornerShape(0.dp), tint = Glass.Deep.copy(alpha = 0.6f)), containerColor = Color.Transparent, tonalElevation = 0.dp) {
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
            Box(
                Modifier.fillMaxSize()
                    .background(GroundGradient),
            ) {
                AnimatedContent(tab, transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) }, label = "tab") { t ->
                    when (t) {
                        Tab.Jar -> VesselScreen(vm, engine, modelLoader, insets = pad)
                        Tab.Focus -> FocusScreen(vm, engine, modelLoader, Modifier.padding(pad))
                        Tab.Glasshouse -> ShelfScreen(engine, modelLoader, onOpenJar = { tab = Tab.Jar }, modifier = Modifier.padding(pad))
                    }
                }
            }
        }
        vm.pending?.let { RubReveal(it, engine, modelLoader, onPlant = vm::plant) }
    } }
}
