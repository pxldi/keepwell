package app.keepwell.ui.kit

import androidx.compose.foundation.Image
import app.keepwell.audio.Sfx
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Where a habit stands today, or on one day of a week strip. */
enum class MarkState { Open, Kept, Missed, Now }

/**
 * The green badge that marks a kept habit, or the empty ring waiting for one. A missed day is a
 * faint filled dot; Now is the ring for today, in coral.
 */
@Composable
fun KeptMark(state: MarkState, modifier: Modifier = Modifier, size: Dp = 34.dp) {
    // A mark earned while the owner watches stamps down, squashes and settles; one already there just sits.
    val stamped = rememberCheer(state == MarkState.Kept)
    if (state == MarkState.Kept) {
        KwIconImage(KwIcon.Seal, size + 2.dp, modifier.kwStamp(stamped))
        return
    }
    Box(
        modifier.size(size).drawBehind {
            val w = 2.5.dp.toPx()
            val r = this.size.minDimension / 2 - w
            when (state) {
                MarkState.Missed -> drawCircle(KwColors.Well, r)
                MarkState.Now -> {
                    drawCircle(KwColors.CoralTint, r)
                    drawCircle(KwColors.Coral, r, style = Stroke(w))
                }
                else -> {
                    drawCircle(KwColors.Card, r)
                    drawCircle(KwColors.Edge, r, style = Stroke(w))
                }
            }
        },
    )
}

/**
 * A habit in the Today list: the mark, the name, a line of detail and the reward. A kept habit
 * steps back (lighter card, softer title) so the open ones read first.
 */
@Composable
fun HabitRow(
    title: String,
    detail: String,
    rewardIcon: KwIcon,
    reward: String,
    state: MarkState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val kept = state == MarkState.Kept
    // Keeping a habit plays its own sound, so the row's tap stays quiet.
    ListRow(onClick, modifier, faded = kept, vertical = 6.dp, sound = null) {
        KeptMark(state)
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
            .padding(horizontal = 14.dp, vertical = vertical + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

/** The quiet version of a row's card, for what is done: no shadow, and the page shows through. */
@Composable
internal fun Modifier.fadedCard() = kwFrame(Corners(KwRadius.Row), KwBrush.solid(KwColors.Card.copy(alpha = 0.55f)))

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
 * Locked greys the thumbnail and shows [lockLabel] on a badge.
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
                            KwColors.LeafTint, size = size.copy(width = size.width * busy),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(KwRadius.Row.toPx()),
                        )
                    } else Modifier
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .alpha(if (state == BuildingState.Locked) 0.75f else 1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    thumbnail, null,
                    Modifier
                        .size(52.dp)
                        .kwFrame(Corners(KwRadius.Field), KwBrush.solid(KwColors.SunTint))
                        .clip(Corners(KwRadius.Field).shape),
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
 * The badge on something not open yet. With [label] (a level such as "IV") it shows the label;
 * without, the lock icon.
 */
@Composable
fun LockBadge(label: String?, modifier: Modifier = Modifier, size: Dp = 34.dp) {
    Box(
        modifier.size(size).kwFrame(Corners.Circle, if (label == null) KwBrush.Card else KwBrush.solid(KwColors.InkSoft), shadows = KwShadow.Row),
        contentAlignment = Alignment.Center,
    ) {
        if (label == null) KwIconImage(KwIcon.Lock, size * 0.62f)
        else BasicText(label, style = Kw.type.number.copy(color = KwColors.OnDark))
    }
}

/** A number over its label, as the profile's three stats. */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier.rowCard().padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(value, style = Kw.type.titleLarge.copy(fontSize = Kw.type.titleLarge.fontSize * 1.05f, color = KwColors.Ink))
        BasicText(label, style = Kw.type.label.copy(color = KwColors.Label))
    }
}

/** A progress bar with its label written across it, such as "18 of 30". */
@Composable
fun LabeledProgressBar(fraction: Float, label: String, modifier: Modifier = Modifier, fill: KwFill = KwFill.Embers, height: Dp = 24.dp) {
    Box(
        modifier.fillMaxWidth().height(height).kwFrame(Corners.Circle, KwBrush.solid(fill.tint)).clip(Corners.Circle.shape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(animatedFill(fraction)).height(height).kwFrame(Corners.Circle, KwBrush.vertical(fill.top, fill.bottom)))
        BasicText(label, style = Kw.type.number.copy(fontSize = Kw.type.number.fontSize * 0.93f, color = KwColors.Ink))
    }
}

/** A row's trailing chevron, from the icon set. */
@Composable
fun Chevron(modifier: Modifier = Modifier) = KwIconImage(KwIcon.Forward, 15.dp, modifier.alpha(0.55f))
