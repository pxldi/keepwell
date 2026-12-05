package app.keepwell.ui.kit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/**
 * A storage bar from the HUD's top right: dark glass, a fill for how full the store is, the
 * amount, and the resource icon in a bronze disc that overhangs the right end.
 */
@Composable
fun StorageBar(icon: KwIcon, amount: String, fraction: Float, fill: KwFill, modifier: Modifier = Modifier, width: Dp = 132.dp) {
    Box(modifier.width(width + 6.dp).height(30.dp)) {
        Box(
            Modifier
                .padding(top = 4.dp)
                .width(width)
                .height(22.dp)
                .kwFrame(Corners(11.dp), KwBrush.vertical(KwColors.Glass, KwColors.Glass))
                .glassRing(11.dp)
                .padding(2.dp)
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .kwFrame(Corners(9.dp), KwBrush.vertical(fill.top.copy(alpha = 0.9f), fill.bottom.copy(alpha = 0.9f)))
            )
            BasicText(
                amount,
                Modifier.align(Alignment.CenterEnd).padding(end = 28.dp),
                style = Kw.type.number.copy(color = Color(0xFFFFF6DF), shadow = Shadow(Color.Black, Offset(0f, 2f), 4f)),
            )
        }
        IconDisc(icon, Modifier.align(Alignment.TopEnd))
    }
}

/** A resource icon in a dark bronze-rimmed disc, as on the storage bars. */
@Composable
fun IconDisc(icon: KwIcon, modifier: Modifier = Modifier, size: Dp = 30.dp) {
    Box(
        modifier
            .size(size)
            .kwFrame(
                Corners.Circle, KwBrush.disc(KwColors.IconDiscHi, KwColors.IconDiscLo, KwColors.IconDiscLo, 1f),
                rings = listOf(Ring(1.5.dp, KwColors.Bronze)),
                shadows = listOf(BoxShadow(y = 2.dp, blur = 4.dp, color = Color.Black.copy(alpha = 0.5f))),
            ),
        contentAlignment = Alignment.Center,
    ) { KwIconImage(icon, size * 0.66f) }
}

@Composable
private fun Modifier.glassRing(r: Dp, color: Color = KwColors.GlassRing): Modifier = drawBehind {
    val w = 1.5.dp.toPx()
    drawRoundRect(
        color, topLeft = Offset(w / 2, w / 2),
        size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(r.toPx() - w / 2),
        style = androidx.compose.ui.graphics.drawscope.Stroke(w),
    )
}

/**
 * The profile badge in the HUD's top left: the hearth flame in a bronze medallion, the
 * level on a gold coin, and the name on a crimson banner.
 */
@Composable
fun ProfileBadge(name: String, title: String, level: Int, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Row(modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier), verticalAlignment = Alignment.CenterVertically) {
        FlameMedallion(level, Modifier.zIndex(1f))
        Column(
            Modifier
                .offset(x = (-14).dp)
                .kwFrame(
                    Corners(0.dp, 10.dp, 10.dp, 0.dp), KwBrush.vertical(KwColors.BannerHi, KwColors.BannerLo),
                    shadows = listOf(BoxShadow(y = 3.dp, blur = 8.dp, color = Color.Black.copy(alpha = 0.45f))),
                )
                .glassRing(0.dp, Color(0x99F2D08A))
                .padding(start = 22.dp, end = 14.dp, top = 5.dp, bottom = 6.dp)
        ) {
            BasicText(name, style = Kw.type.banner.copy(color = KwColors.LightWarm))
            BasicText(title, style = Kw.type.caption.copy(color = Color(0xFFF2C9A0)))
        }
    }
}

/** The hearth flame in its bronze medallion, with the Hearth level on a coin. */
@Composable
fun FlameMedallion(level: Int?, modifier: Modifier = Modifier, size: Dp = 54.dp) {
    Box(modifier.size(size)) {
        Box(
            Modifier
                .size(size)
                .kwFrame(
                    Corners.Circle, KwBrush.Hearth,
                    rings = listOf(Ring(3.dp, KwColors.Bronze), Ring(4.5.dp, KwColors.Outline)),
                    shadows = listOf(
                        BoxShadow(y = 4.dp, blur = 10.dp, color = Color.Black.copy(alpha = 0.55f)),
                        BoxShadow(y = 3.dp, blur = 8.dp, color = Color.Black.copy(alpha = 0.7f), inset = true),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) { KwIconImage(KwIcon.Flame, size * 0.67f, Modifier.offset(y = (-3).dp)) }
        if (level != null) LevelCoin(level, Modifier.align(Alignment.BottomStart).offset((-6).dp, 6.dp))
    }
}

/** A gold coin with a number, for levels. */
@Composable
fun LevelCoin(level: Int, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Box(
        modifier
            .size(size)
            .kwFrame(Corners.Circle, KwBrush.disc(KwColors.CoinHi, KwColors.Coin, KwColors.CoinLo), rings = listOf(Ring(1.5.dp, KwColors.Outline))),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(level.toString(), style = Kw.type.number.copy(fontSize = Kw.type.number.fontSize * (size / 24.dp) * 0.93f, color = KwColors.Ink))
    }
}

/** A small chip on dark glass: an icon and a short text, such as "Army 12". */
@Composable
fun ResourceChip(icon: KwIcon, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .kwFrame(Corners(10.dp), KwBrush.vertical(KwColors.GlassDeep, KwColors.GlassDeep))
            .glassRing(10.dp, KwColors.GlassRingStrong)
            .padding(start = 4.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        KwIconImage(icon, 18.dp)
        BasicText(text, style = Kw.type.number.copy(fontSize = Kw.type.number.fontSize * 0.93f, color = KwColors.LightCream))
    }
}

/** An icon and an amount, inline on parchment. [short] paints it red when you have too little. */
@Composable
fun Amount(icon: KwIcon, text: String, modifier: Modifier = Modifier, short: Boolean = false, iconSize: Dp = 20.dp, large: Boolean = false) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        KwIconImage(icon, iconSize)
        val style = if (large) Kw.type.titleLarge.copy(fontSize = Kw.type.titleLarge.fontSize * 1.24f) else Kw.type.amount
        BasicText(text, style = style.copy(color = if (short) KwColors.Short else KwColors.Ink))
    }
}

/**
 * The event tray under the profile: an icon tablet that opens into a title and a line of detail.
 * Collapsed, only the tablet shows. The caller owns [expanded].
 */
@Composable
fun EventTray(icon: KwIcon, title: String, detail: String, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .wrapContentSize()
            .kwFrame(Corners(14.dp), KwBrush.vertical(KwColors.Glass, KwColors.Glass))
            .glassRing(14.dp, KwColors.GlassRingStrong)
            .clickable(onClick = onToggle)
            .padding(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).kwFrame(Corners(10.dp), KwBrush.disc(KwColors.CoinHi, KwColors.Coin, KwColors.Coin, 0.7f)),
            contentAlignment = Alignment.Center,
        ) { KwIconImage(icon, 24.dp) }
        AnimatedVisibility(expanded, enter = expandHorizontally(), exit = shrinkHorizontally()) {
            Column(Modifier.padding(start = 8.dp, end = 7.dp)) {
                BasicText(title, style = Kw.type.number.copy(color = KwColors.LightCream))
                BasicText(detail, style = Kw.type.bodySmall.copy(fontSize = Kw.type.bodySmall.fontSize * 0.93f, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = KwColors.Soft))
            }
        }
    }
}
