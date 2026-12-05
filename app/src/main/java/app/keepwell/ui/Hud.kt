package app.keepwell.ui

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import app.keepwell.core.Res
import app.keepwell.core.Stock

val Res.glyph: GlyphKind
    get() = when (this) {
        Res.Food -> GlyphKind.Food
        Res.Timber -> GlyphKind.Timber
        Res.Stone -> GlyphKind.Stone
        Res.Lore -> GlyphKind.Lore
        Res.Iron -> GlyphKind.Iron
        Res.Relics -> GlyphKind.Relic
        Res.Work -> GlyphKind.Work
        Res.Embers -> GlyphKind.Ember
    }

/** Each resource has its own colour, so a cost line reads at a glance. */
val Res.colour: Color
    get() = when (this) {
        Res.Food -> Color(0xFFE8C860)
        Res.Timber -> Color(0xFFC8925A)
        Res.Stone -> Color(0xFFC4C8C0)
        Res.Lore -> Color(0xFF9CC8F0)
        Res.Iron -> Color(0xFFA8B4C0)
        Res.Relics -> Color(0xFFE88AD8)
        Res.Work -> Glass.Moss
        Res.Embers -> Color(0xFFFF8A3A)
    }

/**
 * The store across the top of the village: every resource, with the war-only ones last. Embers show
 * only once there are some or a timed habit can bring them, so an owner without one never meets them.
 */
@Composable
fun ResourceBar(store: Stock, modifier: Modifier = Modifier, embers: Boolean = false) {
    Row(
        modifier.fillMaxWidth().pane(RoundedCornerShape(18.dp)).padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (r in Res.entries) if (r != Res.Embers || embers || store.embers > 0) Amount(r, store[r])
    }
}

@Composable
private fun Amount(r: Res, n: Int) {
    val shown by animateIntAsState(n, tween(700), label = r.name)
    Row(
        Modifier.clearAndSetSemantics { contentDescription = "$n ${r.label}" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(r.glyph, r.colour, size = 15.dp)
        Spacer(Modifier.width(3.dp))
        Text(compact(shown), style = MaterialTheme.typography.labelMedium, color = Glass.Ink)
    }
}

fun compact(n: Int): String = when {
    n >= 10_000 -> "${n / 1000}k"
    n >= 1_000 -> "%.1fk".format(n / 1000f)
    else -> "$n"
}

/**
 * A cost as glyphs and numbers. Amounts the store cannot cover show in the warning colour, so the
 * owner sees what is short without reading a sentence.
 */
@Composable
fun CostLine(cost: Stock, store: Stock?, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        for ((r, n) in cost.parts) {
            val short = store != null && store[r] < n
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glyph(r.glyph, if (short) Glass.Cap else r.colour, size = 14.dp)
                Spacer(Modifier.width(3.dp))
                Text("$n", style = MaterialTheme.typography.labelMedium, color = if (short) Glass.Cap else Glass.Ink)
            }
        }
    }
}
