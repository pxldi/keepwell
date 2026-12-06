package app.keepwell.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.keepwell.audio.Audio
import app.keepwell.audio.AudioSettings
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import app.keepwell.ui.kit.Chevron
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwStepper
import app.keepwell.ui.kit.KwToggle
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.rowCard

/**
 * The settings, opened from the Hearth's medallion: the way to the screen lock, then music,
 * effects and ambience levels, a mute, and the credits for the sound.
 */
@Composable
fun SoundSheet(visible: Boolean, onClose: () -> Unit, onScreenTime: () -> Unit = {}) {
    val s = Audio.settings
    Sheet(visible, onClose, "Settings") {
        Spacer(Modifier.height(12.dp))
        TapRow(onScreenTime, clickLabel = "Open the screen time settings", vertical = 8.dp) {
            Medal(KwIcon.Lock, 40.dp)
            RowText("Screen time", "Lock distracting apps until habits are kept", Modifier.weight(1f))
            Chevron()
        }
        SectionLabel("Sound")
        Row(Modifier.fillMaxWidth().rowCard().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText("Mute", style = Kw.type.title.copy(color = KwColors.Ink))
                BasicText("Effects also stay quiet while the phone is on silent.", style = Kw.type.body.copy(color = KwColors.InkSoft))
            }
            KwToggle(s.muted, { Audio.update(s.copy(muted = it)) })
        }
        SectionLabel("Levels")
        Level("Music", s.music) { Audio.update(s.copy(music = it)) }
        Level("Effects", s.effects) { Audio.update(s.copy(effects = it)) }
        Level("Ambience", s.ambience) { Audio.update(s.copy(ambience = it)) }
        SectionLabel("Credits")
        BasicText(
            "Music by pegonthetrack & ELVGames. Victory fanfare by n2p5 (CC BY 4.0, modified). " +
                "Other sounds from BigSoundBank and Freesound under CC0; the full list is in the app's sources.",
            Modifier.padding(horizontal = 6.dp, vertical = 6.dp).padding(bottom = 24.dp),
            style = Kw.type.body.copy(color = KwColors.InkSoft),
        )
    }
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
