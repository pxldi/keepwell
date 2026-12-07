package app.keepwell.ui.kit

import androidx.compose.foundation.background
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import app.keepwell.audio.Audio
import app.keepwell.audio.Sfx
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class PanelStyle { Parchment, Wood }

/**
 * A framed card: parchment in a bronze rim (the level-up and result cards) or dark oak in a
 * bronze rim (HUD plaques). Rings draw outside the bounds, 3.5 dp on every side.
 */
@Composable
fun FramedPanel(
    modifier: Modifier = Modifier,
    style: PanelStyle = PanelStyle.Parchment,
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val fill = if (style == PanelStyle.Parchment) KwBrush.Parchment else WoodBrush
    Column(
        modifier
            .kwFrame(
                Corners(KwRadius.Card), fill,
                rings = KwShadow.SheetRings,
                shadows = KwShadow.Card,
            )
            .then(if (style == PanelStyle.Wood) Modifier.woodGrain() else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

private val WoodBrush = KwBrush.vertical(Color(0xFF4F331E), Color(0xFF2F1E12))

// Vertical grain lines, as the oak CSS layers repeating stripes over the gradient.
private fun Modifier.woodGrain() = drawBehind {
    var x = 0f
    val step = 8.dp.toPx()
    while (x < size.width) {
        drawLine(Color.Black.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
        drawLine(Color.White.copy(alpha = 0.03f), Offset(x + step, 0f), Offset(x + step, size.height), 2.dp.toPx())
        x += 17.dp.toPx()
    }
}

/**
 * The sheet every menu slides up in: a wood header with the title and a red close button,
 * a parchment body, and an optional wood bar at the foot for [SheetTabs] or buttons.
 * [leading] sits at the header's left, for a date or a [BackButton].
 */
@Composable
fun ParchmentSheet(
    title: String,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.kwFrame(
            Corners.top(KwRadius.Sheet), KwBrush.Parchment,
            rings = KwShadow.SheetRings,
            shadows = listOf(BoxShadow(y = (-10).dp, blur = 30.dp, color = Color.Black.copy(alpha = 0.45f))),
        )
    ) {
        SheetHeader(title, onClose, leading)
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).padding(horizontal = KwSpace.Sheet).padding(top = 4.dp, bottom = 12.dp), content = content)
        if (bottomBar != null) bottomBar()
    }
}

/**
 * The oak bar with a title, [leading] at the left and the close button at the right. A sheet wears
 * it as its top; a full screen with no sheet (Focus) wears it [floating], as a plaque in a bronze
 * rim under the status bar, so every screen opens under the same header.
 */
@Composable
fun SheetHeader(
    title: String,
    onClose: (() -> Unit)?,
    leading: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    floating: Boolean = false,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .then(
                if (floating) Modifier.kwFrame(Corners(KwRadius.Card), KwBrush.vertical(KwColors.WoodHi, KwColors.Wood), rings = KwShadow.SheetRings, shadows = KwShadow.Card)
                else Modifier
                    .kwFrame(Corners.top(18.dp), KwBrush.vertical(KwColors.WoodHi, KwColors.Wood))
                    .drawBehind {
                        val y = size.height - 1.dp.toPx()
                        drawLine(KwColors.Bronze, Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
                    },
            ),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(title, style = Kw.type.sheetTitle.copy(color = KwColors.LightWarm))
        if (leading != null) Box(Modifier.align(Alignment.CenterStart).padding(start = 12.dp)) { leading() }
        if (onClose != null) CloseButton(onClose, Modifier.align(Alignment.CenterEnd).padding(end = 10.dp))
    }
}

/** A small-caps note in the sheet header's left corner. */
@Composable
fun HeaderNote(text: String) {
    BasicText(text, style = Kw.type.label.copy(color = Color(0xFFE3C48C)))
}

/** The red square close button with a drawn cross. */
@Composable
fun CloseButton(onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 34.dp) {
    Box(
        modifier
            .size(size)
            .kwClickable(onClickLabel = "Close", depth = 0.88f, sound = Sfx.SheetClose, onClick = onClick)
            .kwFrame(Corners(10.dp), KwBrush.vertical(KwColors.CloseHi, KwColors.CloseLo), rings = listOf(Ring(1.5.dp, KwColors.BronzeHi)))
            .drawBehind {
                val s = this.size.minDimension
                val a = s * 0.34f
                val b = s * 0.66f
                drawLine(Color.White, Offset(a, a), Offset(b, b), 2.8.dp.toPx(), StrokeCap.Round)
                drawLine(Color.White, Offset(b, a), Offset(a, b), 2.8.dp.toPx(), StrokeCap.Round)
            }
    )
}

/** The wood back button in the sheet header. */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(34.dp)
            .kwClickable(onClickLabel = "Back", depth = 0.88f, onClick = onClick)
            .kwFrame(Corners(10.dp), KwBrush.vertical(Color(0xFF6E4A2A), KwColors.Wood), rings = listOf(Ring(1.5.dp, KwColors.Bronze))),
        contentAlignment = Alignment.Center,
    ) { KwIconImage(KwIcon.Back, 22.dp) }
}

