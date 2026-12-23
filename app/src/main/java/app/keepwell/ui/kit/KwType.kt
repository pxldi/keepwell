package app.keepwell.ui.kit

import androidx.annotation.FontRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.keepwell.R

/** The two faces of the look, bundled with the app so the first frame already has them. */
@Immutable
data class KwFonts(
    /** Fredoka: titles, buttons, numbers. */
    val display: FontFamily,
    /** Nunito: running text and small labels. */
    val body: FontFamily,
) {
    companion object {
        // Both files are variable fonts, so one file serves every weight.
        private fun variable(@FontRes res: Int, vararg weights: FontWeight) = FontFamily(
            weights.map { w -> Font(res, weight = w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight))) },
        )

        val Bundled = KwFonts(
            display = variable(R.font.fredoka, FontWeight.Medium, FontWeight.SemiBold),
            body = variable(R.font.nunito, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold),
        )
    }
}

/** The type scale. Titles, buttons and numbers are Fredoka; everything read as a sentence is Nunito. */
@Immutable
data class KwTypography(
    /** Victory, Hearth 4, the app name on the welcome screen. */
    val hero: TextStyle,
    /** A screen title standing on the map, such as The Vale. */
    val display: TextStyle,
    /** The player's name on the profile sheet. */
    val displaySmall: TextStyle,
    /** The player's name in the HUD. */
    val banner: TextStyle,
    /** The title of a sheet. */
    val sheetTitle: TextStyle,
    /** Hero row title (timed habit, place card). */
    val titleLarge: TextStyle,
    /** Row and card titles. */
    val title: TextStyle,
    /** Smaller row titles in dense lists. */
    val titleSmall: TextStyle,
    val button: TextStyle,
    val buttonSmall: TextStyle,
    /** Navigation labels. */
    val tile: TextStyle,
    /** Amounts beside an icon. */
    val amount: TextStyle,
    /** Numbers on storage bars and chips. */
    val number: TextStyle,
    /** The heading over a group of rows. */
    val section: TextStyle,
    /** Field and tab labels. */
    val label: TextStyle,
    /** The smallest line: kickers and notes under a label. */
    val caption: TextStyle,
    val bodyLarge: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
) {
    companion object {
        fun from(f: KwFonts): KwTypography {
            fun s(family: FontFamily, size: Int, weight: FontWeight, line: Int = size + 4) =
                TextStyle(fontFamily = family, fontSize = size.sp, fontWeight = weight, lineHeight = line.sp)
            fun d(size: Int, line: Int = size + 4, weight: FontWeight = FontWeight.SemiBold) = s(f.display, size, weight, line)
            fun m(size: Int, line: Int = size + 4) = d(size, line, FontWeight.Medium)
            return KwTypography(
                hero = d(46, 50),
                display = d(30, 34),
                displaySmall = d(28, 32),
                banner = m(18, 21),
                sheetTitle = d(24, 28),
                titleLarge = d(20, 24),
                title = m(17, 21),
                titleSmall = m(16, 20),
                button = d(18, 22),
                buttonSmall = m(15, 18),
                tile = m(14, 17),
                amount = m(16, 19),
                number = m(15, 18),
                section = m(16, 20),
                label = s(f.body, 13, FontWeight.Bold, 17),
                caption = s(f.body, 12, FontWeight.Bold, 15),
                bodyLarge = s(f.body, 16, FontWeight.SemiBold, 22),
                body = s(f.body, 15, FontWeight.SemiBold, 20),
                bodySmall = s(f.body, 13, FontWeight.SemiBold, 17),
            )
        }
    }
}

/** Text that stands on the scene itself, with no card under it, needs a soft dark halo. */
object KwTextShadow {
    val OnScene = Shadow(Color(0x99241C30), Offset(0f, 2f), 10f)
}

val LocalKwType = staticCompositionLocalOf { KwTypography.from(KwFonts.Bundled) }

/** Provides the kit's type scale. */
@Composable
fun KwTheme(fonts: KwFonts = KwFonts.Bundled, content: @Composable () -> Unit) {
    val type = remember(fonts) { KwTypography.from(fonts) }
    CompositionLocalProvider(LocalKwType provides type, content = content)
}

object Kw {
    val type: KwTypography
        @Composable @ReadOnlyComposable get() = LocalKwType.current
}
