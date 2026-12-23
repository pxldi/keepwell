package app.keepwell.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.keepwell.core.Friend
import app.keepwell.core.GameState
import app.keepwell.core.GiftRules
import app.keepwell.core.Present
import app.keepwell.ui.kit.Amount
import app.keepwell.ui.kit.BurstStyle
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.CheerColors
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.FramedPanel
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwFill
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.KwMotion
import app.keepwell.ui.kit.KwRadius
import app.keepwell.ui.kit.LabeledProgressBar
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.kwBurst
import app.keepwell.ui.kit.kwClickable
import app.keepwell.ui.kit.kwFrame
import app.keepwell.ui.kit.kwPop
import app.keepwell.ui.kit.kwReducedMotion
import app.keepwell.ui.kit.kwStamp
import app.keepwell.ui.kit.rememberKwHaptics
import app.keepwell.ui.kit.rowCard

/** The picture of an animal, rendered from its model in the village. */
val Friend.icon: KwIcon
    get() = when (this) {
        Friend.Hedgehog -> KwIcon.FriendHedgehog
        Friend.Squirrel -> KwIcon.FriendSquirrel
        Friend.Fox -> KwIcon.FriendFox
        Friend.Duckling -> KwIcon.FriendDuckling
        Friend.Cat -> KwIcon.FriendCat
        Friend.Owl -> KwIcon.FriendOwl
        Friend.Badger -> KwIcon.FriendBadger
        Friend.Lamb -> KwIcon.FriendLamb
        Friend.Fawn -> KwIcon.FriendFawn
        Friend.Bear -> KwIcon.FriendBear
    }

/** What stands between the village and its next animal, in one line. */
fun nextFriendLine(s: GameState): String {
    val n = GiftRules.toNext(s)
    return when {
        n == 0 -> "Every animal lives here now."
        n == 1 -> "The next gift brings someone new."
        else -> "$n more gifts until someone new moves in."
    }
}

/**
 * The gift over the whole screen. Closed it rocks on its rays and waits for a tap; the tap bursts it
 * open and shows what it held. An animal that moves in gets the middle of the screen, since it is
 * what the owner came back for. Going back before the tap leaves the gift waiting.
 */
@Composable
fun GiftLayer(vm: GameUi, visible: Boolean, onClose: () -> Unit) {
    val present = vm.present
    val show = present != null || (visible && vm.state.gifts.waiting > 0)
    val close = { vm.closePresent(); onClose() }
    if (show) BackHandler(onBack = close)
    AnimatedVisibility(show, enter = fadeIn(KwMotion.enter(KwMotion.Slow)), exit = fadeOut(KwMotion.exit(KwMotion.Base))) {
        // What was shown last stays drawn while the layer fades away.
        var shown by remember { mutableStateOf(present) }
        if (present != null) shown = present
        Box(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFFFFE3D3), Color(0xFFFFF3DC), Color(0xFFDDF4EA))))
                .pointerInput(Unit) { detectTapGestures { if (shown == null) vm.openGift() } },
            contentAlignment = Alignment.Center,
        ) {
            Rays(Modifier.fillMaxSize())
            val p = shown
            if (p == null) Closed(vm.state.gifts.opened == 0, full = vm.state.gifts.last == vm.today, onOpen = vm::openGift) else Opened(vm, p, close)
        }
    }
}

/** Slow, pale rays behind the gift. */
@Composable
private fun Rays(modifier: Modifier) {
    val still = kwReducedMotion()
    val turn = if (still) 0f else {
        val spin = rememberInfiniteTransition(label = "rays")
        spin.animateFloat(0f, 30f, infiniteRepeatable(tween(9_000, easing = LinearEasing)), label = "turn").value
    }
    Canvas(modifier.alpha(0.55f)) {
        val c = Offset(size.width / 2, size.height * 0.42f)
        val r = size.height
        for (i in 0 until 12) {
            val a = Math.toRadians((i * 30f + turn).toDouble())
            val b = Math.toRadians((i * 30f + turn + 13f).toDouble())
            val path = Path().apply {
                moveTo(c.x, c.y)
                lineTo(c.x + r * kotlin.math.cos(a).toFloat(), c.y + r * kotlin.math.sin(a).toFloat())
                lineTo(c.x + r * kotlin.math.cos(b).toFloat(), c.y + r * kotlin.math.sin(b).toFloat())
                close()
            }
            drawPath(path, Brush.radialGradient(listOf(Color.White, Color.White.copy(alpha = 0f)), c, r * 0.6f))
        }
    }
}

