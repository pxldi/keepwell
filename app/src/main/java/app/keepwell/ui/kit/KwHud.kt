package app.keepwell.ui.kit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.runtime.withFrameNanos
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
 *
 * When [amount] grows, the gain flies to the bar from where it was earned (inside a
 * [FlightLayer]), the number counts up as it lands, the fill follows and the disc bumps. [from]
 * is the amount to count up from when the bar first shows, for a bar that was hidden while the
 * owner earned.
 */
@Composable
fun StorageBar(
    icon: KwIcon,
    amount: Int,
    fraction: Float,
    fill: KwFill,
    modifier: Modifier = Modifier,
    width: Dp = 132.dp,
    from: Int? = null,
    format: (Int) -> String = { it.toString() },
) {
    val reduced = kwReducedMotion()
    val flights = LocalFlights.current
    val shown = remember { Animatable((from ?: amount).toFloat()) }
    val bump = remember { Animatable(1f) }
    val fillTo = remember { Animatable(fraction.coerceIn(0f, 1f)) }
    var disc by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(amount) {
        val gain = amount > shown.targetValue
        // The disc has a place only after the first layout.
        if (gain && disc == Offset.Zero) withFrameNanos { }
        // A gain waits for its flight to land; a spend counts down at once.
        val wait = if (gain && flights != null && !reduced) { flights.launch(icon, disc); KwMotion.Flight - 80 } else 0
        launch { shown.animateTo(amount.toFloat(), tween(KwMotion.Count, wait, KwMotion.Move)) }
        if (gain && !reduced) launch {
            bump.snapTo(1f)
            bump.animateTo(1.22f, tween(KwMotion.Fast, wait + 60, KwMotion.Enter))
            bump.animateTo(1f, KwMotion.release())
        }
    }
    LaunchedEffect(fraction) { fillTo.animateTo(fraction.coerceIn(0f, 1f), KwMotion.move(KwMotion.Slow, if (from != null && from < amount) KwMotion.Flight else 0)) }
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
                    .fillMaxWidth(fillTo.value)
                    .kwFrame(Corners(9.dp), KwBrush.vertical(fill.top.copy(alpha = 0.9f), fill.bottom.copy(alpha = 0.9f)))
            )
            BasicText(
                format(shown.value.roundToInt()),
                Modifier.align(Alignment.CenterEnd).padding(end = 28.dp),
                style = Kw.type.number.copy(color = Color(0xFFFFF6DF), shadow = Shadow(Color.Black, Offset(0f, 2f), 4f)),
            )
        }
        IconDisc(
            icon,
            Modifier
                .align(Alignment.TopEnd)
                .onGloballyPositioned { disc = it.boundsInRoot().center }
                .graphicsLayer { scaleX = bump.value; scaleY = bump.value },
        )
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
    Row(modifier.then(if (onClick != null) Modifier.kwClickable(depth = 0.97f, onClick = onClick) else Modifier), verticalAlignment = Alignment.CenterVertically) {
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

/**
 * An icon and an amount, inline on parchment. [short] paints it red when you have too little.
 * [iconModifier] and [textModifier] move the icon or the number alone, as a reward does.
 */
@Composable
fun Amount(icon: KwIcon, text: String, modifier: Modifier = Modifier, short: Boolean = false, iconSize: Dp = 20.dp, large: Boolean = false, iconModifier: Modifier = Modifier, textModifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        KwIconImage(icon, iconSize, iconModifier)
        val style = if (large) Kw.type.titleLarge.copy(fontSize = Kw.type.titleLarge.fontSize * 1.24f) else Kw.type.amount
        BasicText(text, textModifier, style = style.copy(color = if (short) KwColors.Short else KwColors.Ink))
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
            .kwAppear(AppearFrom.Start)
            .wrapContentSize()
            .kwFrame(Corners(14.dp), KwBrush.vertical(KwColors.Glass, KwColors.Glass))
            .glassRing(14.dp, KwColors.GlassRingStrong)
            .kwClickable(depth = 0.96f, onClick = onToggle)
            .padding(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).kwFrame(Corners(10.dp), KwBrush.disc(KwColors.CoinHi, KwColors.Coin, KwColors.Coin, 0.7f)),
            contentAlignment = Alignment.Center,
        ) { KwIconImage(icon, 24.dp) }
        AnimatedVisibility(expanded, enter = expandHorizontally(KwMotion.enter()) + fadeIn(KwMotion.enter()), exit = shrinkHorizontally(KwMotion.exit()) + fadeOut(KwMotion.exit())) {
            Column(Modifier.padding(start = 8.dp, end = 7.dp)) {
                BasicText(title, style = Kw.type.number.copy(color = KwColors.LightCream))
                BasicText(detail, style = Kw.type.bodySmall.copy(fontSize = Kw.type.bodySmall.fontSize * 0.93f, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = KwColors.Soft))
            }
        }
    }
}
