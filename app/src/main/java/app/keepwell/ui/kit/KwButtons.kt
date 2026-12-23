package app.keepwell.ui.kit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import app.keepwell.audio.Sfx
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The colours of a button, one per role (DESIGN.md, Buttons): Coral the main action, Sun a second
 * one or a reward, Sky defence. Off is what a button that cannot act wears; pass `enabled = false`
 * to [KwButton] for it rather than this tone.
 */
enum class ButtonTone(val fill: Color, val text: Color) {
    Coral(KwColors.Coral, KwColors.OnDark),
    Sun(KwColors.Sun, KwColors.Ink),
    Sky(KwColors.Sky, KwColors.OnDark),
    Off(Color(0xFFE6E0E4), KwColors.InkFaint),
}

enum class ButtonSize(val height: Dp, val radius: Dp, val padding: Dp, val icon: Dp) {
    Small(36.dp, KwRadius.Small, 14.dp, 18.dp),
    Regular(52.dp, KwRadius.Button, 20.dp, 24.dp),
    Large(60.dp, 30.dp, 22.dp, 30.dp),
}

/**
 * The button: one flat colour, fully round, with a faint shadow of its own colour. [icon] leads the label;
 * [cost] and [costIcon] follow it, for prices such as "Raise, 30 embers".
 *
 * A button that is not [enabled] wears the Off grey and shows [reason] as a small second line.
 * A tap on it shakes it, plays the refusal and shows the reason as a blocked notice
 * ([LocalNotices]), so the owner learns why without a dialog. A small button has no room for the
 * second line, so its row shows the reason instead and the tap still gives the notice.
 */
@Composable
fun KwButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: ButtonTone = ButtonTone.Coral,
    size: ButtonSize = ButtonSize.Regular,
    icon: KwIcon? = null,
    costIcon: KwIcon? = null,
    cost: String? = null,
    enabled: Boolean = true,
    reason: String? = null,
) {
    @Suppress("NAME_SHADOWING") val tone = if (enabled) tone else ButtonTone.Off
    val type = Kw.type
    val style = (if (size == ButtonSize.Small) type.buttonSmall else if (size == ButtonSize.Large) type.button.copy(fontSize = type.button.fontSize * 1.15f) else type.button)
        .copy(color = tone.text)
    val notices = LocalNotices.current
    val reduced = kwReducedMotion()
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val why = reason?.takeIf { !enabled }
    // A second line under a small button's label widened it and squeezed the row beside it.
    val line = why?.takeIf { size != ButtonSize.Small }
    Column(
        // The press scales the frame too, so it comes before it.
        modifier
            .graphicsLayer { translationX = shake.value * density }
            .kwClickable(sound = if (enabled) Sfx.Tap else Sfx.Error) {
                if (enabled) onClick()
                else {
                    if (!reduced) scope.launch { shake.animateTo(0f, ShakeSpec) }
                    if (why != null) notices?.show(Notice(NoticeKind.Blocked, why))
                }
            }
            .semantics { if (!enabled) stateDescription = why ?: "Not possible yet" }
            .height(size.height)
            .kwFrame(
                Corners(size.radius), KwBrush.solid(tone.fill),
                shadows = if (enabled) listOf(BoxShadow(y = 4.dp, blur = 12.dp, color = tone.fill.copy(alpha = 0.32f))) else emptyList(),
            )
            .padding(horizontal = size.padding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) KwIconImage(icon, if (line != null) size.icon * 0.8f else size.icon)
            BasicText(text, style = if (line != null) style.copy(lineHeight = style.fontSize) else style, maxLines = 1)
            if (cost != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                if (costIcon != null) KwIconImage(costIcon, 18.dp)
                BasicText(cost, style = style.copy(fontSize = style.fontSize * 0.9f, color = style.color.copy(alpha = 0.92f)))
            }
        }
        if (line != null) BasicText(
            line,
            style = type.caption.copy(color = KwColors.InkMuted, lineHeight = type.caption.fontSize * 1.1f, textAlign = TextAlign.Center),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * About how many characters of a reason fit on a regular button's second line. A screen that
 * has a longer reason also shows it in full above the button.
 */
const val ReasonFits = 28

// A small sideways shake, in dp: a quick no that settles within a third of a second.
private val ShakeSpec = keyframes<Float> {
    durationMillis = 320
    0f at 0
    7f at 45
    -6f at 110
    4f at 175
    -2f at 240
    0f at 320
}

/** A quiet text button, such as Delete or Skip. */
@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = KwColors.InkMuted) {
    BasicText(
        text,
        modifier.kwClickable(depth = 0.92f, onClick = onClick).padding(horizontal = 10.dp, vertical = 10.dp),
        style = Kw.type.buttonSmall.copy(color = color),
    )
}

/** The word or count in a coral tag at a thing's corner that says something waits there. */
@Composable
fun KwPip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .kwFrame(Corners.Circle, KwBrush.solid(KwColors.CoralDeep), rings = listOf(Ring(2.dp, KwColors.Card)))
            .padding(horizontal = 6.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(text, style = Kw.type.caption.copy(color = KwColors.OnDark), maxLines = 1) }
}

/**
 * One place in the bar under the home board, with a [detail] line that says how it stands
 * ("12/14"). [pip] puts a word in a coral tag at the icon's shoulder, for what waits there.
 */
@Composable
fun NavTile(
    label: String,
    detail: String?,
    icon: KwIcon,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pip: String? = null,
    pipModifier: Modifier = Modifier,
) {
    Box(modifier) {
        Column(
            Modifier
                .kwClickable(depth = 0.92f, onClick = onClick)
                .fillMaxWidth()
                .padding(top = 7.dp, bottom = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KwIconImage(icon, 30.dp)
            BasicText(label, Modifier.padding(top = 2.dp), style = Kw.type.tile.copy(color = KwColors.Ink), maxLines = 1)
            BasicText(detail ?: " ", style = Kw.type.caption.copy(color = KwColors.InkFaint), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (pip != null) KwPip(pip, Modifier.align(Alignment.TopCenter).offset(x = 22.dp, y = 1.dp).then(pipModifier))
    }
}
