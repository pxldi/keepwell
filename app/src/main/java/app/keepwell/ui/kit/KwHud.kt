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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * A storage chip from the HUD's top right: the resource icon and the amount on dark glass. A
 * [large] chip (gold/timber, dew/food, and iron) fills its full interior height behind the icon
 * and number with a vertical resource gradient and glossy highlight for how full the store is; a
 * small chip (embers) shows only the icon and shadowed number. A [fresh] chip, a resource the
 * owner has just met, gets a gold rim and a glow. A [full] chip, a store at its limit, gets a
 * bright gold rim so the owner sees at once that more will wait in the piles.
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
    val r = if (large) 13.dp else 10.dp
    val ringWidth = if (fresh || full) 2.dp else 1.5.dp
    val innerR = r - ringWidth
    Box(
        modifier
            .then(if (fresh) Modifier.freshGlow(r) else Modifier)
            .width(if (large) LargeChipWidth else SmallChipWidth)
            .height(if (large) 40.dp else 30.dp)
            .kwFrame(Corners(r), KwBrush.vertical(KwColors.Glass, KwColors.Glass), shadows = listOf(BoxShadow(y = 2.dp, blur = 6.dp, color = Color.Black.copy(alpha = 0.35f))))
            .glassRing(r, if (fresh || full) KwColors.GoldHi else KwColors.GlassRing, ringWidth),
    ) {
        if (large) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(ringWidth)
                    .clip(RoundedCornerShape(innerR)),
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fillTo.value)
                        .clip(RoundedCornerShape(innerR))
                        .background(Brush.verticalGradient(listOf(fill.top, fill.bottom))),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.48f)
                            .background(Color.White.copy(alpha = 0.22f)),
                    )
                }
            }
        }
        Row(
            Modifier
                .fillMaxSize()
                .padding(start = if (large) 6.dp else 4.dp, end = if (large) 10.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KwIconImage(
                icon, if (large) 30.dp else 22.dp,
                Modifier
                    .onGloballyPositioned { c ->
                        spot = c.boundsInRoot().center
                        if (key != null) flights?.place(key, spot)
                    }
                    .graphicsLayer { scaleX = bump.value; scaleY = bump.value },
            )
            Spacer(Modifier.width(if (large) 8.dp else 4.dp))
            if (large) {
                OutlinedNumber(format(shown.value.roundToInt()), 21.sp)
            } else {
                OutlinedNumber(format(shown.value.roundToInt()), 15.sp, outline = 3.dp)
            }
        }
    }
}

/** A large chip's width. Two small chips side by side with [SmallChipGap] between fill the same width. */
val LargeChipWidth = 144.dp
val SmallChipGap = 6.dp
val SmallChipWidth = (LargeChipWidth - SmallChipGap) / 2

/** A HUD number in cream with a dark outline and drop shadow, so it reads on bright fills, dark glass, grass and cloud. */
@Composable
fun OutlinedNumber(text: String, size: TextUnit, modifier: Modifier = Modifier, outline: Dp = 3.5.dp) {
    val w = with(LocalDensity.current) { outline.toPx() }
    val base = Kw.type.number.copy(fontSize = size, lineHeight = size)
    Box(modifier) {
        BasicText(text, style = base.copy(color = KwColors.OutlineDeep, drawStyle = Stroke(w, join = StrokeJoin.Round)))
        BasicText(
            text,
            style = base.copy(
                color = KwColors.LightCream,
                shadow = Shadow(KwColors.OutlineDeep, Offset(0f, 1.5f), blurRadius = 3f),
            ),
        )
    }
}

/** A warm glow round a chip that just arrived. It draws outside the chip. */
private fun Modifier.freshGlow(r: Dp): Modifier = drawBehind {
    val g = 10.dp.toPx()
    drawRoundRect(
        Brush.radialGradient(listOf(Color(0xCCFFD66A), Color(0x00FFD66A)), center = center, radius = size.width / 2 + g),
        topLeft = Offset(-g, -g), size = Size(size.width + 2 * g, size.height + 2 * g), cornerRadius = CornerRadius(r.toPx() + g),
    )
}

/** How far a [KwPopover]'s notch stands above its body. */
val PopoverNotch = 8.dp

