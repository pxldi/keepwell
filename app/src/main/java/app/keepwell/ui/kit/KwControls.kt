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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The toggle: a leaf-green track when on, a grey one when off, with a white knob. Faded when it cannot be used. */
@Composable
fun KwToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val knob by animateDpAsState(if (checked) 23.dp else 3.dp, KwMotion.move(KwMotion.Fast), label = "knob")
    val track by animateColorAsState(if (checked) KwColors.Leaf else KwColors.Edge, KwMotion.move(KwMotion.Fast), label = "track")
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .kwClickable(enabled = enabled, role = Role.Switch, depth = 0.94f) { onCheckedChange(!checked) }
            .size(50.dp, 30.dp)
            .kwFrame(Corners.Circle, KwBrush.solid(track)),
    ) {
        Box(
            Modifier
                .offset(x = knob, y = 3.dp)
                .size(24.dp)
                .kwFrame(Corners.Circle, KwBrush.Card, shadows = listOf(BoxShadow(y = 1.dp, blur = 4.dp, color = KwColors.Shade.copy(alpha = 0.25f)))),
        )
    }
}

/** A round button with a drawn plus or minus. */
@Composable
fun StepButton(plus: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 34.dp, enabled: Boolean = true, dim: Boolean = !enabled) {
    Box(
        modifier
            .kwClickable(depth = 0.86f, sound = if (enabled) Sfx.Tap else Sfx.Error, onClick = { if (enabled) onClick() })
            .size(size)
            // A dim button still takes the tap, so the caller can say why nothing happens.
            .graphicsLayer { alpha = if (dim) 0.45f else 1f; compositingStrategy = CompositingStrategy.ModulateAlpha }
            .kwFrame(Corners.Circle, KwBrush.Well)
            .drawBehind {
                val c = if (enabled) KwColors.InkSoft else KwColors.InkSoft.copy(alpha = 0.35f)
                val half = this.size.minDimension * 0.19f
                val mid = center
                drawLine(c, Offset(mid.x - half, mid.y), Offset(mid.x + half, mid.y), 2.8.dp.toPx(), StrokeCap.Round)
                if (plus) drawLine(c, Offset(mid.x, mid.y - half), Offset(mid.x, mid.y + half), 2.8.dp.toPx(), StrokeCap.Round)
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
        StepButton(false, onDecrement, size = if (large) 44.dp else 34.dp, enabled = canDecrement)
        val style = if (large) Kw.type.hero.copy(fontSize = Kw.type.hero.fontSize * 0.9f, lineHeight = Kw.type.hero.lineHeight * 0.9f)
        else Kw.type.titleLarge.copy(fontSize = Kw.type.titleLarge.fontSize * 1.05f)
        BasicText(value, Modifier.defaultMinSize(minWidth = 22.dp), style = style.copy(color = KwColors.Ink, textAlign = TextAlign.Center))
        StepButton(true, onIncrement, size = if (large) 44.dp else 34.dp, enabled = canIncrement)
    }
}

/** A segmented choice: the options share a sunken tray and the chosen one is a white pill, which slides. */
@Composable
fun SegmentedChoice(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .kwFrame(Corners.Circle, KwBrush.Well)
            .padding(4.dp)
    ) {
        val w = maxWidth / options.size.coerceAtLeast(1)
        val x by animateDpAsState(w * selected, KwMotion.move(KwMotion.Base), label = "segment")
        Box(Modifier.matchParentSize()) {
            Box(
                Modifier
                    .offset(x = x)
                    .width(w)
                    .fillMaxHeight()
                    .kwFrame(Corners.Circle, KwBrush.Card, shadows = KwShadow.Row)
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
                        .padding(vertical = 9.dp),
                    style = Kw.type.number.copy(color = ink, textAlign = TextAlign.Center),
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
            .padding(top = 10.dp, bottom = 9.dp, start = 4.dp, end = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KwIconImage(icon, 30.dp)
        BasicText(label, Modifier.padding(top = 3.dp), style = Kw.type.tile.copy(color = if (selected) KwColors.CoralDeep else KwColors.Ink))
        if (detail != null) BasicText(detail, style = Kw.type.caption.copy(color = KwColors.InkFaint))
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
    /** Shows the earned stars filled at once, for a rating Godot draws from a picture (WorldPin). */
    still: Boolean = false,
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
                        if (still) Modifier else Modifier.graphicsLayer {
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
 * The white tag that names a place on the campaign map. Taken places show their stars, Again adds
 * a raid-again line, and Next is the coral tag with an arrow pointing at the place.
 * A [compact] tag shows only the stars, with an iron chip for a place to raid again: the map
 * keeps the names for the place that is picked, so a crowded map stays readable. A compact tag
 * with a [glyph] shows that icon in place of the stars, on [hot] for a fight that waits and
 * [dull] for one that is done, as the raider camp at the Hearth has it.
 */
@Composable
fun PlaceMarker(
    name: String, state: PlaceState, modifier: Modifier = Modifier, stars: Int = 0, againLabel: String = "Attack again", nextLabel: String = "Next",
    compact: Boolean = false, glyph: KwIcon? = null, hot: Boolean = false, dull: Boolean = false,
) {
    if (compact && state == PlaceState.Next) {
        // As small as the star tags and standing above its place like them; the card under the map
        // names the place.
        BasicText(
            nextLabel,
            modifier
                .kwFrame(Corners.Circle, KwBrush.solid(KwColors.Coral), rings = listOf(Ring(2.dp, KwColors.Card)), shadows = KwShadow.Float)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            style = Kw.type.number.copy(color = KwColors.OnDark),
        )
        return
    }
    if (compact) {
        Row(
            modifier
                .kwFrame(Corners.Circle, if (hot) KwBrush.solid(KwColors.Coral) else KwBrush.Glass, shadows = KwShadow.Float)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (glyph != null) KwIconImage(glyph, 18.dp, dull = dull) else StarRating(stars, size = 13.dp, still = true)
            if (state == PlaceState.Again) KwIconImage(KwIcon.Iron, 14.dp)
        }
        return
    }
    when (state) {
        PlaceState.Next -> Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp, 18.dp).drawBehind {
                val p = Path().apply {
                    moveTo(size.width, 0f)
                    quadraticTo(-size.width * 0.7f, size.height / 2, size.width, size.height)
                    close()
                }
                drawPath(p, KwColors.Coral)
            })
            Column(
                Modifier
                    .offset(x = (-1).dp)
                    .kwFrame(Corners(KwRadius.Small), KwBrush.solid(KwColors.Coral), shadows = KwShadow.Float)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BasicText(nextLabel, style = Kw.type.caption.copy(color = KwColors.OnDark))
                BasicText(name, style = Kw.type.title.copy(color = KwColors.OnDark))
            }
        }
        else -> Column(
            modifier
                .kwFrame(Corners(KwRadius.Small), KwBrush.Glass, shadows = KwShadow.Float)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(name, style = Kw.type.number.copy(color = KwColors.Ink))
            StarRating(stars, size = 14.dp, still = true)
            if (state == PlaceState.Again) Row(
                Modifier.padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                KwIconImage(KwIcon.Iron, 14.dp)
                BasicText(againLabel, style = Kw.type.caption.copy(color = KwColors.InkMuted))
            }
        }
    }
}

/** A labelled text field look, for editors. The field itself stays with the screen. */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    BasicText(text, modifier.padding(start = 4.dp, top = 14.dp, bottom = 5.dp), style = Kw.type.label.copy(color = KwColors.Label))
}

/** The ground of an input: white with a hairline. A text field sits in the same one. */
fun Modifier.kwField(): Modifier =
    kwFrame(Corners(KwRadius.Field), KwBrush.Card, rings = listOf(Ring(1.5.dp, KwColors.Line)))

/** An input showing [text]. Screens put a BasicTextField on the same [kwField]. */
@Composable
fun FieldWell(text: String, modifier: Modifier = Modifier, emphasis: Boolean = false) {
    Box(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .kwField()
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicText(text, style = (if (emphasis) Kw.type.title else Kw.type.bodyLarge).copy(color = KwColors.Ink))
    }
}

/** Past the end and back, for a star popping into place. */
private val OvershootEasing = Easing { t ->
    val s = 2.2f
    val u = t - 1f
    u * u * ((s + 1) * u + s) + 1f
}
