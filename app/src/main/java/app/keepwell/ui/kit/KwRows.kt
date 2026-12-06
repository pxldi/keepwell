package app.keepwell.ui.kit

import androidx.compose.foundation.Image
import androidx.compose.animation.core.Animatable
import app.keepwell.audio.Sfx
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Where a habit stands today, or on one day of a week strip. */
enum class SealState { Open, Kept, Missed, Now }

/**
 * The wax seal that marks a kept habit, or the dashed slot waiting for one. Missed days are a
 * faint filled slot; Now is the slot for today, ringed in ember.
 */
@Composable
fun WaxSeal(state: SealState, modifier: Modifier = Modifier, size: Dp = 34.dp) {
    // A seal pressed while the owner watches lands from above with a thump; one already kept just sits there.
    val stamp = remember { Animatable(1f) }
    var was by remember { mutableStateOf(state) }
    val reduced = kwReducedMotion()
    LaunchedEffect(state) {
        if (state == SealState.Kept && was != SealState.Kept && !reduced) {
            stamp.snapTo(1.6f)
            stamp.animateTo(1f, tween(KwMotion.Base, easing = KwMotion.Enter))
        }
        was = state
    }
    if (state == SealState.Kept) {
        KwIconImage(
            KwIcon.Seal, size + 2.dp,
            modifier.graphicsLayer {
                scaleX = stamp.value
                scaleY = stamp.value
                alpha = (2.2f - stamp.value * 1.2f).coerceIn(0f, 1f)
            },
        )
        return
    }
    Box(
        modifier.size(size).drawBehind {
            val w = 2.dp.toPx()
            val r = this.size.minDimension / 2 - w / 2
            val fill = if (state == SealState.Missed) Color(0x147A5320) else Color(0x66FFFAEC)
            drawCircle(fill, r)
            when (state) {
                SealState.Now -> {
                    drawCircle(Color(0x99FF8A1F), r + 3.dp.toPx(), style = Stroke(4.dp.toPx()))
                    drawCircle(Color(0xFFD9541C), r, style = Stroke(w))
                }
                else -> drawCircle(
                    if (state == SealState.Missed) Color(0x4D7A5320) else Color(0x807A5320), r,
                    style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
                )
            }
        }
    )
}

/**
 * A habit in the Today list: the seal, the name, a line of detail and the reward. A kept habit
 * steps back (lighter card, softer title) so the open ones read first.
 */
@Composable
fun HabitRow(
    title: String,
    detail: String,
    rewardIcon: KwIcon,
    reward: String,
    state: SealState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val kept = state == SealState.Kept
    // Keeping a habit plays its own sound, so the row's tap stays quiet.
    ListRow(onClick, modifier, faded = kept, vertical = 6.dp, sound = null) {
        WaxSeal(state)
        RowText(title, detail, Modifier.weight(1f), titleColor = if (kept) KwColors.InkFaint else KwColors.Ink)
        Amount(rewardIcon, reward)
    }
}

/**
 * The plain list row every sheet uses: a card with a leading slot, text and a trailing slot.
 * Compose rows from it when no specific row fits.
 */
