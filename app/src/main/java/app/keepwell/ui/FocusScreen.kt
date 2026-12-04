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
import app.keepwell.core.Village

/**
 * A focus session puts the builders to work: every minute is one work, with a bonus for finishing.
 * Switching to another app ends the session early at half the minutes; locking the phone does not.
 * Ten minutes or more also heals the wounded. Nothing earned is taken away.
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
    val begin = {
        val granted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (granted) vm.startFocus() else ask.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Box(modifier.fillMaxSize()) {
    World {
        VillageScene(engine, modelLoader, vm.state, Modifier.fillMaxSize(), rememberIsoCam(centre = 9f, half = 9f))
    }
    Scrims()
    Column(Modifier.fillMaxSize().padding(top = insets.calculateTopPadding(), bottom = insets.calculateBottomPadding())) {
        Column(Modifier.padding(start = 24.dp, top = 14.dp, end = 24.dp)) {
            Text(if (running) "Builders at work" else "Focus", style = MaterialTheme.typography.headlineMedium, color = Glass.Ink)
            Text(
                if (running) "Lock the phone if you like. Switching apps ends the session early, at half the work."
                else "Each minute is 1 work for your builders, +20% if you finish. ${Village.HEAL_MINUTES} minutes or more also heals the wounded.",
                style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
            )
            builderLine(vm.state, running)?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = Glass.Moss)
            }
        }
        Spacer(Modifier.weight(1f))
        if (running) {
            Text(
                "%d:%02d".format(left / 60, left % 60),
                style = MaterialTheme.typography.displaySmall,
                color = Glass.Ink,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            // How far the session has come, as a bar the width of the controls.
            Box(Modifier.padding(horizontal = 40.dp, vertical = 12.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Glass.Pane.copy(alpha = 0.15f))) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(6.dp).background(Glass.Moss))
            }
            val earned = (total - left) / 60
            Text(
                if (earned == 0) "The first work comes after a minute" else "$earned work so far",
                style = MaterialTheme.typography.bodyMedium, color = Glass.Muted,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp),
            )
        }
        if (!running) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (if (vm.debug) listOf(1, 25, 50) else listOf(10, 25, 50)).forEach { m ->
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
                    .background(Glass.Moss).clickable(role = Role.Button, onClick = begin),
                contentAlignment = Alignment.Center,
            ) { Text("Start · ${vm.focusPlanned} min", style = MaterialTheme.typography.labelLarge, color = Glass.OnMoss) }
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

/** What the builders are on and when the first site is done at focus speed, or null when idle. */
private fun builderLine(s: app.keepwell.core.GameState, running: Boolean): String? {
    val first = s.sites.minByOrNull { it.left } ?: return null
    val speed = app.keepwell.core.Village.FOCUS_BUILD_SPEED
    val ready = shortTime(app.keepwell.core.Actions.timeLeft(first, true))
    val what = if (first.upgrade) "level ${first.level} of the ${first.kind.label.lowercase()}" else "the ${first.kind.label.lowercase()}"
    val others = if (s.sites.size > 1) " ${s.sites.size - 1} more under way." else ""
    return if (running) "Builders work ${speed}× faster now: $what is ready in $ready.$others"
    else "Builders work ${speed}× faster while you focus: $what would be ready in $ready.$others"
}
