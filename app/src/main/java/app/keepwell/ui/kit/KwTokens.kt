package app.keepwell.ui.kit

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The palette (DESIGN.md, Colours): white cards on a warm page, plum ink, and four accents. Each
 * accent has a full colour for fills, a deep one for text and pressed edges, and a tint for grounds.
 */
object KwColors {
    // Text on the page and on cards, from the strongest to the quietest that still reads at 13 sp.
    val Ink = Color(0xFF342C40)
    val InkSoft = Color(0xFF574D66)
    val InkMuted = Color(0xFF6A6078)
    val InkFaint = Color(0xFF776D85)
    val Label = InkFaint

    // Text on a filled accent or on the dimmed village.
    val OnDark = Color(0xFFFFFFFF)
    val OnDarkSoft = Color(0xFFE6E0EE)

    // Grounds, from the back to the front.
    val Page = Color(0xFFF8F5F0)
    val Card = Color(0xFFFFFFFF)
    /** A sunken place: tracks, trays and fields. */
    val Well = Color(0xFFEFEAE4)
    /** A hairline between things of the same ground. */
    val Line = Color(0xFFE4DDD6)
    /** A stronger edge, for an empty slot. */
    val Edge = Color(0xFFCBC2CC)

    // Coral: the main action and what is live now.
    val Coral = Color(0xFFF0603F)
    val CoralDeep = Color(0xFFC23F22)
    val CoralTint = Color(0xFFFFE8E0)

    // Sun: rewards, coins and the second action.
    val Sun = Color(0xFFFFCB47)
    val SunDeep = Color(0xFF9A6500)
    val SunTint = Color(0xFFFFF3D2)

    // Leaf: kept, done and on.
    val Leaf = Color(0xFF35B588)
    val LeafDeep = Color(0xFF167A58)
    val LeafTint = Color(0xFFDDF5EA)

    // Sky: defence and information.
    val Sky = Color(0xFF4A98F0)
    val SkyDeep = Color(0xFF2467B5)
    val SkyTint = Color(0xFFE0EEFF)

    /** Too little of something, or a thing that removes. */
    val Bad = Color(0xFFD03540)
    val BadTint = Color(0xFFFFE3E4)

    // What floats over the village: near-white, so ink reads on it by day and by night.
    val Glass = Color(0xF2FFFFFF)
    val GlassLine = Color(0x14342C40)

    /** The dark a dimmed scene or a shadow leans to. */
    val Shade = Color(0xFF241C30)
}

/** Fill colours for storage and progress bars: the bar itself, and a tint for what it runs in. */
enum class KwFill(val top: Color, val bottom: Color, val tint: Color) {
    Food(Color(0xFF6BDDEA), Color(0xFF3FC4D8), Color(0xFFDDF6FA)),
    Timber(Color(0xFFFFD665), Color(0xFFFFC43A), Color(0xFFFFF1CC)),
    Stone(Color(0xFFCBC8D6), Color(0xFFABA7BB), Color(0xFFECEAF2)),
    Lore(Color(0xFF92C2FA), Color(0xFF5FA2F0), Color(0xFFE0EEFF)),
    Work(Color(0xFF6BD3A8), Color(0xFF3DBB8D), Color(0xFFDDF5EA)),
    Iron(Color(0xFFA5B4E0), Color(0xFF7F93CC), Color(0xFFE7EBF8)),
    Embers(Color(0xFFFFA37E), Color(0xFFF87650), Color(0xFFFFE8E0)),
}

/** Spacing steps, in dp. */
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

/** Corner radii. Everything is round; the bigger the thing, the bigger the corner. */
object KwRadius {
    val Chip: Dp = 12.dp
    val Field: Dp = 14.dp
    val Small: Dp = 18.dp
    val Row: Dp = 20.dp
    val Button: Dp = 26.dp
    val Card: Dp = 26.dp
    val Sheet: Dp = 32.dp
}
