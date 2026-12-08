package app.keepwell.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.keepwell.core.Release
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.FramedPanel
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.KwMotion
import app.keepwell.ui.kit.KwTextShadow
import app.keepwell.ui.kit.PanelStyle
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.kwFrame

/**
 * The What's new card ([app.keepwell.core.WhatsNew]): a dimmed village with one wood card in the
 * middle, the update's theme and a few lines. It stays until the owner taps its button or goes
 * back, so it is read; a tap beside it does nothing.
 */
@Composable
fun NewsCard(release: Release?, onClose: () -> Unit) {
    // The last release shown stays drawn while the card fades away.
    var shown by remember { mutableStateOf(release) }
    if (release != null) shown = release
    if (release != null) BackHandler(onBack = onClose)
    AnimatedVisibility(release != null, enter = fadeIn(KwMotion.enter(KwMotion.Base)), exit = fadeOut(KwMotion.exit(KwMotion.Fast))) {
        val r = shown ?: return@AnimatedVisibility
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x99100804))
                .clickable(remember { MutableInteractionSource() }, null) {},
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .padding(horizontal = 28.dp)
                    .widthIn(max = 340.dp)
                    .animateEnterExit(enter = slideInVertically(KwMotion.enter(KwMotion.Slow)) { it / 6 } + scaleIn(KwMotion.enter(KwMotion.Slow), 0.92f))
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(78.dp).kwFrame(
                        Corners(39.dp), KwBrush.disc(KwColors.CoinHi, KwColors.Coin, KwColors.CoinLo, 0.8f),
                        rings = listOf(Ring(3.dp, KwColors.Bronze), Ring(4.5.dp, KwColors.Outline)),
                    ),
                    contentAlignment = Alignment.Center,
                ) { KwIconImage(KwIcon.Star, 46.dp) }
                FramedPanel(Modifier.padding(top = 14.dp).fillMaxWidth(), style = PanelStyle.Wood, contentPadding = 18.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        BasicText("New in ${r.version}", style = Kw.type.section.copy(color = KwColors.Soft, textAlign = TextAlign.Center))
                        BasicText(
                            r.title, Modifier.padding(top = 2.dp),
                            style = Kw.type.display.copy(color = KwColors.LightWarm, textAlign = TextAlign.Center, shadow = KwTextShadow.OnDark),
                        )
                        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (line in r.lines) Row {
                                BasicText("•", Modifier.padding(end = 8.dp), style = Kw.type.body.copy(color = KwColors.BronzeHi))
                                BasicText(line, style = Kw.type.body.copy(color = KwColors.LightCream))
                            }
                        }
                        KwButton("Take a look", onClose, Modifier.padding(top = 16.dp).fillMaxWidth())
                    }
                }
            }
        }
    }
}