@Composable
fun ListRow(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    faded: Boolean = false,
    live: Boolean = false,
    vertical: Dp = 8.dp,
    sound: Sfx? = Sfx.Tap,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier
            .kwAppear()
            .then(if (onClick != null) Modifier.kwClickable(depth = 0.98f, sound = sound, onClick = onClick) else Modifier)
            .fillMaxWidth()
            .then(if (faded) Modifier.fadedCard() else Modifier.rowCard(live = live))
            .padding(horizontal = 10.dp, vertical = vertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun Modifier.fadedCard() = kwFrame(Corners(KwRadius.Row), KwBrush.vertical(Color(0x66FFFAEC), Color(0x66FFFAEC)))
    .drawBehind {
        val w = 1.dp.toPx()
        drawRoundRect(
            KwColors.RowLine, Offset(w / 2, w / 2), androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
            androidx.compose.ui.geometry.CornerRadius(KwRadius.Row.toPx()), style = Stroke(w),
        )
    }

/** A row's title over its detail line. */
@Composable
fun RowText(title: String, detail: String?, modifier: Modifier = Modifier, titleColor: Color = KwColors.Ink, large: Boolean = false) {
    Column(modifier) {
        BasicText(title, style = (if (large) Kw.type.titleLarge else Kw.type.title).copy(color = titleColor), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (detail != null) BasicText(detail, Modifier.padding(top = 2.dp), style = Kw.type.bodySmall.copy(color = KwColors.InkFaint))
    }
}

/** What a building card can be doing. */
enum class BuildingState { Ready, Busy, Short, Locked }

/**
 * A building in the Build sheet: thumbnail, name, what the build does, how long it takes and
 * what it costs. Busy fills the card with green up to [progress]; Short paints the cost red;
 * Locked greys the thumbnail and shows [lockLabel] on a wax badge.
 */
@Composable
fun BuildingCard(
    name: String,
    detail: String,
    thumbnail: Painter,
    time: String,
    costIcon: KwIcon,
    cost: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: BuildingState = BuildingState.Ready,
    progress: Float = 0f,
    lockLabel: String? = null,
) {
    val busy = if (state == BuildingState.Busy) animatedFill(progress) else 0f
    Box(modifier.kwAppear().kwClickable(depth = 0.98f, onClick = onClick).fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .rowCard()
                .then(
                    if (state == BuildingState.Busy) Modifier.drawBehind {
                        drawRoundRect(
                            Color(0x59A7D65A), size = size.copy(width = size.width * busy),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(KwRadius.Row.toPx()),
                        )
                    } else Modifier
                )
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .alpha(if (state == BuildingState.Locked) 0.75f else 1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    thumbnail, null,
                    Modifier
                        .size(52.dp)
                        .kwFrame(Corners(10.dp), KwBrush.vertical(KwColors.SelectedHi, KwColors.Brass), rings = listOf(Ring(1.5.dp, KwColors.BronzeMid)))
                        .clip(Corners(10.dp).shape),
                    contentScale = ContentScale.Crop,
                    colorFilter = if (state == BuildingState.Locked) Greyed else null,
                )
                if (state == BuildingState.Locked) LockBadge(lockLabel, size = 30.dp)
            }
            RowText(name, detail, Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                BasicText(time, style = Kw.type.number.copy(fontSize = Kw.type.number.fontSize * 0.93f, color = KwColors.InkMuted))
                Amount(costIcon, cost, short = state == BuildingState.Short, iconSize = 15.dp)
            }
        }
    }
}

private val Greyed = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.15f) })

/**
 * The crimson wax badge on something not open yet. With [label] (a level such as "IV") it shows
 * the label; without, the lock icon.
 */
@Composable
fun LockBadge(label: String?, modifier: Modifier = Modifier, size: Dp = 34.dp) {
    if (label == null) {
        Box(
            modifier.size(size).kwFrame(Corners.Circle, KwBrush.disc(KwColors.BrassHi, KwColors.Brass, KwColors.BrassLo), rings = listOf(Ring(1.5.dp, KwColors.BronzeMid))),
            contentAlignment = Alignment.Center,
        ) { KwIconImage(KwIcon.Lock, size * 0.7f) }
        return
    }
    Box(
        modifier
            .size(size)
            .rotate(-6f)
            .kwFrame(Corners.Circle, KwBrush.WaxSeal, shadows = listOf(BoxShadow(y = 2.dp, blur = 6.dp, color = Color.Black.copy(alpha = 0.5f)))),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, style = Kw.type.number.copy(color = Color(0xFFF8D9C0)))
    }
}

/** A number over a small-caps label, as the profile's three stats. */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier.rowCard().padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(value, style = Kw.type.titleLarge.copy(fontSize = Kw.type.titleLarge.fontSize * 1.05f, color = KwColors.Ink))
        BasicText(label, style = Kw.type.label.copy(fontSize = Kw.type.label.fontSize * 0.96f, color = KwColors.Label))
    }
}

/** A progress bar with its label written across it, such as "18 of 30". */
@Composable
fun LabeledProgressBar(fraction: Float, label: String, modifier: Modifier = Modifier, fill: KwFill = KwFill.Embers, height: Dp = 22.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .kwFrame(Corners(height / 2), KwBrush.vertical(Color(0x2E3A240C), Color(0x2E3A240C)))
            .drawBehind {
                val w = 1.5.dp.toPx()
                drawRoundRect(
                    Color(0x667A5320), Offset(w / 2, w / 2), androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                    androidx.compose.ui.geometry.CornerRadius(size.height / 2 - w / 2), style = Stroke(w),
                )
            }
            .padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(animatedFill(fraction))
                .height(height - 4.dp)
                .kwFrame(Corners(height / 2 - 2.dp), KwBrush.vertical(fill.top, fill.bottom))
        )
        BasicText(label, style = Kw.type.number.copy(color = Color(0xFF2A1A0C)))
    }
}

/** A row's trailing chevron, from the icon set. */
@Composable
fun Chevron(modifier: Modifier = Modifier) = KwIconImage(KwIcon.Forward, 18.dp, modifier)
