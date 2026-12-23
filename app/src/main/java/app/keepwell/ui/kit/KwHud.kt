package app.keepwell.ui.kit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign

/**
 * A storage chip from the HUD's top right: a white pill with the resource's icon and the amount. A
 * [large] chip (gold, dew and iron) is tinted from the left as far as its store is full; a small
 * chip (embers) shows only the icon and the number. A [fresh] chip, a resource the owner has just
 * met, gets a coral edge and a glow. A [full] chip, a store at its limit, gets a sun-yellow edge so
 * the owner sees at once that more will wait in the piles.
 *
 * When [amount] grows, the gain flies to the icon from where it was earned (inside a
 * [FlightLayer]), the number counts up as it lands, the fill follows and the icon bumps. [from] is
 * the amount to count up from when the chip first shows, for a chip that was hidden while the
 * owner earned; that count has no flight. A refund ([Flights.refund]) has none either. [key] names the chip for [Flights.bump] and [Flights.spot].
 */
@Composable
fun StorageChip(
    icon: KwIcon,
    amount: Int,
    fraction: Float,
    fill: KwFill,
    modifier: Modifier = Modifier,
    large: Boolean = true,
    fresh: Boolean = false,
    full: Boolean = false,
    key: String? = null,
    from: Int? = null,
    format: (Int) -> String = { it.toString() },
) {
    val reduced = kwReducedMotion()
    val flights = LocalFlights.current
    val shown = remember { Animatable((from ?: amount).toFloat()) }
    val bump = remember { Animatable(1f) }
    val fillTo = remember { Animatable(fraction.coerceIn(0f, 1f)) }
    var spot by remember { mutableStateOf(Offset.Zero) }
    suspend fun pop(wait: Int) {
        if (reduced) return
        bump.snapTo(1f)
        bump.animateTo(1.22f, tween(KwMotion.Fast, wait, KwMotion.Enter))
        bump.animateTo(1f, KwMotion.release())
    }
    // Holds whether the chip has counted once since it showed.
    val counted = remember { booleanArrayOf(false) }
    LaunchedEffect(amount) {
        val gain = amount > shown.targetValue
        // A chip coming back from under a sheet counts up what was earned meanwhile without a
        // flight: that gain already flew where it was earned. A refund flies nothing either.
        val back = !counted[0]
        counted[0] = true
        val fly = gain && !back && flights != null && !reduced && !flights.refunding
        // The icon has a place only after the first layout.
        if (fly && spot == Offset.Zero) withFrameNanos { }
        // A flight lands before the number counts; a spend counts down at once.
        val wait = if (fly) { flights!!.launch(icon, spot); KwMotion.Flight - 80 } else 0
        launch { shown.animateTo(amount.toFloat(), tween(KwMotion.Count, wait, KwMotion.Move)) }
        if (gain) launch { pop(wait + 60) }
    }
    val bumps = key?.let { flights?.bumps?.get(it) } ?: 0
    LaunchedEffect(bumps) { if (bumps > 0) pop(0) }
    if (key != null && flights != null) DisposableEffect(key) { onDispose { flights.place(key, null) } }
    LaunchedEffect(fraction) { fillTo.animateTo(fraction.coerceIn(0f, 1f), KwMotion.move(KwMotion.Slow, if (from != null && from < amount) KwMotion.Flight else 0)) }
    val height = if (large) 40.dp else 32.dp
    Box(
        modifier
            .then(if (fresh) Modifier.freshGlow(height / 2) else Modifier)
            .width(if (large) LargeChipWidth else SmallChipWidth)
            .height(height)
            .kwFrame(
                Corners.Circle, KwBrush.Glass, shadows = KwShadow.Float,
                rings = if (fresh || full) listOf(Ring(2.dp, if (fresh) KwColors.Coral else KwColors.Sun)) else emptyList(),
            )
            .clip(Corners.Circle.shape),
    ) {
        if (large) Box(Modifier.fillMaxHeight().fillMaxWidth(fillTo.value).background(Brush.verticalGradient(listOf(fill.top.copy(alpha = 0.55f), fill.bottom.copy(alpha = 0.55f)))))
        Row(
            Modifier.fillMaxSize().padding(start = if (large) 7.dp else 5.dp, end = if (large) 12.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KwIconImage(
                icon, if (large) 28.dp else 22.dp,
                Modifier
                    .onGloballyPositioned { c ->
                        spot = c.boundsInRoot().center
                        if (key != null) flights?.place(key, spot)
                    }
                    .graphicsLayer { scaleX = bump.value; scaleY = bump.value },
            )
            BasicText(
                format(shown.value.roundToInt()),
                Modifier.weight(1f),
                style = (if (large) Kw.type.title else Kw.type.number).copy(color = KwColors.Ink, textAlign = TextAlign.End),
                maxLines = 1,
            )
        }
    }
}

/** The widths of the two chip sizes, and the gap between small chips side by side. */
val LargeChipWidth = 116.dp
val SmallChipGap = 6.dp
val SmallChipWidth = 74.dp

/** A warm glow round a chip that just arrived. It draws outside the chip. */
private fun Modifier.freshGlow(r: Dp): Modifier = drawBehind {
    val g = 10.dp.toPx()
    drawRoundRect(
        Brush.radialGradient(listOf(KwColors.Coral.copy(alpha = 0.5f), KwColors.Coral.copy(alpha = 0f)), center = center, radius = size.width / 2 + g),
        topLeft = Offset(-g, -g), size = Size(size.width + 2 * g, size.height + 2 * g), cornerRadius = CornerRadius(r.toPx() + g),
    )
}

/** How far a [KwPopover]'s notch stands above its body. */
val PopoverNotch = 8.dp

/**
 * A small white card with a notch on its top edge that points up at what it
 * belongs to, such as a storage chip. [notchFromEnd] is the notch's centre measured from the card's
 * right edge, so a card aligned to the chips' right edge can point at any of them. The notch draws
 * above the card's bounds.
 */
@Composable
fun KwPopover(notchFromEnd: Dp, modifier: Modifier = Modifier, width: Dp = 236.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .width(width)
            .drawWithContent {
                drawContent()
                val cx = size.width - notchFromEnd.toPx()
                val h = PopoverNotch.toPx()
                val half = h * 1.1f
                val p = Path().apply {
                    moveTo(cx - half, 1f)
                    // The tip is blunt, like every other corner of the look.
                    quadraticTo(cx, -h * 1.9f, cx + half, 1f)
                    close()
                }
                drawPath(p, KwColors.Card)
            }
            .kwFrame(Corners(KwRadius.Row), KwBrush.Card, shadows = KwShadow.Card)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        content = content,
    )
}

