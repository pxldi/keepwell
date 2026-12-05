package app.keepwell.ui.kit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.text.googlefonts.Font as GoogleFontFile
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.keepwell.R

/** The four faces of the look. Tests pass [Fallback] so goldens never depend on a font download. */
@Immutable
data class KwFonts(
    /** Grenze Gotisch: display titles only. */
    val display: FontFamily,
    /** Grenze: buttons, row titles, numbers. */
    val label: FontFamily,
    /** Alegreya SC: small capitals for section and tab labels. */
    val smallCaps: FontFamily,
    /** Alegreya: running text. */
    val body: FontFamily,
) {
    companion object {
        private val provider = GoogleFont.Provider(
            providerAuthority = "com.google.android.gms.fonts",
            providerPackage = "com.google.android.gms",
            certificates = R.array.kw_font_certs,
        )

        // Each family lists the device serif after the download, so text shows in a serif while
        // the font loads and stays serif on phones without Google Play services.
        private fun google(name: String, vararg weights: FontWeight): FontFamily = FontFamily(
            weights.flatMap { w ->
                listOf(
                    GoogleFontFile(googleFont = GoogleFont(name), fontProvider = provider, weight = w),
                    Font(familyName = DeviceFontFamilyName("serif"), weight = w),
                )
            }
        )

        val Downloadable = KwFonts(
            display = google("Grenze Gotisch", FontWeight.SemiBold, FontWeight.Bold),
            label = google("Grenze", FontWeight.SemiBold, FontWeight.Bold),
            smallCaps = google("Alegreya SC", FontWeight.Medium, FontWeight.Bold),
            body = google("Alegreya", FontWeight.Medium, FontWeight.Bold),
        )

        val Fallback = KwFonts(FontFamily.Serif, FontFamily.Serif, FontFamily.Serif, FontFamily.Serif)
    }
}

/**
 * The type scale, sizes in sp straight from the mockups' CSS px. Display styles are Grenze
 * Gotisch, labels Grenze, small caps Alegreya SC, body Alegreya.
 */
@Immutable
data class KwTypography(
    /** Victory, Hearth 4, the app name on the welcome screen. */
    val hero: TextStyle,
    /** A screen title standing on the map, such as The Vale. */
    val display: TextStyle,
    /** The player's name on the profile sheet. */
    val displaySmall: TextStyle,
    /** The player's name in the HUD banner. */
    val banner: TextStyle,
    /** Sheet titles in the wood header. */
    val sheetTitle: TextStyle,
    /** Hero row title (timed habit, place card). */
    val titleLarge: TextStyle,
    /** Row and card titles. */
    val title: TextStyle,
    /** Smaller row titles in dense lists. */
    val titleSmall: TextStyle,
    val button: TextStyle,
    val buttonSmall: TextStyle,
    /** Corner tile labels. */
    val tile: TextStyle,
    /** Amounts beside an icon. */
    val amount: TextStyle,
    /** Numbers on storage bars and chips. */
    val number: TextStyle,
    /** Centred section labels in small caps. */
    val section: TextStyle,
    /** Field and tab labels in small caps. */
    val label: TextStyle,
    /** The smallest small caps: kickers, banner subtitle. */
    val caption: TextStyle,
    val bodyLarge: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
) {
    companion object {
        fun from(f: KwFonts): KwTypography {
            fun s(family: FontFamily, size: Int, weight: FontWeight = FontWeight.Bold, line: TextUnit = TextUnit.Unspecified, track: TextUnit = TextUnit.Unspecified) =
                TextStyle(fontFamily = family, fontSize = size.sp, fontWeight = weight, lineHeight = line, letterSpacing = track)
            return KwTypography(
                hero = s(f.display, 58, line = 58.sp),
                display = s(f.display, 38, line = 38.sp),
                displaySmall = s(f.display, 34, line = 36.sp),
                banner = s(f.display, 24, line = 24.sp),
                sheetTitle = s(f.label, 24, line = 28.sp),
                titleLarge = s(f.label, 21, line = 22.sp),
                title = s(f.label, 19, line = 20.sp),
                titleSmall = s(f.label, 17, line = 18.sp),
                button = s(f.label, 21, line = 24.sp),
                buttonSmall = s(f.label, 16, line = 18.sp),
                tile = s(f.label, 17, line = 18.sp),
                amount = s(f.label, 16, line = 18.sp),
                number = s(f.label, 15, line = 18.sp),
                section = s(f.smallCaps, 14, track = 0.06.em),
                label = s(f.smallCaps, 13, track = 0.05.em),
                caption = s(f.smallCaps, 11, track = 0.06.em),
                bodyLarge = s(f.body, 15, FontWeight.Medium, line = 20.sp),
                body = s(f.body, 14, FontWeight.Medium, line = 18.sp),
                bodySmall = s(f.body, 13, FontWeight.Medium, line = 16.sp),
            )
        }
    }
}

/** Text on enamel and on the dark village needs a hard drop to stay legible. */
object KwTextShadow {
    val OnEnamel = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 4f), 4f)
    val OnDark = Shadow(Color.Black, Offset(0f, 2f), 4f)
    val Embossed = Shadow(Color(0xFF241309), Offset(0f, 5f), 0f)
}

val LocalKwType = staticCompositionLocalOf { KwTypography.from(KwFonts.Fallback) }

/**
 * Provides the kit's type scale. Screens use [KwFonts.Downloadable]; previews and screenshot
 * tests use the default [KwFonts.Fallback] because neither can reach the font provider.
 */
@Composable
fun KwTheme(fonts: KwFonts = KwFonts.Fallback, content: @Composable () -> Unit) {
    val type = remember(fonts) { KwTypography.from(fonts) }
    CompositionLocalProvider(LocalKwType provides type, content = content)
}

object Kw {
    val type: KwTypography
        @Composable @ReadOnlyComposable get() = LocalKwType.current
}