/** The wood bar under a sheet's body that holds its main buttons. */
@Composable
fun SheetFoot(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .background(KwBrush.vertical(KwColors.WoodBarHi, KwColors.WoodBarLo))
            .drawBehind { drawLine(KwColors.Bronze, Offset(0f, 1.dp.toPx()), Offset(size.width, 1.dp.toPx()), 2.dp.toPx()) }
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** One tab at the foot of a sheet: its name as the title and an optional small [note] under it, such as "1/4 kept". */
data class SheetTab(val label: String, val note: String? = null)

/** The tabs at the foot of a sheet. The selected one is a parchment tablet, which slides to the tab tapped. */
@Composable
fun SheetTabs(tabs: List<SheetTab>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(78.dp)
            .background(KwBrush.vertical(KwColors.WoodBarHi, KwColors.WoodBarLo))
            .drawBehind { drawLine(KwColors.Bronze, Offset(0f, 1.dp.toPx()), Offset(size.width, 1.dp.toPx()), 2.dp.toPx()) }
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 18.dp),
    ) {
        val gap = 8.dp
        val n = tabs.size.coerceAtLeast(1)
        val w = (maxWidth - gap * (n - 1)) / n
        val x by animateDpAsState((w + gap) * selected, KwMotion.move(KwMotion.Base), label = "tab")
        Box(
            Modifier
                .offset(x = x)
                .size(w, maxHeight)
                .kwFrame(Corners(KwRadius.Row), KwBrush.vertical(KwColors.TabOnHi, KwColors.TabOnLo), rings = listOf(Ring(1.5.dp, KwColors.BronzeHi)))
        )
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            tabs.forEachIndexed { i, tab ->
                val on = i == selected
                val ink by animateColorAsState(if (on) KwColors.Ink else KwColors.LightCream, KwMotion.move(KwMotion.Fast), label = "tabInk")
                val note by animateColorAsState(if (on) KwColors.InkSoft else KwColors.TabText, KwMotion.move(KwMotion.Fast), label = "tabNote")
                Column(
                    Modifier
                        .kwClickable(role = Role.Tab, depth = 0.95f, sound = if (i != selected) Sfx.Tab else null) { onSelect(i) }
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    BasicText(tab.label, style = Kw.type.titleSmall.copy(color = ink), maxLines = 1)
                    if (tab.note != null) BasicText(tab.note, style = Kw.type.caption.copy(color = note), maxLines = 1)
                }
            }
        }
    }
}

/** A centred small-caps label between groups of rows. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text,
        modifier.kwAppear().fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
        style = Kw.type.section.copy(color = KwColors.Label, textAlign = TextAlign.Center),
    )
}

/** The translucent card that rows and tiles sit on inside a sheet. [live] rings it in ember. */
@Composable
fun Modifier.rowCard(live: Boolean = false, selected: Boolean = false): Modifier = when {
    live -> kwFrame(
        Corners(14.dp), KwBrush.Live,
        rings = listOf(Ring(2.dp, KwColors.EmberPillHi), Ring(3.5.dp, KwColors.EmberRing)),
        shadows = listOf(BoxShadow(y = 0.dp, blur = 18.dp, color = Color(0x59FF8A1F))),
    )
    selected -> kwFrame(
        Corners(KwRadius.Row), KwBrush.Selected,
        rings = listOf(Ring(2.dp, KwColors.Bronze)),
        shadows = listOf(BoxShadow(y = 2.dp, blur = 5.dp, color = Color(0x403A240C))),
    )
    else -> kwFrame(Corners(KwRadius.Row), Brush.linearGradient(listOf(KwColors.RowFill, KwColors.RowFill)))
        .drawBehind { drawRoundRectOutline(KwColors.RowLine, KwRadius.Row.toPx()) }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRoundRectOutline(color: Color, r: Float) {
    val w = 1.dp.toPx()
    drawRoundRect(
        color,
        topLeft = Offset(w / 2, w / 2),
        size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(r - w / 2),
        style = androidx.compose.ui.graphics.drawscope.Stroke(w),
    )
}