/** The popover under a resource's chip the first time it shows: "New: iron" and where it comes from. */
@Composable
fun NewResourceBanner(icon: KwIcon, title: String, line: String, notchFromEnd: Dp, modifier: Modifier = Modifier) {
    KwPopover(notchFromEnd, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KwIconImage(icon, 24.dp)
            BasicText(title, style = Kw.type.titleSmall.copy(color = KwColors.Ink))
        }
        BasicText(line, Modifier.padding(top = 4.dp), style = Kw.type.bodySmall.copy(color = KwColors.InkMuted))
    }
}

/**
 * The profile pill in the HUD's top left: the hearth flame with its level, the name and a line
 * under it. [settings] puts a cog at the end, so the pill reads as the way into the settings too.
 */
@Composable
fun ProfileBadge(name: String, title: String, level: Int, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, settings: Boolean = false) {
    Row(
        modifier
            .then(if (onClick != null) Modifier.kwClickable(depth = 0.97f, onClick = onClick) else Modifier)
            .kwFrame(Corners.Circle, KwBrush.Glass, shadows = KwShadow.Float)
            .padding(start = 5.dp, end = if (settings) 12.dp else 16.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        FlameMedallion(level, size = 40.dp)
        Column {
            BasicText(name, style = Kw.type.banner.copy(color = KwColors.Ink), maxLines = 1)
            BasicText(title, style = Kw.type.caption.copy(color = KwColors.InkFaint), maxLines = 1)
        }
        if (settings) KwIconImage(KwIcon.Settings, 18.dp)
    }
}

/** The hearth flame on a sun-tinted disc, with the Hearth level on a small badge. */
@Composable
fun FlameMedallion(level: Int?, modifier: Modifier = Modifier, size: Dp = 54.dp) {
    Box(modifier.size(size)) {
        Box(Modifier.size(size).kwFrame(Corners.Circle, KwBrush.solid(KwColors.SunTint)), contentAlignment = Alignment.Center) {
            KwIconImage(KwIcon.Flame, size * 0.7f)
        }
        if (level != null) LevelCoin(level, Modifier.align(Alignment.BottomEnd).offset(3.dp, 3.dp), size = (size * 0.44f).coerceAtLeast(18.dp))
    }
}

/** A small coral badge with a number, for levels. */
@Composable
fun LevelCoin(level: Int, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Box(
        modifier.size(size).kwFrame(Corners.Circle, KwBrush.solid(KwColors.CoralDeep), rings = listOf(Ring(2.dp, KwColors.Card))),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(level.toString(), style = Kw.type.number.copy(fontSize = Kw.type.number.fontSize * (size / 24.dp) * 0.93f, color = KwColors.OnDark))
    }
}

/** A small white pill over the village: an icon and a short text, such as "Army 12". */
@Composable
fun ResourceChip(icon: KwIcon, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .kwFrame(Corners.Circle, KwBrush.Glass, shadows = KwShadow.Float)
            .padding(start = 7.dp, end = 11.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        KwIconImage(icon, 18.dp)
        BasicText(text, style = Kw.type.number.copy(color = KwColors.Ink))
    }
}

/**
 * An icon and an amount, inline. [short] paints it red when you have too little.
 * [iconModifier] and [textModifier] move the icon or the number alone, as a reward does.
 */
@Composable
fun Amount(icon: KwIcon, text: String, modifier: Modifier = Modifier, short: Boolean = false, iconSize: Dp = 20.dp, large: Boolean = false, iconModifier: Modifier = Modifier, textModifier: Modifier = Modifier, color: Color = KwColors.Ink) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        KwIconImage(icon, iconSize, iconModifier)
        val style = if (large) Kw.type.titleLarge.copy(fontSize = Kw.type.titleLarge.fontSize * 1.24f) else Kw.type.amount
        BasicText(text, textModifier, style = style.copy(color = if (short) KwColors.Bad else color))
    }
}

