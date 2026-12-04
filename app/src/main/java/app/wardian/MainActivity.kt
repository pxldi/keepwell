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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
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

    LaunchedEffect(vm.message) {
        vm.message?.let { snackbar.showSnackbar(it); vm.message = null }
    }
    BackHandler(enabled = tab != Tab.Jar) { tab = Tab.Jar }

    // The reveal covers the navigation bar too: it is modal until the item is planted.
    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Glass.Deep,
            snackbarHost = {
                SnackbarHost(snackbar) { Snackbar(it, containerColor = Glass.Air, contentColor = Glass.Ink) }
            },
            bottomBar = {
                NavigationBar(containerColor = Glass.Deep, tonalElevation = androidx.compose.ui.unit.Dp(0f)) {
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
                    .background(Brush.radialGradient(listOf(Glass.Air, Glass.Ground, Glass.Deep), radius = 1500f))
                    .padding(pad),
            ) {
                AnimatedContent(tab, transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) }, label = "tab") { t ->
                    when (t) {
                        Tab.Jar -> VesselScreen(vm, engine, modelLoader)
                        Tab.Focus -> FocusScreen(vm, engine, modelLoader)
                        Tab.Glasshouse -> ShelfScreen(engine, modelLoader, onOpenJar = { tab = Tab.Jar })
                    }
                }
            }
        }
        vm.pending?.let { RubReveal(it, engine, modelLoader, onPlant = vm::plant) }
    }
}
