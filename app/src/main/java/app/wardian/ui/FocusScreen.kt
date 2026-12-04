package app.wardian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.filament.Engine
import io.github.sceneview.loaders.ModelLoader

/**
 * The timer is the condensation: the glass fogs up as the session runs. Leaving the app ends
 * the session early (half the minutes, the isopod curls up); nothing earned is taken away.
 */
@Composable
fun FocusScreen(vm: GameViewModel, engine: Engine, modelLoader: ModelLoader, insets: PaddingValues, modifier: Modifier = Modifier) {
    val left = vm.focusSecondsLeft
    val running = left != null
    val total = vm.focusPlanned * 60
    val progress = if (left == null) 0f else 1f - left.toFloat() / total

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val runningNow = rememberUpdatedState(running)
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP && runningNow.value) vm.endFocus(early = true) }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    Box(modifier.fillMaxSize()) {
    World {
        JarStage(insets) { _ ->
            VesselScene(engine, modelLoader, vm.state.world, vm.state.mood, Modifier.fillMaxSize().pixelated())
            Fog(density = progress * 0.95f, interactive = false, onWiped = {}, modifier = Modifier.fillMaxSize().pixelated(rim = false))
        }
    }
    Column(Modifier.fillMaxSize().padding(top = insets.calculateTopPadding(), bottom = insets.calculateBottomPadding())) {
        Column(Modifier.padding(start = 24.dp, top = 14.dp, end = 24.dp)) {
            Text(if (running) "Holding the lid shut" else "Focus", style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
            Text(
                if (running) "Leave the app and the session ends early." else "The glass fogs up while you work. 1 dew a minute, +20% if you finish.",
                style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
            )
        }
        Spacer(Modifier.weight(1f))
        if (running) {
            Text(
                "%d:%02d".format(left / 60, left % 60),
                style = MaterialTheme.typography.displaySmall,
                color = Glass.Ink,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp),
            )
        }
        if (!running) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 25, 50).forEach { m ->
                    val on = vm.focusPlanned == m
                    Box(
                        Modifier.weight(1f).height(52.dp)
                            .pane(RoundedCornerShape(26.dp), tint = if (on) Glass.Slate.copy(alpha = 0.7f) else null)
                            .clickable(role = Role.RadioButton, onClickLabel = "$m minutes") { vm.focusPlanned = m },
                        contentAlignment = Alignment.Center,
                    ) { Text(if (m == 1) "1 min (demo)" else "$m min", style = MaterialTheme.typography.titleSmall, color = Glass.Ink) }
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(68.dp).clip(RoundedCornerShape(34.dp))
                    .background(Glass.Moss).clickable(role = Role.Button, onClick = vm::startFocus),
                contentAlignment = Alignment.Center,
            ) { Text("Close the lid · ${vm.focusPlanned} min", style = MaterialTheme.typography.labelLarge, color = Glass.OnMoss) }
        } else {
            Box(
                Modifier.align(Alignment.CenterHorizontally).height(56.dp).pane(RoundedCornerShape(28.dp))
                    .clickable(role = Role.Button) { vm.endFocus(early = true) }.padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Leave early", style = MaterialTheme.typography.titleMedium, color = Glass.Ink) }
        }
        Spacer(Modifier.height(14.dp))
    }
    }
}
