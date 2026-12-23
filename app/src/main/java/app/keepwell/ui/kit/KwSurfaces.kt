package app.keepwell.ui.kit

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.keepwell.audio.Sfx

/** A card on the page, or one that floats over the village and lets a little of it through. */
enum class PanelStyle { Card, Glass }

/** A round card with a soft shadow. */
@Composable
fun FramedPanel(
    modifier: Modifier = Modifier,
    style: PanelStyle = PanelStyle.Card,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = style == PanelStyle.Glass
    Column(
        modifier
            .kwFrame(Corners(KwRadius.Card), if (glass) KwBrush.Glass else KwBrush.Card, shadows = if (glass) KwShadow.Float else KwShadow.Card)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * The sheet every menu slides up in: a grip, the title at the left with a close button at the right,
 * the body on the warm page, and an optional bar at the foot for [SheetTabs] or buttons.
 * [leading] sits before the title, for a [BackButton], or a [HeaderNote] after it.
 */
@Composable
fun KwSheet(
    title: String,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.kwFrame(Corners.top(KwRadius.Sheet), KwBrush.Page, shadows = KwShadow.Card)) {
        Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp).size(38.dp, 4.dp).kwFrame(Corners.Circle, KwBrush.solid(KwColors.Edge)))
        SheetHeader(title, onClose, leading)
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).padding(horizontal = KwSpace.Sheet).padding(top = 2.dp, bottom = 12.dp), content = content)
        if (bottomBar != null) bottomBar()
    }
}

/**
 * The line with a title, [leading] before it and the close button at the right. A full screen with
 * no sheet (Focus) wears it [floating], as a card of its own under the status bar.
 */
@Composable
fun SheetHeader(
    title: String,
    onClose: (() -> Unit)?,
    leading: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    floating: Boolean = false,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(58.dp)
            .then(if (floating) Modifier.kwFrame(Corners(KwRadius.Card), KwBrush.Glass, shadows = KwShadow.Float) else Modifier)
            .padding(start = 18.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (leading != null) leading()
        BasicText(title, Modifier.weight(1f), style = Kw.type.sheetTitle.copy(color = KwColors.Ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onClose != null) CloseButton(onClose)
    }
}

/** A small note in the sheet header, such as the date, in a quiet pill. */
@Composable
fun HeaderNote(text: String) {
    Box(Modifier.kwFrame(Corners.Circle, KwBrush.solid(KwColors.CoralTint)).padding(horizontal = 10.dp, vertical = 4.dp)) {
        BasicText(text, style = Kw.type.label.copy(color = KwColors.CoralDeep))
    }
}

/** The round close button. */
@Composable
fun CloseButton(onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 36.dp) =
    RoundButton(KwIcon.Close, "Close", onClick, modifier, size, Sfx.SheetClose)

/** The round back button in a sheet header. */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) = RoundButton(KwIcon.Back, "Back", onClick, modifier)

@Composable
private fun RoundButton(icon: KwIcon, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 36.dp, sound: Sfx = Sfx.Tap) {
    Box(
        modifier
            .size(size)
            .kwClickable(onClickLabel = label, depth = 0.88f, sound = sound, onClick = onClick)
            .kwFrame(Corners.Circle, KwBrush.Well),
        contentAlignment = Alignment.Center,
    ) { KwIconImage(icon, size * 0.5f) }
}

/** The bar under a sheet's body that holds its main buttons. */
@Composable
fun SheetFoot(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .background(KwColors.Card)
            .topLine()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

private fun Modifier.topLine() = drawBehind {
    val w = 1.dp.toPx()
    drawLine(KwColors.Line, Offset(0f, w / 2), Offset(size.width, w / 2), w)
}

/** One tab at the foot of a sheet: its name as the title and an optional small [note] under it, such as "1/4 kept". */
data class SheetTab(val label: String, val note: String? = null)

/** The tabs at the foot of a sheet. A tinted pill marks the selected one and slides to the tab tapped. */
@Composable
fun SheetTabs(tabs: List<SheetTab>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(70.dp)
            .background(KwColors.Card)
            .topLine()
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        val gap = 6.dp
        val n = tabs.size.coerceAtLeast(1)
        val w = (maxWidth - gap * (n - 1)) / n
        val x by animateDpAsState((w + gap) * selected, KwMotion.move(KwMotion.Base), label = "tab")
        Box(Modifier.offset(x = x).size(w, maxHeight).kwFrame(Corners(KwRadius.Row), KwBrush.solid(KwColors.CoralTint)))
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            tabs.forEachIndexed { i, tab ->
                val on = i == selected
                val ink by animateColorAsState(if (on) KwColors.CoralDeep else KwColors.InkMuted, KwMotion.move(KwMotion.Fast), label = "tabInk")
                Column(
                    Modifier
                        .kwClickable(role = Role.Tab, depth = 0.95f, sound = if (i != selected) Sfx.Tab else null) { onSelect(i) }
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    BasicText(tab.label, style = Kw.type.titleSmall.copy(color = ink), maxLines = 1)
                    if (tab.note != null) BasicText(tab.note, style = Kw.type.caption.copy(color = ink), maxLines = 1)
                }
            }
        }
    }
}

/** The heading over a group of rows. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text,
        modifier.kwAppear().fillMaxWidth().padding(start = 4.dp, top = 16.dp, bottom = 6.dp),
        style = Kw.type.section.copy(color = KwColors.InkSoft, textAlign = TextAlign.Start),
    )
}

/** The white card that rows and tiles sit on inside a sheet. [live] and [selected] tint it and give it an edge. */
@Composable
fun Modifier.rowCard(live: Boolean = false, selected: Boolean = false): Modifier = when {
    live -> kwFrame(Corners(KwRadius.Row), KwBrush.solid(KwColors.CoralTint), rings = listOf(Ring(2.dp, KwColors.Coral)))
    selected -> kwFrame(Corners(KwRadius.Row), KwBrush.solid(KwColors.CoralTint), rings = listOf(Ring(2.dp, KwColors.Coral)))
    else -> kwFrame(Corners(KwRadius.Row), KwBrush.Card, shadows = KwShadow.Row)
}

/** A hairline just inside a round edge. */
internal fun Modifier.innerLine(r: Dp, color: androidx.compose.ui.graphics.Color, width: Dp = 1.dp): Modifier = drawBehind {
    val w = width.toPx()
    drawRoundRect(
        color, topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w),
        cornerRadius = CornerRadius(r.toPx() - w / 2), style = androidx.compose.ui.graphics.drawscope.Stroke(w),
    )
}