@Composable
private fun Closed(first: Boolean, full: Boolean, onOpen: () -> Unit) {
    val still = kwReducedMotion()
    val rock = if (still) 0f else {
        val t = rememberInfiniteTransition(label = "gift")
        t.animateFloat(-1f, 1f, infiniteRepeatable(tween(620, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "rock").value
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BasicText(if (first) "Your first gift" else if (full) "A full day" else "A gift", style = Kw.type.hero.copy(color = KwColors.Ink, textAlign = TextAlign.Center))
        BasicText(
            if (first) "The village noticed." else if (full) "Every habit of the day is kept." else "It waited here for you.",
            Modifier.padding(top = 4.dp), style = Kw.type.bodyLarge.copy(color = KwColors.InkSoft, textAlign = TextAlign.Center),
        )
        Box(
            Modifier.padding(vertical = 34.dp).size(210.dp)
                .kwStamp(1, from = 0.4f)
                .kwClickable(onClickLabel = "Open the gift", depth = 0.9f, onClick = onOpen)
                .semantics { role = Role.Button; contentDescription = "A gift" }
                .graphicsLayer {
                    rotationZ = rock * 3.5f
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.95f)
                    val k = 1f + 0.02f * rock
                    scaleX = k; scaleY = 2f - k
                },
            contentAlignment = Alignment.Center,
        ) { KwIconImage(KwIcon.Gift, 190.dp) }
        BasicText("Tap to open", style = Kw.type.section.copy(color = KwColors.CoralDeep))
    }
}

@Composable
private fun Opened(vm: GameUi, p: Present, onClose: () -> Unit) {
    val haptics = rememberKwHaptics()
    LaunchedEffect(p.number) { haptics.strong() }
    val s = vm.state
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp).widthIn(max = 420.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        val f = p.friend
        if (f != null) {
            BasicText("Someone moved in", style = Kw.type.section.copy(color = KwColors.CoralDeep))
            BasicText(f.label, style = Kw.type.hero.copy(color = KwColors.Ink))
        } else {
            BasicText("Gift ${p.number}", style = Kw.type.section.copy(color = KwColors.CoralDeep))
            BasicText(if (GiftRules.big(p.number)) "A big one" else "For the village", style = Kw.type.hero.copy(color = KwColors.Ink))
        }
        Box(
            Modifier.padding(vertical = 18.dp).size(if (f != null) 230.dp else 170.dp)
                .kwBurst(p.number, CheerColors.Party, BurstStyle.Petals, count = 46, reach = 230.dp, ms = 1500)
                .kwStamp(p.number, from = 0.2f),
            contentAlignment = Alignment.Center,
        ) {
            if (f != null) {
                Box(Modifier.size(206.dp).kwFrame(Corners.Circle, KwBrush.solid(Color.White.copy(alpha = 0.7f))))
                KwIconImage(f.icon, 176.dp)
            } else KwIconImage(KwIcon.Gift, 150.dp)
        }
        if (f != null) BasicText(f.line, Modifier.padding(horizontal = 12.dp), style = Kw.type.bodyLarge.copy(color = KwColors.InkSoft, textAlign = TextAlign.Center))
        FramedPanel(Modifier.padding(top = 20.dp).fillMaxWidth(), contentPadding = 16.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally)) {
                for ((r, n) in p.stock.parts) Amount(r.icon, "+$n", Modifier.kwPop(p.number, delay = 260), iconSize = 30.dp, large = true)
            }
            Spacer(Modifier.height(14.dp))
            LabeledProgressBar(GiftRules.progress(s), "", fill = KwFill.Embers, height = 10.dp)
            BasicText(
                nextFriendLine(s), Modifier.fillMaxWidth().padding(top = 8.dp),
                style = Kw.type.bodySmall.copy(color = KwColors.InkMuted, textAlign = TextAlign.Center),
            )
        }
        Spacer(Modifier.weight(1f))
        KwButton(if (f != null) "Welcome" else "Done", onClose, Modifier.fillMaxWidth().padding(bottom = 20.dp), size = ButtonSize.Large)
    }
}

