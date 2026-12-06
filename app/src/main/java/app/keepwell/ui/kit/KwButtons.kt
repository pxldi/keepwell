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
import androidx.compose.runtime.Composable
import app.keepwell.audio.Audio
import app.keepwell.audio.Sfx
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Enamel colours of the primary buttons. Off is the greyed state of a button you cannot afford. */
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
 * [cost] and [costIcon] follow it, for prices such as "Raise, 30 embers". A button that is not
 * [enabled] wears the Off enamel, and a press on it plays the refusal and does nothing.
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
) {
    @Suppress("NAME_SHADOWING") val tone = if (enabled) tone else ButtonTone.Off
    val type = Kw.type
    val style = (if (size == ButtonSize.Small) type.buttonSmall else if (size == ButtonSize.Large) type.button.copy(fontSize = type.button.fontSize * 1.15f) else type.button)
        .copy(color = tone.text, shadow = tone.shadow)
    Row(
        // The press scales the frame too, so it comes before it.
        modifier
            .kwClickable(sound = if (enabled) Sfx.Tap else Sfx.Error, onClick = { if (enabled) onClick() })
            .height(size.height)
            .kwFrame(Corners(size.radius), KwBrush.enamel(tone.hi, tone.lo), rings = KwShadow.ButtonRings, shadows = KwShadow.Button)
            .padding(horizontal = size.padding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) KwIconImage(icon, size.icon)
        BasicText(text, style = style)
        if (cost != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (costIcon != null) KwIconImage(costIcon, 18.dp)
            BasicText(cost, style = style.copy(fontSize = style.fontSize * 0.9f, color = style.color.copy(alpha = 0.92f)))
        }
    }
}

/** A quiet text button for the foot bar, such as Delete. */
@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    BasicText(
        text,
        modifier.kwClickable(depth = 0.92f, onClick = onClick).padding(horizontal = 8.dp, vertical = 10.dp),
        style = Kw.type.section.copy(fontSize = Kw.type.section.fontSize * 1.07f, color = KwColors.BronzeHi),
    )
}

/**
 * The ember pill in the middle of the village: the next thing to start, with a small-caps
 * [kicker] over the [title] and a drawn play mark. It glows, since it is the one live action.
 */
@Composable
fun EmberPill(kicker: String, title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .kwClickable(depth = 0.96f, onClick = onClick)
            .height(58.dp)
            .kwFrame(
                Corners(KwRadius.Card), KwBrush.vertical(KwColors.EmberPillHi, KwColors.EmberLo),
                rings = KwShadow.TileRings.let { listOf(Ring(2.5.dp, KwColors.BronzeHi), it[1]) },
                shadows = listOf(BoxShadow(y = 0.dp, blur = 18.dp, color = Color(0x73FF8A1F))) + KwShadow.Gloss,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(16.dp).drawBehind {
            val p = Path().apply {
                moveTo(size.width * 0.3f, size.height * 0.175f)
                lineTo(size.width * 0.8f, size.height * 0.5f)
                lineTo(size.width * 0.3f, size.height * 0.825f)
                close()
            }
            drawPath(p, Color.White)
        })
        Column {
            BasicText(kicker, style = Kw.type.caption.copy(color = Color(0xFFFFE1B0)))
            BasicText(title, style = Kw.type.title.copy(color = Color.White, shadow = Shadow(Color(0x4D000000), Offset(0f, 4f), 4f)))
        }
    }
}

/**
 * A square corner tile, as base builders put Battle and Build in the bottom corners. [pipIcon]
 * or [pipCount] adds the orange pip at the top right that says something waits there.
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
    }
}

enum class TileTone(val hi: Color, val lo: Color) {
    Battle(Color(0xFFC9473E), Color(0xFF7A1C1E)),
    Build(Color(0xFFF2C75C), Color(0xFFB07A1C)),
    Army(Color(0xFF8A6A4A), Color(0xFF3A2515)),
}
