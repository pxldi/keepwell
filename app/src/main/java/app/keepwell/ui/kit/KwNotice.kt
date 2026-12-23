package app.keepwell.ui.kit

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** What a notice says: a plain fact, something earned, or why an action was turned down. */
enum class NoticeKind { Info, Reward, Blocked }

/** One amount on a notice: an icon and a signed number, and the [word] a screen reader says for the icon. */
data class NoticeAmount(val icon: KwIcon, val n: Int, val word: String)

/**
 * A short line after an action, such as "Cook kept" with +1 deed and +12 food. [text] is one line of
 * about 40 characters at most; amounts are drawn as icons, so the text never spells them out.
 */
data class Notice(
    val kind: NoticeKind,
    val text: String,
    val icon: KwIcon? = null,
    val amounts: List<NoticeAmount> = emptyList(),
) {
    /** The text with every amount in words, for the live region. */
    val spoken: String get() = (listOf(text) + amounts.map { "${signed(it.n)} ${it.word}" }).joinToString(", ")
}

private fun signed(n: Int) = if (n >= 0) "+$n" else "$n"

/**
 * The one notice on screen. A new one replaces the old at once; [later] waits for the screen to be
 * free, so a notice raised in the same moment as an action's own (the new day's yield) follows it.
 */
class Notices {
    class Shown(val notice: Notice, val id: Int)

    var current by mutableStateOf<Shown?>(null)
        private set
    internal var queued by mutableStateOf<Notice?>(null)
    private var serial = 0

    fun show(n: Notice) {
        current = Shown(n, ++serial)
    }

    fun later(n: Notice) {
        queued = n
    }

    fun dismiss(id: Int) {
        if (current?.id == id) current = null
    }

    internal fun takeQueued() {
        val q = queued ?: return
        queued = null
        show(q)
    }
}

/** The app's notices. Null in previews and screenshot tests, where a blocked button only shakes. */
val LocalNotices = staticCompositionLocalOf<Notices?> { null }

/** Provides [notices] to everything inside, so kit buttons can say why they are blocked. */
@Composable
fun ProvideNotices(notices: Notices, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalNotices provides notices, content = content)
}

/** How long a notice stays, in milliseconds: long enough to read one line. */
const val NoticeMs = 2_400L

/**
 * How far below the status bar notices sit: under the tallest stack of storage chips (three
 * large and one small, from 10 dp down), so a notice never covers a chip or a sheet's header.
 */
val NoticeTop = 186.dp

/**
 * Where notices show. It slides each one down into place, takes it away after [NoticeMs] or at a
 * tap, and gives a blocked one the refusal haptic. Place it just under the HUD's top row.
 */
@Composable
fun NoticeHost(notices: Notices, modifier: Modifier = Modifier) {
    val shown = notices.current
    val haptics = rememberKwHaptics()
    LaunchedEffect(shown?.id) {
        val s = shown ?: return@LaunchedEffect
        if (s.notice.kind == NoticeKind.Blocked) haptics.reject()
        delay(NoticeMs)
        notices.dismiss(s.id)
    }
    LaunchedEffect(shown == null, notices.queued) {
        // A short wait lets an action's own notice, raised in the same frame, go first.
        if (shown == null && notices.queued != null) {
            delay(KwMotion.Fast.toLong())
            if (notices.current == null) notices.takeQueued()
        }
    }
    AnimatedContent(
        shown,
        modifier,
        transitionSpec = {
            (fadeIn(KwMotion.enter()) + slideInVertically(KwMotion.enter()) { -it / 2 }) togetherWith
                (fadeOut(KwMotion.exit()) + slideOutVertically(KwMotion.exit()) { -it / 3 })
        },
        contentAlignment = Alignment.TopCenter,
        contentKey = { it?.id },
        label = "notice",
    ) { s ->
        if (s != null) KwNotice(s.notice, onDismiss = { notices.dismiss(s.id) })
    }
}

/**
 * A notice on a white pill: an icon on a tinted disc, one line, and amounts as icon and number. A
 * reward leads with its amounts; a blocked notice wears the red tint.
 */
@Composable
fun KwNotice(n: Notice, modifier: Modifier = Modifier, onDismiss: (() -> Unit)? = null) {
    val blocked = n.kind == NoticeKind.Blocked
    val lead = n.kind == NoticeKind.Reward && n.amounts.isNotEmpty()
    val icon = if (lead) null else n.icon ?: if (blocked) KwIcon.Lock else null
    Row(
        modifier
            .widthIn(max = 350.dp)
            .kwFrame(Corners.Circle, KwBrush.Card, shadows = KwShadow.Float)
            .then(if (onDismiss != null) Modifier.kwClickable(depth = 0.97f, sound = null, onClick = onDismiss) else Modifier)
            .clearAndSetSemantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = n.spoken
            }
            .padding(start = if (icon != null) 6.dp else 16.dp, end = 18.dp, top = 6.dp, bottom = 6.dp)
            .heightIn(min = 34.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) Box(
            Modifier.size(34.dp).kwFrame(Corners.Circle, KwBrush.solid(if (blocked) KwColors.BadTint else KwColors.SunTint)),
            contentAlignment = Alignment.Center,
        ) { KwIconImage(icon, 22.dp) }
        if (lead) NoticeAmounts(n.amounts)
        BasicText(
            n.text,
            Modifier.weight(1f, fill = false),
            style = Kw.type.titleSmall.copy(color = KwColors.Ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!lead && n.amounts.isNotEmpty()) NoticeAmounts(n.amounts)
    }
}

@Composable
private fun NoticeAmounts(amounts: List<NoticeAmount>, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        for (a in amounts) Amount(a.icon, signed(a.n), iconSize = 22.dp)
    }
}