/**
 * The gift on the home board: a small box in a ring that fills with the day's habits. Once a gift
 * waits it glows and rocks, and a tap opens it; before that a tap shows the animals.
 */
@Composable
fun GiftToken(fraction: Float, waiting: Int, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 46.dp) {
    val ready = waiting > 0
    val still = kwReducedMotion()
    val rock = if (!ready || still) 0f else {
        val t = rememberInfiniteTransition(label = "token")
        t.animateFloat(-1f, 1f, infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "rock").value
    }
    Box(
        modifier.size(size)
            .kwClickable(onClickLabel = if (ready) "Open the gift" else "See the animals", depth = 0.9f, onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = if (ready) "$waiting ${if (waiting == 1) "gift waits" else "gifts wait"}" else "The day's gift"
            }
            .drawBehind {
                val w = 4.dp.toPx()
                val box = Size(this.size.width - w, this.size.height - w)
                val at = Offset(w / 2, w / 2)
                if (ready) drawCircle(KwColors.Coral.copy(alpha = 0.16f + 0.06f * rock), this.size.minDimension / 2 + 4.dp.toPx())
                drawArc(if (ready) KwColors.Coral else KwColors.Line, 0f, 360f, false, at, box, style = Stroke(w))
                if (!ready && fraction > 0f) drawArc(KwColors.Leaf, -90f, 360f * fraction.coerceAtMost(1f), false, at, box, style = Stroke(w, cap = StrokeCap.Round))
            },
        contentAlignment = Alignment.Center,
    ) { KwIconImage(KwIcon.Gift, size * 0.58f, Modifier.graphicsLayer { rotationZ = rock * 7f }.alpha(if (ready || fraction > 0f) 1f else 0.75f)) }
}

/** The animals that live in the village, and pale places for those still to come. */
@Composable
fun FriendsSheet(vm: GameUi, visible: Boolean, onClose: () -> Unit) {
    Sheet(visible, onClose, "Animals") {
        val s = vm.state
        val here = GiftRules.friends(s)
        Column(Modifier.fillMaxWidth().rowCard().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KwIconImage(KwIcon.Gift, 40.dp)
                Column(Modifier.weight(1f)) {
                    BasicText(nextFriendLine(s), style = Kw.type.title.copy(color = KwColors.Ink))
                    Note("Keep every daily habit of a day and a gift comes.", small = true)
                }
            }
            LabeledProgressBar(GiftRules.progress(s), "", Modifier.padding(top = 12.dp), fill = KwFill.Embers, height = 10.dp)
        }
        SectionLabel("${here.size} of ${Friend.entries.size} live here")
        for (row in Friend.entries.chunked(3)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (f in row) FriendCard(f, f in here, Modifier.weight(1f))
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Note("A gift counts full days, not days in a row. A missed day takes nothing away.", Modifier.padding(horizontal = 4.dp, vertical = 4.dp), small = true)
    }
}

@Composable
private fun FriendCard(f: Friend, here: Boolean, modifier: Modifier) {
    Column(
        modifier.kwFrame(Corners(KwRadius.Row), if (here) KwBrush.Card else KwBrush.Well).padding(8.dp)
            .semantics(mergeDescendants = true) { contentDescription = if (here) "${f.label}. ${f.line}" else "Someone comes with gift ${f.at}" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(82.dp), contentAlignment = Alignment.Center) {
            if (here) KwIconImage(f.icon, 78.dp) else BasicText("?", style = Kw.type.hero.copy(color = KwColors.Edge))
        }
        BasicText(
            if (here) f.label else "Gift ${f.at}", Modifier.padding(top = 2.dp, bottom = 2.dp),
            style = Kw.type.titleSmall.copy(color = if (here) KwColors.Ink else KwColors.InkFaint), maxLines = 1,
        )
    }
}
