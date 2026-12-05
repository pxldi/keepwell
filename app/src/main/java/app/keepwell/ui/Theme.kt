package app.keepwell.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwFonts
import app.keepwell.ui.kit.KwTheme

// Material only draws the reminder's time picker and the ripples now; it takes the parchment colours.
private val scheme = lightColorScheme(
    primary = KwColors.Crimson,
    onPrimary = KwColors.LightCream,
    secondary = KwColors.Bronze,
    background = KwColors.Parchment,
    onBackground = KwColors.Ink,
    surface = KwColors.Parchment,
    onSurface = KwColors.Ink,
    surfaceVariant = KwColors.ParchmentLo,
    onSurfaceVariant = KwColors.InkMuted,
    outline = KwColors.Bronze,
    error = KwColors.Short,
)

/** The kit's type and the Material colours for the few Material parts left. */
@Composable
fun KeepwellTheme(fonts: KwFonts = KwFonts.Downloadable, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme) { KwTheme(fonts, content) }
}
