package app.keepwell.ui.kit

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.semantics.Role
import app.keepwell.audio.Sfx
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The toggle: a crimson track with a gold knob when on, a parchment track when off. Faded when it cannot be used. */
@Composable
fun KwToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val knob by animateDpAsState(if (checked) 23.dp else 3.dp, KwMotion.move(KwMotion.Fast), label = "knob")
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .kwClickable(enabled = enabled, role = Role.Switch, depth = 0.94f) { onCheckedChange(!checked) }
            .size(46.dp, 26.dp)
            .kwFrame(
                Corners(13.dp),
                if (checked) KwBrush.vertical(KwColors.BannerHi, Color(0xFFC0393F)) else KwBrush.vertical(Color(0xFFB8A582), Color(0xFFD8C8A6)),
                rings = listOf(Ring(1.5.dp, if (checked) KwColors.BannerLo else Color(0xFFA88A5A))),
                shadows = listOf(BoxShadow(y = 2.dp, blur = 3.dp, color = Color.Black.copy(alpha = if (checked) 0.3f else 0.25f), inset = true)),
            )
    ) {
        Box(
            Modifier
                .offset(x = knob, y = 3.dp)
                .size(20.dp)
                .kwFrame(
                    Corners.Circle,
                    if (checked) KwBrush.disc(KwColors.BrassHi, KwColors.BronzeHi, KwColors.Bronze) else KwBrush.disc(Color(0xFFFFFAF0), Color(0xFFEDE3CC), Color(0xFFE0D2B4)),
                    shadows = listOf(BoxShadow(y = 1.dp, blur = 2.dp, color = Color.Black.copy(alpha = 0.4f))),
                )
        )
    }
}

/** A brass disc with a drawn plus or minus. */
@Composable
fun StepButton(plus: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 30.dp, enabled: Boolean = true, dim: Boolean = !enabled) {
    Box(
        modifier
            .kwClickable(depth = 0.86f, sound = if (enabled) Sfx.Tap else Sfx.Error, onClick = { if (enabled) onClick() })
            .size(size)
            // A dim button still takes the tap, so the caller can say why nothing happens. The alpha is
            // applied per draw, since an offscreen layer would clip the ring drawn outside the bounds.
            .graphicsLayer { alpha = if (dim) 0.45f else 1f; compositingStrategy = CompositingStrategy.ModulateAlpha }
            .kwFrame(Corners.Circle, KwBrush.disc(KwColors.BrassHi, KwColors.Brass, KwColors.BrassLo), rings = listOf(Ring(1.5.dp, KwColors.BronzeMid)))
            .drawBehind {
                val c = if (enabled) KwColors.InkSoft else KwColors.InkSoft.copy(alpha = 0.35f)
                val half = this.size.minDimension * 0.22f
                val mid = center
                drawLine(c, Offset(mid.x - half, mid.y), Offset(mid.x + half, mid.y), 2.6.dp.toPx(), StrokeCap.Round)
                if (plus) drawLine(c, Offset(mid.x, mid.y - half), Offset(mid.x, mid.y + half), 2.6.dp.toPx(), StrokeCap.Round)
            }
    )
}

/** A stepper: minus, the value, plus. [large] is the clock-sized one in the habit editor. */
@Composable
fun KwStepper(
    value: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    canDecrement: Boolean = true,
    canIncrement: Boolean = true,
) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (large) 22.dp else 6.dp),
    ) {
        StepButton(false, onDecrement, size = if (large) 34.dp else 30.dp, enabled = canDecrement)
        val style = if (large) Kw.type.hero.copy(fontFamily = Kw.type.title.fontFamily, fontSize = Kw.type.hero.fontSize * 0.76f, lineHeight = Kw.type.hero.lineHeight * 0.8f)
        else Kw.type.titleLarge.copy(fontSize = Kw.type.titleLarge.fontSize * 1.05f)
        BasicText(value, Modifier.defaultMinSize(minWidth = 22.dp), style = style.copy(color = KwColors.Ink, textAlign = TextAlign.Center))
        StepButton(true, onIncrement, size = if (large) 34.dp else 30.dp, enabled = canIncrement)
    }
}

/** A segmented choice: the options share a sunken tray and the chosen one is a raised tablet, which slides. */
@Composable
fun SegmentedChoice(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .kwFrame(Corners(KwRadius.Row), KwBrush.vertical(Color(0x2E7A5320), Color(0x2E7A5320)))
            .padding(3.dp)
    ) {
        val w = maxWidth / options.size.coerceAtLeast(1)
        val x by animateDpAsState(w * selected, KwMotion.move(KwMotion.Base), label = "segment")
        Box(Modifier.matchParentSize()) {
            Box(
                Modifier
                    .offset(x = x)
                    .width(w)
                    .fillMaxHeight()
                    .kwFrame(Corners(9.dp), KwBrush.Selected, rings = listOf(Ring(1.5.dp, KwColors.Bronze)))
            )
        }
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, label ->
                val ink by animateColorAsState(if (i == selected) KwColors.Ink else KwColors.InkFaint, KwMotion.move(KwMotion.Fast), label = "segmentInk")
                BasicText(
                    label,
                    Modifier
                        .weight(1f)
                        .kwClickable(role = Role.RadioButton, depth = 0.95f, sound = if (i != selected) Sfx.Tab else null) { onSelect(i) }
                        .padding(vertical = 7.dp),
                    style = Kw.type.amount.copy(color = ink, textAlign = TextAlign.Center),
                )
            }
        }
    }
}

