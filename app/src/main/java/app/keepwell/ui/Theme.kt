package app.keepwell.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwFonts
import app.keepwell.ui.kit.KwTheme

// Material only draws the reminder's time picker and the ripples now; it takes the kit's colours.
private val scheme = lightColorScheme(
    primary = KwColors.Coral,
    onPrimary = KwColors.OnDark,
    secondary = KwColors.Leaf,
    background = KwColors.Page,
    onBackground = KwColors.Ink,
    surface = KwColors.Page,
    onSurface = KwColors.Ink,
    surfaceVariant = KwColors.Well,
    onSurfaceVariant = KwColors.InkMuted,
    outline = KwColors.Edge,
    error = KwColors.Bad,
)

/** The kit's type and the Material colours for the few Material parts left. */
@Composable
fun KeepwellTheme(fonts: KwFonts = KwFonts.Bundled, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme) { KwTheme(fonts, content) }
}
