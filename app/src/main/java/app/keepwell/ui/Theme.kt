package app.keepwell.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The palette: moss, peat, clay and glass greens, so the panes sit with the village scene. */
object Glass {
    val Ground = Color(0xFF0E2B23)
    val Deep = Color(0xFF081A15)
    val Air = Color(0xFF1D4A3B)
    val Moss = Color(0xFFB8D534)
    val MossDark = Color(0xFF6F9A1D)
    val OnMoss = Color(0xFF1A2405)
    val Peat = Color(0xFF4A2E1C)
    val Clay = Color(0xFF8A5A33)
    val Sky = Color(0xFFCFEEF9)
    val Cap = Color(0xFFFF7A59)
    val Ink = Color(0xFFE9F3D6)
    val Muted = Color(0xFF9FBF9A)
    val Label = Color(0xFFE8D9B0)
    val OnLabel = Color(0xFF3B2A18)
    val Slate = Color(0xFF5A7D74)
    /** Lights pane rims and tints frosted panes. */
    val Pane = Color(0xFFD8F3EE)
}

private val scheme = darkColorScheme(
    primary = Glass.Moss,
    onPrimary = Glass.OnMoss,
    primaryContainer = Glass.MossDark,
    onPrimaryContainer = Glass.Ink,
    secondary = Glass.Sky,
    onSecondary = Glass.Deep,
    secondaryContainer = Color(0xFF1F4A3E),
    onSecondaryContainer = Glass.Ink,
    tertiary = Glass.Cap,
    background = Glass.Deep,
    onBackground = Glass.Ink,
    surface = Glass.Deep,
    onSurface = Glass.Ink,
    surfaceVariant = Glass.Ground,
    onSurfaceVariant = Glass.Muted,
    surfaceContainer = Color(0xFF0B231C),
    surfaceContainerHigh = Color(0xFF12342A),
    surfaceContainerLow = Color(0xFF0A1F19),
    outline = Color(0xFF3F6A5A),
    error = Glass.Cap,
)

// Bricolage Grotesque is the planned face (PLAN.md); the prototype uses the system face with
// the same weights so the scale and hierarchy already hold.
private val type = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 40.sp, lineHeight = 44.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 26.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 21.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 18.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 15.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 22.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
)

@Composable
fun KeepwellTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = type, content = content)
}