/** A choice card with an icon over a label, as the resource picks in the habit editor. */
@Composable
fun ChoiceCard(icon: KwIcon, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, detail: String? = null) {
    Column(
        modifier
            .kwClickable(depth = 0.95f, onClick = onClick)
            .rowCard(selected = selected)
            .padding(top = 5.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KwIconImage(icon, 26.dp)
        BasicText(label, style = Kw.type.label.copy(fontFamily = Kw.type.title.fontFamily, color = if (selected) KwColors.Ink else KwColors.InkMuted))
        if (detail != null) BasicText(detail, style = Kw.type.bodySmall.copy(fontSize = Kw.type.bodySmall.fontSize * 0.92f, color = KwColors.Label))
    }
}

/**
 * Stars out of [max], from the icon set. Unearned stars are dulled. [raisedMiddle] lifts and
 * enlarges the middle star, as the battle result shows three.
 */
@Composable
fun StarRating(
    stars: Int,
    modifier: Modifier = Modifier,
    max: Int = 3,
    size: Dp = 18.dp,
    raisedMiddle: Boolean = false,
    /** Stamp the earned stars in one by one after this many ms, with a few sparks each, as a won battle does. Null fills them. */
    stampAfter: Int? = null,
    /** Called as each stamped star lands, with its index, for a haptic. */
    onStar: (Int) -> Unit = {},
) {
    Row(modifier, verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(if (raisedMiddle) 4.dp else 1.dp)) {
        val reduced = kwReducedMotion()
        for (i in 0 until max) {
            val middle = raisedMiddle && max == 3 && i == 1
            val s = if (middle) size * 1.28f else size
            if (stampAfter != null) {
                val at = stampAfter + i * KwMotion.StarGap
                val on = if (i < stars) 1 else 0
                Box(Modifier.padding(bottom = if (middle) size * 0.14f else 0.dp)) {
                    KwIconImage(KwIcon.Star, s, dull = true)
                    if (i < stars) KwIconImage(
                        KwIcon.Star, s,
                        Modifier
                            .kwBurst(on, CheerColors.Gold, count = 8, reach = s * 0.75f, delay = at + KwMotion.Stamp)
                            .kwStamp(on, from = 1.6f, delay = at, onLand = { onStar(i) }),
                    )
                }
            } else {
                // An earned star fills over its dull slot, one after another, with a small overshoot.
                val fill = remember { Animatable(if (reduced) 1f else 0f) }
                LaunchedEffect(i < stars) {
                    if (i < stars) fill.animateTo(1f, tween(KwMotion.Slow, KwMotion.Fast + i * KwMotion.Slow / 2, OvershootEasing))
                    else fill.snapTo(0f)
                }
                Box(Modifier.padding(bottom = if (middle) size * 0.14f else 0.dp)) {
                    KwIconImage(KwIcon.Star, s, dull = true)
                    if (i < stars) KwIconImage(
                        KwIcon.Star, s,
                        Modifier.graphicsLayer {
                            scaleX = fill.value
                            scaleY = fill.value
                            alpha = fill.value.coerceIn(0f, 1f)
                        },
                    )
                }
            }
        }
    }
}

/** States of a visible place on the campaign map. Locked places are hidden, so they have no marker. */
enum class PlaceState { Taken, Again, Next }

/**
 * The plaque that names a place on the campaign map. Taken places show their stars, Again adds
 * a raid-again line, and Next is the crimson plaque with an arrow pointing at the place.
 * A [compact] plaque shows only the stars, with an iron chip for a place to raid again: the map
 * keeps the names for the place that is picked, so a crowded map stays readable. A compact plaque
 * with a [glyph] shows that icon in place of the stars, on [crimson] for a fight that waits and
 * [dull] for one that is done, as the raider camp at the Hearth has it.
 */
@Composable
fun PlaceMarker(
    name: String, state: PlaceState, modifier: Modifier = Modifier, stars: Int = 0, againLabel: String = "Attack again", nextLabel: String = "Next",
    compact: Boolean = false, glyph: KwIcon? = null, crimson: Boolean = false, dull: Boolean = false,
) {
    if (compact && state == PlaceState.Next) {
        // As small as the star plaques and standing above its place like them; the card under
        // the map names the place.
        BasicText(
            nextLabel,
            modifier
                .kwFrame(
                    Corners(8.dp), KwBrush.vertical(Color(0xFFC9473E), Color(0xFF7A1C1E)),
                    rings = listOf(Ring(1.5.dp, KwColors.BronzeHi), Ring(2.5.dp, KwColors.Outline)),
                    shadows = listOf(
                        BoxShadow(y = 0.dp, blur = 14.dp, color = Color(0x99FFBE5A)),
                        BoxShadow(y = 3.dp, blur = 6.dp, color = Color.Black.copy(alpha = 0.45f)),
                    ),
                )
                .padding(horizontal = 10.dp, vertical = 3.dp),
            style = Kw.type.caption.copy(color = Color(0xFFFFD98A), letterSpacing = Kw.type.caption.letterSpacing * 1.6f),
        )
        return
    }
    if (compact) {
        Row(
            modifier
                .kwFrame(
                    Corners(8.dp),
                    if (crimson) KwBrush.vertical(Color(0xFFC9473E), Color(0xFF7A1C1E)) else KwBrush.vertical(KwColors.WoodHi, KwColors.Wood),
                    rings = listOf(Ring(1.dp, if (crimson) KwColors.BronzeHi else KwColors.Bronze), Ring(2.dp, KwColors.OutlineDeep)),
                    shadows = listOf(BoxShadow(y = 3.dp, blur = 6.dp, color = Color.Black.copy(alpha = 0.45f))),
                )
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (glyph != null) KwIconImage(glyph, 18.dp, dull = dull) else StarRating(stars, size = 12.dp)
            if (state == PlaceState.Again) KwIconImage(KwIcon.Iron, 13.dp)
        }
        return
    }
    when (state) {
        PlaceState.Next -> Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(16.dp, 22.dp).drawBehind {
                val p = Path().apply {
                    moveTo(size.width * 0.875f, size.height * 0.09f)
                    lineTo(size.width * 0.875f, size.height * 0.91f)
                    lineTo(size.width * 0.125f, size.height * 0.5f)
                    close()
                }
                drawPath(p, KwColors.BronzeHi)
                drawPath(p, KwColors.Outline, style = Stroke(1.8.dp.toPx(), join = StrokeJoin.Round))
            })
            Column(
                Modifier
                    .offset(x = (-1).dp)
                    .kwFrame(
                        Corners(10.dp), CssRadial(0.5f, 0.25f, false, listOf(0f to Color(0xFFC9473E), 0.85f to Color(0xFF6E161A))),
                        rings = listOf(Ring(2.dp, KwColors.BronzeHi), Ring(3.5.dp, KwColors.Outline)),
                        shadows = listOf(
                            BoxShadow(y = 0.dp, blur = 18.dp, color = Color(0x99FFBE5A)),
                            BoxShadow(y = 5.dp, blur = 10.dp, color = Color.Black.copy(alpha = 0.45f)),
                        ),
                    )
                    .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BasicText(nextLabel, style = Kw.type.caption.copy(color = Color(0xFFFFD98A), letterSpacing = Kw.type.caption.letterSpacing * 1.6f))
                BasicText(name, style = Kw.type.title.copy(color = KwColors.LightWarm))
            }
        }
        else -> Column(
            modifier
                .kwFrame(
                    Corners(10.dp), KwBrush.vertical(KwColors.WoodHi, KwColors.Wood),
                    rings = listOf(Ring(1.5.dp, KwColors.Bronze), Ring(2.5.dp, KwColors.OutlineDeep)),
                    shadows = listOf(BoxShadow(y = 4.dp, blur = 8.dp, color = Color.Black.copy(alpha = 0.45f))),
                )
                .padding(start = 10.dp, end = 10.dp, top = 3.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(name, style = Kw.type.number.copy(color = KwColors.LightWarm))
            StarRating(stars, size = 13.dp)
            if (state == PlaceState.Again) Row(
                Modifier
                    .padding(top = 2.dp)
                    .drawBehind { drawRoundRect(Color(0x4D000000), cornerRadius = CornerRadius(6.dp.toPx())) }
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                KwIconImage(KwIcon.Iron, 14.dp)
                BasicText(againLabel, style = Kw.type.caption.copy(fontFamily = Kw.type.body.fontFamily, color = Color(0xFFE3E9EE)))
            }
        }
    }
}

/** A labelled text field look, for editors. The field itself stays with the screen. */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    BasicText(text, modifier.padding(top = 9.dp, bottom = 3.dp), style = Kw.type.label.copy(color = KwColors.Label))
}

/** A parchment input well showing [text]. Screens put a BasicTextField inside the same frame. */
@Composable
fun FieldWell(text: String, modifier: Modifier = Modifier, emphasis: Boolean = false) {
    Box(
        modifier
            .fillMaxWidth()
            .height(40.dp)
            .kwFrame(
                Corners(KwRadius.Field), KwBrush.vertical(Color(0xD9FFFCF2), Color(0xD9FFFCF2)),
                rings = listOf(Ring(1.dp, Color(0x4D7A5320))),
                shadows = listOf(BoxShadow(y = 2.dp, blur = 3.dp, color = Color(0x407A5320), inset = true)),
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicText(text, style = (if (emphasis) Kw.type.titleSmall else Kw.type.bodyLarge).copy(fontSize = Kw.type.title.fontSize * 0.95f, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = KwColors.Ink))
    }
}

/** Past the end and back, for a star popping into place. */
private val OvershootEasing = Easing { t ->
    val s = 2.2f
    val u = t - 1f
    u * u * ((s + 1) * u + s) + 1f
}
