package app.keepwell.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.keepwell.BuildConfig
import app.keepwell.audio.Audio
import app.keepwell.audio.AudioSettings
import app.keepwell.core.Rhythms
import app.keepwell.core.Village
import app.keepwell.ui.kit.Chevron
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwStepper
import app.keepwell.ui.kit.KwToggle
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.rowCard

/**
 * The settings, opened from the Hearth's badge: the way to the screen lock, the local sky, the
 * sound levels, the save as a file (out and back in), a new start with the tour, the credits and
 * the version.
 */
@Composable
fun SoundSheet(vm: GameUi, visible: Boolean, onClose: () -> Unit, onScreenTime: () -> Unit = {}) {
    val s = Audio.settings
    // The system's file picker: the owner chooses where a save goes and which one comes back.
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let(vm::exportSave) }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(vm::readImport) }
    var restart by remember { mutableStateOf(false) }
    Sheet(visible, onClose, "Settings") {
        Spacer(Modifier.height(12.dp))
        TapRow(onScreenTime, clickLabel = "Open the screen time settings", vertical = 8.dp) {
            Medal(KwIcon.Lock, 40.dp)
            RowText("Screen time", "Lock distracting apps until habits are kept", Modifier.weight(1f))
            Chevron()
        }
        SectionLabel("Your day")
        DayStartsRow(Rhythms.starts(vm.state), vm::setDayStarts)
        CallRow(vm.state.rhythm.call, vm::setCall)
        vm.sky?.let {
            SectionLabel("Sky")
            SkySetting(it)
        }
        SectionLabel("Sound")
        Row(Modifier.fillMaxWidth().rowCard().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                BasicText("Mute", style = Kw.type.title.copy(color = KwColors.Ink))
                BasicText("Effects also stay quiet while the phone is on silent.", style = Kw.type.body.copy(color = KwColors.InkSoft))
            }
            KwToggle(s.muted, { Audio.update(s.copy(muted = it)) })
        }
        SectionLabel("Levels")
        Level("Music", s.music) { Audio.update(s.copy(music = it)) }
        Level("Effects", s.effects) { Audio.update(s.copy(effects = it)) }
        Level("Ambience", s.ambience) { Audio.update(s.copy(ambience = it)) }
        SectionLabel("Your village")
        TapRow({ export.launch("keepwell-${vm.today}.json") }, clickLabel = "Export the save", vertical = 8.dp) {
            Medal(KwIcon.Seal, 40.dp)
            RowText("Export a save", "Write the village to a file, to keep or move", Modifier.weight(1f))
            Chevron()
        }
        Spacer(Modifier.height(8.dp))
        TapRow({ import.launch(arrayOf("application/json", "text/*", "application/octet-stream")) }, clickLabel = "Import a save", vertical = 8.dp) {
            Medal(KwIcon.Relic, 40.dp)
            RowText("Import a save", "Replace this village with one from a file", Modifier.weight(1f))
            Chevron()
        }
        Spacer(Modifier.height(8.dp))
        TapRow({ restart = true }, clickLabel = "Replay the tour", vertical = 8.dp) {
            Medal(KwIcon.Begin, 40.dp)
            RowText("Replay the tour", "Start a new village at the first step", Modifier.weight(1f))
            Chevron()
        }
        SectionLabel("Credits")
        BasicText(
            "Music by pegonthetrack & ELVGames. " +
                "Sounds from BigSoundBank and Freesound under CC0; the full list is in the app's sources.",
            Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            style = Kw.type.body.copy(color = KwColors.InkSoft),
        )
        BasicText(
            "Keepwell ${BuildConfig.VERSION_NAME}",
            Modifier.padding(horizontal = 6.dp).padding(top = 4.dp, bottom = 24.dp),
            style = Kw.type.bodySmall.copy(color = KwColors.InkFaint),
        )
    }
    if (restart) {
        Confirm(
            "Replay the tour?",
            "This starts a new village at the tour's first step. Your habits and this village are lost unless you export a save first.",
            "Start over",
            onYes = { restart = false; onClose(); vm.replayTour() },
            onNo = { restart = false },
        )
    }
    vm.pendingImport?.let { next ->
        val habits = next.habits.size
        Confirm(
            "Replace this village?",
            "The save holds ${if (habits == 1) "1 habit" else "$habits habits"} and a Hearth at level ${Village.hearth(next)}. " +
                "The village you have now is lost unless you export it first.",
            "Replace",
            onYes = { onClose(); vm.confirmImport() },
            onNo = vm::cancelImport,
        )
    }
}

/** A yes-or-no on parchment, for a step that cannot be undone. */
@Composable
private fun Confirm(title: String, text: String, yes: String, onYes: () -> Unit, onNo: () -> Unit) {
    AlertDialog(
        onDismissRequest = onNo,
        containerColor = KwColors.Page,
        title = { Text(title, color = KwColors.Ink, style = Kw.type.titleLarge) },
        text = { Text(text, color = KwColors.InkSoft, style = Kw.type.body) },
        confirmButton = { TextButton(onClick = onYes) { Text(yes, color = KwColors.CoralDeep, style = Kw.type.button) } },
        dismissButton = { TextButton(onClick = onNo) { Text("Cancel", color = KwColors.InkMuted, style = Kw.type.button) } },
    )
}

@Composable
private fun Level(label: String, step: Int, onChange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).rowCard().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(label, style = Kw.type.title.copy(color = KwColors.Ink))
        KwStepper(
            "$step",
            onDecrement = { onChange((step - 1).coerceAtLeast(0)) },
            onIncrement = { onChange((step + 1).coerceAtMost(AudioSettings.STEPS)) },
            canDecrement = step > 0,
            canIncrement = step < AudioSettings.STEPS,
        )
    }
}
