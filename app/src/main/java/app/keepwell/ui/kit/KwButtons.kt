package app.keepwell.ui.kit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import app.keepwell.audio.Audio
import app.keepwell.audio.Sfx
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Enamel colours of the primary buttons, one per role (DESIGN.md, Buttons): Crimson the main
 * action, Gold a secondary one, Ember a live thing, Blue Defend. Off is what a button that cannot
 * act wears; pass `enabled = false` to [KwButton] for it rather than this tone.
 */
enum class ButtonTone(val hi: Color, val lo: Color, val text: Color, val shadow: Shadow) {
    Crimson(KwColors.CrimsonHi, KwColors.CrimsonLo, Color.White, KwTextShadow.OnEnamel),
    Gold(KwColors.GoldHi, KwColors.GoldLo, KwColors.Ink, Shadow(Color(0x99FFF0C8), Offset(0f, 2f), 0f)),
    Ember(KwColors.EmberHi, KwColors.EmberLo, Color.White, KwTextShadow.OnEnamel),
    Blue(KwColors.BlueHi, KwColors.BlueLo, Color.White, KwTextShadow.OnEnamel),
    Off(KwColors.OffHi, KwColors.OffLo, Color(0xFFF8EEDB), Shadow(Color(0x59000000), Offset(0f, 2f), 2f)),
}

enum class ButtonSize(val height: Dp, val radius: Dp, val padding: Dp, val icon: Dp) {
    Small(36.dp, KwRadius.Small, 12.dp, 18.dp),
    Regular(50.dp, KwRadius.Button, 18.dp, 24.dp),
    Large(58.dp, 15.dp, 18.dp, 30.dp),
}

/**
 * The primary button: enamel in a gold rim with gloss on the upper half. [icon] leads the label;
 * [cost] and [costIcon] follow it, for prices such as "Raise, 30 embers".
 *
 * A button that is not [enabled] wears the Off enamel and shows [reason] as a small second line.
 * A tap on it shakes it, plays the refusal and shows the reason as a blocked notice
 * ([LocalNotices]), so the owner learns why without a dialog. A small button has no room for the
 * second line, so its row shows the reason instead and the tap still gives the notice.
 */
@Composable
fun KwButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: ButtonTone = ButtonTone.Crimson,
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
        .copy(color = tone.text, shadow = tone.shadow)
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
            .kwFrame(Corners(size.radius), KwBrush.enamel(tone.hi, tone.lo), rings = KwShadow.ButtonRings, shadows = KwShadow.Button)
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
            style = type.caption.copy(color = KwColors.Ink.copy(alpha = 0.82f), lineHeight = type.caption.fontSize * 1.1f, textAlign = TextAlign.Center),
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

/** A quiet text button for the foot bar, such as Delete. */
@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = KwColors.BronzeHi) {
    BasicText(
        text,
        modifier.kwClickable(depth = 0.92f, onClick = onClick).padding(horizontal = 8.dp, vertical = 10.dp),
        style = Kw.type.section.copy(fontSize = Kw.type.section.fontSize * 1.07f, color = color),
    )
}

/**
 * A square corner tile, as base builders put Battle and Build in the bottom corners. [pipIcon]
 * or [pipCount] adds the orange pip at the top right that says something waits there; [pipText]
 * puts a word in an orange tag there instead, for what a lone icon would not explain.
 */