/** A white card for running text over the village, so it reads on any sky. */
@Composable
fun GlassTablet(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .kwFrame(Corners(KwRadius.Row), KwBrush.Glass, shadows = KwShadow.Float)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

/**
 * The event tray under the profile: an icon in a white pill that opens into a title and a line of
 * detail. Collapsed, only the icon shows. The caller owns [expanded].
 */
@Composable
fun EventTray(icon: KwIcon, title: String, detail: String, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .kwAppear(AppearFrom.Start)
            .wrapContentSize()
            .kwFrame(Corners(24.dp), KwBrush.Glass, shadows = KwShadow.Float)
            .kwClickable(depth = 0.96f, onClick = onToggle)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).kwFrame(Corners.Circle, KwBrush.solid(KwColors.SunTint)), contentAlignment = Alignment.Center) { KwIconImage(icon, 25.dp) }
        AnimatedVisibility(expanded, enter = expandHorizontally(KwMotion.enter()) + fadeIn(KwMotion.enter()), exit = shrinkHorizontally(KwMotion.exit()) + fadeOut(KwMotion.exit())) {
            Column(Modifier.padding(start = 9.dp, end = 12.dp)) {
                BasicText(title, style = Kw.type.number.copy(color = KwColors.Ink))
                BasicText(detail, style = Kw.type.bodySmall.copy(color = KwColors.InkMuted))
            }
        }
    }
}
