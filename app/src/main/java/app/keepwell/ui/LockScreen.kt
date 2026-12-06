package app.keepwell.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.FlameMedallion
import app.keepwell.ui.kit.FramedPanel
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwTextShadow
import app.keepwell.ui.kit.SealState
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.WaxSeal

/**
 * What shows over a locked app once the day's bank is spent: the app, the empty bank, the habits
 * still open with the minutes each would bank, and the way into Keepwell. No button lets the
 * owner through.
 */
@Composable
fun LockScreen(app: String, bankMinutes: Int, perHabit: Int, open: List<String>, onOpen: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(0f to Color(0xFF3A2416), 0.7f to Color(0xFF1A141C), 1f to Color(0xFF141016)))) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(40.dp))
            FlameMedallion(null, size = 84.dp)
            BasicText("Keepwell", Modifier.padding(top = 8.dp), style = Kw.type.hero.copy(color = KwColors.LightCream, shadow = KwTextShadow.Embossed))
            BasicText(
                "$app is locked",
                Modifier.padding(top = 18.dp),
                style = Kw.type.display.copy(color = Color(0xFFF2C98A), shadow = KwTextShadow.OnDark, textAlign = TextAlign.Center),
            )
            BasicText(
                if (bankMinutes == 0) "Nothing banked yet today." else "All $bankMinutes min banked today are used.",
                Modifier.padding(top = 6.dp),
                style = Kw.type.body.copy(color = KwColors.Soft, textAlign = TextAlign.Center),
            )
            FramedPanel(Modifier.padding(top = 22.dp).fillMaxWidth(), contentPadding = 14.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BasicText("Bank", Modifier.weight(1f), style = Kw.type.title.copy(color = KwColors.Ink))
                    BasicText("0 min", style = Kw.type.titleLarge.copy(color = KwColors.Crimson))
                }
                if (open.isEmpty()) {
                    BasicText(
                        if (perHabit == 0) "Open Keepwell and keep a habit to bank time."
                        else "No habits left to keep today. The lock opens again tomorrow, when the bank starts over.",
                        Modifier.padding(top = 10.dp),
                        style = Kw.type.body.copy(color = KwColors.InkMuted),
                    )
                } else {
                    SectionLabel("Still open today")
                    for (name in open.take(6)) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            WaxSeal(SealState.Open, size = 24.dp)
                            BasicText(name, Modifier.weight(1f), style = Kw.type.title.copy(color = KwColors.Ink), maxLines = 1)
                            BasicText("+$perHabit min", style = Kw.type.titleSmall.copy(color = KwColors.InkSoft))
                        }
                    }
                    if (open.size > 6) BasicText("and ${open.size - 6} more", Modifier.padding(top = 4.dp), style = Kw.type.bodySmall.copy(color = KwColors.InkFaint))
                }
            }
            KwButton(
                "Open Keepwell", onOpen, Modifier.padding(top = 22.dp).fillMaxWidth(),
                tone = ButtonTone.Ember, size = ButtonSize.Large, icon = KwIcon.Flame,
            )
            BasicText(
                "Each habit you keep banks $perHabit min for the locked apps. A focus session held to the end banks half its minutes.",
                Modifier.padding(top = 14.dp, bottom = 24.dp),
                style = Kw.type.bodySmall.copy(color = KwColors.Soft, textAlign = TextAlign.Center),
            )
        }
    }
}
