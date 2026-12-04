package app.keepwell.ui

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.content.pm.PackageManager
import com.google.android.filament.Engine
import io.github.sceneview.loaders.ModelLoader

/**
 * The timer is the condensation: the glass fogs up as the session runs. Switching to another app
 * ends the session early (half the minutes, the companions curl up); locking the phone does not.
 * Nothing earned is taken away.
 */
@Composable
fun FocusScreen(vm: GameViewModel, engine: Engine, modelLoader: ModelLoader, insets: PaddingValues, modifier: Modifier = Modifier) {
    val left = vm.focusSecondsLeft
    val running = left != null
    val total = vm.focusMinutes * 60
    val progress = if (left == null) 0f else 1f - left.toFloat() / total

    // The countdown notification needs this. A no still lets the session run, with no notification.
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.startFocus() }
    val closeLid = {
        val granted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (granted) vm.startFocus() else ask.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Box(modifier.fillMaxSize()) {
    World {
        JarStage(insets) { _ ->
            VesselScene(engine, modelLoader, vm.state.world, vm.state.mood, Modifier.fillMaxSize().pixelated(), critters = vm.state.critters)
            Fog(density = progress * 0.95f, interactive = false, onWiped = {}, modifier = Modifier.fillMaxSize().pixelated(rim = false))
        }
    }
    Column(Modifier.fillMaxSize().padding(top = insets.calculateTopPadding(), bottom = insets.calculateBottomPadding())) {
        Column(Modifier.padding(start = 24.dp, top = 14.dp, end = 24.dp)) {
            Text(if (running) "Holding the lid shut" else "Focus", style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
            Text(
                if (running) "Lock the phone if you like. Switching apps ends the session early." else "The glass fogs up while you work. 1 dew a minute, +20% if you finish.",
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
                    .background(Glass.Moss).clickable(role = Role.Button, onClick = closeLid),
                contentAlignment = Alignment.Center,
            ) { Text("Close the lid · ${vm.focusPlanned} min", style = MaterialTheme.typography.labelLarge, color = Glass.OnMoss) }
        } else {
            Box(
                Modifier.align(Alignment.CenterHorizontally).height(56.dp).pane(RoundedCornerShape(28.dp))
                    .clickable(role = Role.Button) { vm.leaveFocus() }.padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Leave early", style = MaterialTheme.typography.titleMedium, color = Glass.Ink) }
        }
        Spacer(Modifier.height(14.dp))
    }
    }
}