/**
 * A small parchment card in a bronze rim with a notch on its top edge that points up at what it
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
                // The notch goes over the frame's rings, so it reads as one piece with the card.
                val cx = size.width - notchFromEnd.toPx()
                val h = PopoverNotch.toPx()
                val half = h * 1.1f
                fun tri(grow: Float, base: Float, color: Color) {
                    val p = Path().apply {
                        moveTo(cx - half - grow, base)
                        lineTo(cx, -h - grow)
                        lineTo(cx + half + grow, base)
                        close()
                    }
                    drawPath(p, color)
                }
                tri(3.5.dp.toPx(), 0f, KwColors.Outline)
                tri(2.dp.toPx(), 0f, KwColors.Bronze)
                tri(0f, 1.5.dp.toPx(), KwColors.ParchmentHi)
            }
            .kwFrame(Corners(KwRadius.Row), KwBrush.Parchment, rings = KwShadow.SheetRings, shadows = listOf(BoxShadow(y = 4.dp, blur = 12.dp, color = Color.Black.copy(alpha = 0.45f))))
            .padding(horizontal = 12.dp, vertical = 10.dp),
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

@Composable
internal fun Modifier.glassRing(r: Dp, color: Color = KwColors.GlassRing, width: Dp = 1.5.dp): Modifier = drawBehind {
    val w = width.toPx()
    drawRoundRect(
        color, topLeft = Offset(w / 2, w / 2),
        size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(r.toPx() - w / 2),
        style = androidx.compose.ui.graphics.drawscope.Stroke(w),
    )
}

/**
 * The profile badge in the HUD's top left: the hearth flame in a bronze medallion, the
 * level on a gold coin, and the name on a crimson banner. [settings] puts a cog at the banner's end,
 * so the badge reads as the way into the settings and not only as a level.
 */
@Composable
fun ProfileBadge(name: String, title: String, level: Int, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, settings: Boolean = false) {
    Row(modifier.then(if (onClick != null) Modifier.kwClickable(depth = 0.97f, onClick = onClick) else Modifier), verticalAlignment = Alignment.CenterVertically) {
        FlameMedallion(level, Modifier.zIndex(1f))
        Row(
            Modifier
                .offset(x = (-14).dp)
                .kwFrame(
                    Corners(0.dp, 10.dp, 10.dp, 0.dp), KwBrush.vertical(KwColors.BannerHi, KwColors.BannerLo),
                    shadows = listOf(BoxShadow(y = 3.dp, blur = 8.dp, color = Color.Black.copy(alpha = 0.45f))),
                )
                .glassRing(0.dp, Color(0x99F2D08A))
                .padding(start = 22.dp, end = if (settings) 10.dp else 14.dp, top = 5.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                BasicText(name, style = Kw.type.banner.copy(color = KwColors.LightWarm))
                BasicText(title, style = Kw.type.caption.copy(color = Color(0xFFF2C9A0)))
            }
            if (settings) KwIconImage(KwIcon.Settings, 20.dp, Modifier.padding(start = 10.dp))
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
 * [iconModifier] and [textModifier] move the icon or the number alone, as a reward does. On dark
 * smoke, pass a light [color].
 */
@Composable
fun Amount(icon: KwIcon, text: String, modifier: Modifier = Modifier, short: Boolean = false, iconSize: Dp = 20.dp, large: Boolean = false, iconModifier: Modifier = Modifier, textModifier: Modifier = Modifier, color: Color = KwColors.Ink) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        KwIconImage(icon, iconSize, iconModifier)
        val style = if (large) Kw.type.titleLarge.copy(fontSize = Kw.type.titleLarge.fontSize * 1.24f) else Kw.type.amount
        BasicText(text, textModifier, style = style.copy(color = if (short) KwColors.Short else color))
    }
}

/**
 * A dark smoke tablet for running text over the village, in the event tray's glass, so light text
 * reads on any sky.
 */
@Composable
fun SmokeTablet(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .kwFrame(Corners(14.dp), KwBrush.vertical(KwColors.Glass, KwColors.Glass))
            .glassRing(14.dp, KwColors.GlassRing, 1.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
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
