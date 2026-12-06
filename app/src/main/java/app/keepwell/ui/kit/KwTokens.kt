package app.keepwell.ui.kit

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The palette of the approved painted mockups (.impeccable/mocks/hand), named by material. */
object KwColors {
    // Bronze rims and the dark outline every frame sits in.
    val BronzeHi = Color(0xFFF2D08A)
    val Bronze = Color(0xFFC8913A)
    val BronzeMid = Color(0xFFB98536)
    val BronzeLo = Color(0xFF7A5320)
    val RimGold = Color(0xFFE2B867)
    val Outline = Color(0xFF3A240C)
    val OutlineDeep = Color(0xFF2A170C)

    // Text on parchment, and text on wood or the dark village.
    val Ink = Color(0xFF3A2414)
    val InkSoft = Color(0xFF5A3E24)
    val InkMuted = Color(0xFF6E5030)
    val InkFaint = Color(0xFF7A5A36)
    val Label = Color(0xFF8A6A44)
    val Light = Color(0xFFF7E9C8)
    val LightWarm = Color(0xFFFBE9C6)
    val LightCream = Color(0xFFFFF3D6)
    val Soft = Color(0xFFE3CFA5)
    val Short = Color(0xFFB32A2A)

    // Parchment sheet, from its lit centre out to the browned edge.
    val ParchmentHi = Color(0xFFF9EFD6)
    val Parchment = Color(0xFFECD8AD)
    val ParchmentLo = Color(0xFFDCBD88)
    val RowFill = Color(0xA6FFFAEC)
    val RowLine = Color(0x407A5320)
    val SelectedHi = Color(0xFFFFF6DC)
    val SelectedLo = Color(0xFFF2D9A2)

    // Oak: the sheet header, the tab bar and the foot bar.
    val WoodHi = Color(0xFF5B3B22)
    val Wood = Color(0xFF3A2515)
    val WoodBarHi = Color(0xFF4A301C)
    val WoodBarLo = Color(0xFF2C1C10)
    val TabText = Color(0xFFCDB68C)
    val TabOnHi = Color(0xFFF8EDD2)
    val TabOnLo = Color(0xFFE2C894)

    // Enamel for buttons and tiles: a lit top colour and a deep bottom colour.
    val CrimsonHi = Color(0xFFD9564A)
    val CrimsonLo = Color(0xFF7A1C1E)
    val Crimson = Color(0xFF7D1D22)
    val GoldHi = Color(0xFFF6D67A)
    val GoldLo = Color(0xFFB07A1C)
    val EmberHi = Color(0xFFFFA94A)
    val EmberPillHi = Color(0xFFFF9C34)
    val EmberLo = Color(0xFFC9501A)
    val EmberRing = Color(0xFF8A3A12)
    val BlueHi = Color(0xFF5B98E0)
    val BlueLo = Color(0xFF1F437B)
    val OffHi = Color(0xFFD8C9A8)
    val OffLo = Color(0xFFA8946C)
    val CloseHi = Color(0xFFD84A3E)
    val CloseLo = Color(0xFF8E1F1C)

    // Wax seals and the name banner.
    val WaxHi = Color(0xFFD8474E)
    val Wax = Color(0xFFA8232A)
    val WaxLo = Color(0xFF6E1218)
    val BannerHi = Color(0xFF8B2228)
    val BannerLo = Color(0xFF5E1419)

    // Gold coin and the brass discs of steppers and medals.
    val CoinHi = Color(0xFFFFF1C4)
    val Coin = Color(0xFFE2B44F)
    val CoinLo = Color(0xFFA6731F)
    val BrassHi = Color(0xFFFFF6DC)
    val Brass = Color(0xFFECD29A)
    val BrassLo = Color(0xFFC99A52)

    // Dark glass that HUD pieces float on over the village.
    val Glass = Color(0xAD120A06)
    val GlassDeep = Color(0xBF120A06)
    val GlassRing = Color(0x73F2D08A)
    val GlassRingStrong = Color(0x80F2D08A)
    val HearthHi = Color(0xFF4A2412)
    val HearthLo = Color(0xFF1A100A)
    val IconDiscHi = Color(0xFF4A3020)
    val IconDiscLo = Color(0xFF21140C)

    // Highlight for the one item that is live right now, such as an open time window.
    val LiveHi = Color(0xFFFFF4DC)
    val LiveLo = Color(0xFFF6DEB0)
    val LiveText = Color(0xFFB4441A)
}

/** Fill pairs for storage and progress bars, top colour then bottom colour. */
enum class KwFill(val top: Color, val bottom: Color) {
    Food(Color(0xFF7CF4FA), Color(0xFF159EB8)),
    Timber(Color(0xFFFFDE66), Color(0xFFC98B12)),
    Stone(Color(0xFFD9DCD5), Color(0xFF8F948C)),
    Lore(Color(0xFF9FD0F6), Color(0xFF3D6D9A)),
    Work(Color(0xFFA7D65A), Color(0xFF5B8D23)),
    Iron(Color(0xFF9EB6DA), Color(0xFF3E5278)),
    Embers(Color(0xFFFFBC4A), Color(0xFFD94414)),
}

/** Spacing steps used by the mockups, in dp (one CSS px is one dp at 390 wide). */
object KwSpace {
    val Hair: Dp = 2.dp
    val Xs: Dp = 4.dp
    val S: Dp = 6.dp
    val M: Dp = 8.dp
    val L: Dp = 12.dp
    val Xl: Dp = 16.dp
    val Xxl: Dp = 20.dp
    /** Side padding inside a sheet. */
    val Sheet: Dp = 16.dp
}

/** Corner radii. */
object KwRadius {
    val Chip: Dp = 8.dp
    val Field: Dp = 10.dp
    val Small: Dp = 11.dp
    val Row: Dp = 12.dp
    val Button: Dp = 14.dp
    val Card: Dp = 16.dp
    val Sheet: Dp = 20.dp
}