@Composable
fun CornerTile(
    label: String,
    icon: KwIcon,
    tone: TileTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pipIcon: KwIcon? = null,
    pipCount: Int? = null,
    pipText: String? = null,
    pipModifier: Modifier = Modifier,
) {
    Box(modifier.width(76.dp).height(80.dp)) {
        Column(
            Modifier
                .kwClickable(depth = 0.92f, onClick = onClick)
                .fillMaxWidth()
                .height(80.dp)
                .kwFrame(
                    Corners(KwRadius.Card), CssRadial(0.5f, 0.3f, false, listOf(0f to tone.hi, 0.75f to tone.lo)),
                    rings = KwShadow.TileRings,
                    shadows = listOf(
                        BoxShadow(y = 7.dp, blur = 12.dp, color = Color.Black.copy(alpha = 0.5f)),
                        BoxShadow(y = (-6).dp, blur = 10.dp, color = Color.Black.copy(alpha = 0.28f), inset = true),
                        BoxShadow(y = 4.dp, blur = 6.dp, color = Color.White.copy(alpha = 0.28f), inset = true),
                    ),
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            KwIconImage(icon, 38.dp)
            BasicText(label, style = Kw.type.tile.copy(color = Color.White, shadow = KwTextShadow.OnEnamel))
        }
        if (pipIcon != null || pipCount != null) Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 7.dp, y = (-7).dp)
                .size(26.dp)
                .kwFrame(Corners.Circle, KwBrush.disc(Color(0xFFFFB35A), Color(0xFFEC7A30), Color(0xFFD9541C), 0.5f), rings = listOf(Ring(2.dp, KwColors.Outline))),
            contentAlignment = Alignment.Center,
        ) {
            if (pipIcon != null) KwIconImage(pipIcon, 16.dp)
            else BasicText(pipCount.toString(), style = Kw.type.number.copy(color = Color.White))
        }
        if (pipText != null) Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 10.dp, y = (-10).dp)
                .then(pipModifier)
                .kwFrame(Corners(10.dp), KwBrush.vertical(Color(0xFFFFB35A), Color(0xFFD9541C)), rings = listOf(Ring(2.dp, KwColors.Outline)))
                .padding(horizontal = 7.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) { BasicText(pipText, style = Kw.type.number.copy(fontSize = Kw.type.number.fontSize * 0.86f, color = Color.White, shadow = KwTextShadow.OnEnamel)) }
    }
}

/**
 * One tile of the row under the home board: a place to go, with a [detail] line that says how it
 * stands ("Army 12"). [pip] puts a word in an orange tag at the top, for what waits there.
 */
@Composable
fun NavTile(
    label: String,
    detail: String?,
    icon: KwIcon,
    tone: TileTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pip: String? = null,
    pipModifier: Modifier = Modifier,
) {
    Box(modifier) {
        Column(
            Modifier
                .kwClickable(depth = 0.94f, onClick = onClick)
                .fillMaxWidth()
                .height(74.dp)
                .kwFrame(
                    Corners(KwRadius.Button), CssRadial(0.5f, 0.25f, false, listOf(0f to tone.hi, 0.85f to tone.lo)),
                    rings = KwShadow.ButtonRings, shadows = KwShadow.Button,
                )
                .padding(horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            KwIconImage(icon, 32.dp)
            BasicText(label, style = Kw.type.tile.copy(color = Color.White, shadow = KwTextShadow.OnEnamel, lineHeight = Kw.type.tile.fontSize * 1.05f), maxLines = 1)
            if (detail != null) BasicText(
                detail, style = Kw.type.caption.copy(color = KwColors.LightCream, shadow = KwTextShadow.OnEnamel, lineHeight = Kw.type.caption.fontSize * 1.1f),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (pip != null) Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 4.dp, y = (-9).dp)
                .then(pipModifier)
                .kwFrame(Corners(10.dp), KwBrush.vertical(Color(0xFFFFB35A), Color(0xFFD9541C)), rings = listOf(Ring(2.dp, KwColors.Outline)))
                .padding(horizontal = 6.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center,
        ) { BasicText(pip, style = Kw.type.number.copy(fontSize = Kw.type.number.fontSize * 0.82f, color = Color.White, shadow = KwTextShadow.OnEnamel)) }
    }
}

enum class TileTone(val hi: Color, val lo: Color) {
    Battle(Color(0xFFC9473E), Color(0xFF7A1C1E)),
    Build(Color(0xFFF2C75C), Color(0xFFB07A1C)),
    Army(Color(0xFF8A6A4A), Color(0xFF3A2515)),
    Focus(Color(0xFFF09A48), Color(0xFFA9431A)),
}
