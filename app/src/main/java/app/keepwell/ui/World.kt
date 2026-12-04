package app.keepwell.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.hazeSource

/** The stage the fog outline was drawn for: the jar fills it at this width to height. */
private const val STAGE_ASPECT = 411f / 488f

/** The stage is wider than the screen, so the jar fills the width. */
private const val STAGE_SCALE = 1.3f

/** Where the jar's base sits on the stage, as a fraction of its height (matches Fog's outline). */
private const val STAGE_BASE = 0.68f

/** How far above the nav bar the jar's base stands. Jar and Focus share it, so the jar stays put between tabs. */
private val BASE_LIFT = 250.dp

/**
 * The world layer behind a screen's glass: the ground gradient and whatever [content] draws, full
 * bleed. Every pane samples this layer, so it is the only Haze source.
 */
@Composable
fun World(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val haze = LocalHaze.current
    Box(
        modifier.fillMaxSize().then(if (haze != null) Modifier.hazeSource(haze) else Modifier).background(GroundGradient),
        content = content,
    )
}

/**
 * The jar's stage inside a [World]: sized and placed so the jar fills the width and its soil runs
 * behind the row of controls above the nav bar. [content] gets the stage height for overlays.
 */
@Composable
fun JarStage(insets: PaddingValues, content: @Composable BoxScope.(stageHeight: Dp) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val stageW = maxWidth * STAGE_SCALE
        val stageH = stageW / STAGE_ASPECT
        val base = maxHeight - insets.calculateBottomPadding() - BASE_LIFT
        Box(
            Modifier.align(Alignment.TopCenter).offset(y = base - stageH * STAGE_BASE).requiredSize(stageW, stageH),
        ) { content(stageH) }
    }
}
