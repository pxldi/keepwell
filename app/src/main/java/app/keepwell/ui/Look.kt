package app.keepwell.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import app.keepwell.ui.kit.KwPopover
import app.keepwell.ui.kit.NewResourceBanner
import app.keepwell.ui.kit.PopoverNotch
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import app.keepwell.audio.Audio
import app.keepwell.audio.Sfx
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.keepwell.core.GameState
import app.keepwell.core.Kind
import app.keepwell.core.Res
import app.keepwell.core.Stock
import app.keepwell.core.Storage
import app.keepwell.core.Spell
import app.keepwell.core.Piles
import app.keepwell.core.TrapKind
import app.keepwell.core.KeepsakeKind
import app.keepwell.core.Troop
import app.keepwell.core.Village
import app.keepwell.ui.kit.coachTarget
import app.keepwell.ui.kit.Amount
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.CssRadial
import app.keepwell.ui.kit.FramedPanel
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.PanelStyle
import app.keepwell.ui.kit.KwFill
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.KwTextShadow
import app.keepwell.ui.kit.ParchmentSheet
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.StorageChip
import app.keepwell.ui.kit.kwClickable
import app.keepwell.ui.kit.kwFrame
import app.keepwell.ui.kit.rowCard
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import app.keepwell.ui.kit.AppearOrder
import app.keepwell.ui.kit.KwMotion
import app.keepwell.ui.kit.LocalAppearOrder
import app.keepwell.ui.kit.kwAppear
import app.keepwell.ui.kit.kwPress

// Icons. Things in the world use the kit's 3D renders.

val Res.icon: KwIcon
    get() = when (this) {
        Res.Food -> KwIcon.Food
        Res.Timber -> KwIcon.Timber
        Res.Iron -> KwIcon.Iron
        Res.Embers -> KwIcon.Embers
    }

/** The storage bar fill. */
val Res.fill: KwFill
    get() = when (this) {
        Res.Food -> KwFill.Food
        Res.Timber -> KwFill.Timber
        Res.Iron -> KwFill.Iron
        Res.Embers -> KwFill.Embers
    }

/** Each building's icon, rendered from the model the village shows (tools/ui/building_icons.py). */
val Kind.icon: KwIcon
    get() = when (this) {
        Kind.Hall -> KwIcon.Hall
        Kind.House -> KwIcon.House
        Kind.Camp -> KwIcon.Camp
        Kind.Farm -> KwIcon.Farm
        Kind.Lumber -> KwIcon.Lumber
        Kind.Barracks -> KwIcon.Workshop
        Kind.Stoneworks -> KwIcon.Stoneworks
        Kind.Loft -> KwIcon.Loft
        Kind.Granary -> KwIcon.Granary
        Kind.TimberYard -> KwIcon.Timberyard
        Kind.EmberChest -> KwIcon.Emberchest
        Kind.Tower -> KwIcon.Tower
        Kind.Mortar -> KwIcon.Mortar
        Kind.AirPost -> KwIcon.Airpost
        Kind.PatrolPost -> KwIcon.Patrolpost
        Kind.Forge -> KwIcon.Forge
        Kind.Watermill -> KwIcon.Watermill
        Kind.Shrine -> KwIcon.Shrine
        Kind.BellTower -> KwIcon.Belltower
        Kind.TrainingYard -> KwIcon.Yard
        Kind.Scriptorium -> KwIcon.Scriptorium
        Kind.StandingStone -> KwIcon.Menhir
    }

val KeepsakeKind.icon: KwIcon
    get() = when (this) {
        KeepsakeKind.Statue -> KwIcon.Statue
        KeepsakeKind.Fountain -> KwIcon.Fountain
        KeepsakeKind.Banner -> KwIcon.Keepsakebanner
        KeepsakeKind.Arch -> KwIcon.Arch
    }

val TrapKind.icon: KwIcon
    get() = when (this) {
        TrapKind.Spike -> KwIcon.Spikepit
        TrapKind.Fire -> KwIcon.Firejar
    }

/** Each spell's own icon, on the Shrine tab and the attack's spell bar. */
val Spell.icon: KwIcon
    get() = when (this) {
        Spell.Rally -> KwIcon.Rallyhorn
        Spell.Burst -> KwIcon.Emberburst
        Spell.Lift -> KwIcon.Foglift
    }

/** A wall of [level]: a timber palisade, then three looks of stone. */
fun wallIcon(level: Int): KwIcon = when (level) {
    1 -> KwIcon.Wall
    2 -> KwIcon.Wall2
    3 -> KwIcon.Wall3
    else -> KwIcon.Wall4
}

val Troop.icon: KwIcon
    get() = when (this) {
        Troop.Warden -> KwIcon.Brute
        Troop.Archer -> KwIcon.Archer
        Troop.Shield -> KwIcon.Barkshield
        Troop.Slinger -> KwIcon.Slinger
        Troop.Rider -> KwIcon.Colossus
        Troop.Wisp -> KwIcon.Wisp
        Troop.Ram -> KwIcon.Ram
    }

fun compact(n: Int): String = when {
    n >= 10_000 -> "${n / 1000}k"
    n >= 1_000 -> "%.1fk".format(n / 1000f)
    else -> "$n"
}

fun String.capitalised() = replaceFirstChar { it.uppercase() }

// Storage bars.

/** How full a storage chip's line looks: the store against what it holds ([Storage]), never quite empty. */
fun storeFraction(s: GameState, r: Res): Float = Storage.fill(s, r).coerceAtLeast(0.04f)

/**
 * The storage chips in the HUD's top right, for the resources [keys] lists ([BarsOn]): timber, food
 * and iron as large chips, embers as a small one under them ([Hud]). Chips slide in and out as
 * sheets open. A chip that comes back counts up from what it last showed, with no flight: what was
 * earned while it was hidden already flew where it was earned.
 *
 * A resource shown for the first time ([Hud.fresh]) gets a gold rim and a popover for
 * [Hud.FRESH_MS]; then [onSeen] records it, so the moment plays once.
 *
 * A tap on a chip opens a popover under it with what lies behind its number ([StorePopover]). A
 * second tap on the chip, a tap anywhere else or [StoreOpenMs] closes it. While it is open a clear
 * layer over the screen takes the outside tap, so the tap never reaches the village. The whole
 * thing fills its parent; [modifier] places the chips in it.
 */
@Composable
fun StoreBars(s: GameState, keys: List<Res>, modifier: Modifier = Modifier, onSeen: (Res) -> Unit = {}, startOpen: Res? = null) {
    // Every chip starts from the store as the HUD first saw it, so a chip shown for the first time
    // (iron after the first raid) counts up too.
    val seen = remember { Res.entries.associateWith { s.store[it] }.toMutableMap() }
    val fresh = keys.firstOrNull { Hud.fresh(it, s.seen) }
    if (fresh != null) LaunchedEffect(fresh) {
        kotlinx.coroutines.delay(Hud.FRESH_MS)
        onSeen(fresh)
    }
    var open by remember { mutableStateOf(startOpen) }
    val shown = open?.takeIf { it in keys }
    LaunchedEffect(shown) {
        if (shown == null) return@LaunchedEffect
        kotlinx.coroutines.delay(StoreOpenMs)
        open = null
    }
    @Composable
    fun chip(r: Res, large: Boolean, modifier: Modifier) {
        val from = remember { seen[r] }
        StorageChip(
            r.icon, s.store[r], storeFraction(s, r), r.fill,
            modifier.coachTarget("bar:${r.name}")
                .kwClickable(onClickLabel = if (open == r) "Hide what holds ${r.label}" else "Show what holds ${r.label}") { open = if (open == r) null else r }
                .clearAndSetSemantics { contentDescription = "${s.store[r]} of ${Storage.cap(s)[r]} ${r.label}" + if (Storage.full(s, r)) ", store full" else "" },
            large = large, fresh = r == fresh, full = Storage.full(s, r), key = r.name, from = from, format = ::compact,
        )
        SideEffect { seen[r] = s.store[r] }
    }
    Box(Modifier.fillMaxSize()) {
        if (shown != null) Box(
            Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, role = Role.Button, onClickLabel = "Close") { open = null },
        )
        Box(modifier) {
            Column(Modifier.align(Alignment.TopEnd), horizontalAlignment = Alignment.End) {
                for (r in Hud.Primary) {
                    AnimatedVisibility(
                        r in keys,
                        enter = fadeIn(KwMotion.enter()) + expandVertically(KwMotion.enter(), expandFrom = Alignment.Top) + slideInHorizontally(KwMotion.enter()) { it / 3 },
                        exit = fadeOut(KwMotion.exit()) + shrinkVertically(KwMotion.exit(), shrinkTowards = Alignment.Top) + slideOutHorizontally(KwMotion.exit()) { it / 3 },
                    ) { chip(r, large = true, Modifier.padding(bottom = ChipGap)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    for ((i, r) in Hud.Secondary.withIndex()) {
                        AnimatedVisibility(
                            r in keys,
                            enter = fadeIn(KwMotion.enter()) + androidx.compose.animation.expandHorizontally(KwMotion.enter(), expandFrom = Alignment.End) + slideInHorizontally(KwMotion.enter()) { it / 3 },
                            exit = fadeOut(KwMotion.exit()) + androidx.compose.animation.shrinkHorizontally(KwMotion.exit(), shrinkTowards = Alignment.End) + slideOutHorizontally(KwMotion.exit()) { it / 3 },
                        ) {
                            // The gap sits before every chip but the first, so a lone chip still lines up at the right.
                            chip(r, large = false, Modifier.padding(start = if (i > 0) app.keepwell.ui.kit.SmallChipGap else 0.dp, bottom = ChipGap))
                        }
                    }
                }
            }
            // The breakdown wins over the first-sight popover; both hang under their own chip.
            val news = fresh?.let { Hud.news(it) }?.takeIf { shown == null }
            val at = shown ?: fresh?.takeIf { news != null }
            AnimatedVisibility(
                at != null,
                Modifier.align(Alignment.TopEnd),
                enter = fadeIn(KwMotion.enter()) + slideInVertically(KwMotion.enter()) { -it / 8 },
                exit = fadeOut(KwMotion.exit()),
            ) {
                // The last popover shown stays while it fades out.
                val last = remember { mutableStateOf(at to news) }
                if (at != null) last.value = at to news
                val (r, line) = last.value
                if (r != null) {
                    val (top, notch) = chipAnchor(r, keys)
                    val place = Modifier.padding(top = top + PopoverNotch + 2.dp)
                    if (line != null && shown == null) NewResourceBanner(r.icon, line.first, line.second, notch, place)
                    else StorePopover(s, r, notch, place.kwClickable(depth = 0.99f, sound = null, onClickLabel = "Hide") { open = null })
                }
            }
        }
    }
}

/** The gap under each chip in the stack. */
private val ChipGap = 6.dp

/** How long a store's popover stays open without a tap, in milliseconds. */
const val StoreOpenMs = 6_000L

/**
 * Where [r]'s chip ends and where its middle is, for a popover hung under it: the chip's bottom
 * from the top of the stack, and its centre from the stack's right edge. Worked out from the chip
 * sizes, not measured, so the first frame (and a screenshot test) already has it right.
 */
private fun chipAnchor(r: Res, keys: List<Res>): Pair<Dp, Dp> {
    val large = Hud.Primary.filter { it in keys }
    val small = Hud.Secondary.filter { it in keys }
    val i = large.indexOf(r)
    if (i >= 0) return (40.dp + ChipGap) * i + 40.dp to app.keepwell.ui.kit.LargeChipWidth / 2
    val j = small.indexOf(r).coerceAtLeast(0)
    val w = app.keepwell.ui.kit.SmallChipWidth
    return (40.dp + ChipGap) * large.size + 30.dp to (w + app.keepwell.ui.kit.SmallChipGap) * (small.size - 1 - j) + w / 2
}

/**
 * What a storage chip's tap shows: the resource, the store against what it holds and a bar in its
 * fill; what waits in piles, when some does; and what holds it, building by building.
 */
@Composable
fun StorePopover(s: GameState, r: Res, notchFromEnd: Dp, modifier: Modifier = Modifier) {
    val cap = Storage.cap(s)[r]
    val pile = s.pile[r]
    val holders = Storage.holders(s, r).filter { it.amount > 0 }
    val said = buildString {
        append("${r.label.capitalised()}, ${s.store[r]} of $cap")
        if (Storage.full(s, r)) append(", store full")
        if (pile > 0) append(". $pile more in piles; tap a pile to collect it")
        append(". Held by ")
        append(holders.joinToString(", ") { h -> "${holderName(h.kind, h.count)}, room for ${h.amount}" })
    }
    KwPopover(notchFromEnd, modifier.clearAndSetSemantics { contentDescription = said }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KwIconImage(r.icon, 26.dp)
            BasicText(r.label.capitalised(), Modifier.weight(1f), style = Kw.type.titleSmall.copy(color = KwColors.Ink))
            BasicText("${s.store[r]} / $cap", style = Kw.type.number.copy(color = if (Storage.full(s, r)) KwColors.Short else KwColors.Ink))
        }
        StoreLine(Storage.fill(s, r), r.fill, Modifier.padding(top = 6.dp))
        if (pile > 0) {
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText("In piles", Modifier.weight(1f), style = Kw.type.label.copy(color = KwColors.Label))
                Amount(r.icon, "$pile", iconSize = 16.dp)
            }
            BasicText(
                if (Storage.full(s, r)) "Spend some to make room" else "Tap a pile to collect it",
                style = Kw.type.bodySmall.copy(color = KwColors.InkMuted),
            )
        }
        // The amounts are each building's room, not what it holds now, so the column says so.
        Row(Modifier.padding(top = 10.dp, bottom = 2.dp)) {
            BasicText("Held by", Modifier.weight(1f), style = Kw.type.label.copy(color = KwColors.Label))
            BasicText("Room", style = Kw.type.label.copy(color = KwColors.Label))
        }
        for (h in holders) Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KwIconImage(h.kind.icon, 24.dp)
            BasicText(
                holderName(h.kind, h.count),
                Modifier.weight(1f),
                style = Kw.type.body.copy(color = KwColors.Ink),
                maxLines = 1,
            )
            BasicText("${h.amount}", style = Kw.type.number.copy(color = KwColors.InkSoft))
        }
    }
}

/** "Hearth", "Granary", "Granary ×2". */
private fun holderName(k: Kind, n: Int) = (if (k == Kind.Hall) "Hearth" else k.label.capitalised()) + if (n > 1) " ×$n" else ""

/** A slim storage bar on parchment, in the resource's own fill. */
@Composable
private fun StoreLine(fraction: Float, fill: KwFill, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().height(10.dp)
            .kwFrame(Corners(5.dp), KwBrush.vertical(Color(0x2E3A240C), Color(0x2E3A240C)), rings = listOf(Ring(1.dp, Color(0x667A5320))))
            .padding(1.5.dp),
    ) {
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(app.keepwell.ui.kit.animatedFill(fraction).coerceAtLeast(0.03f))
                .kwFrame(Corners(3.5.dp), KwBrush.vertical(fill.top, fill.bottom)),
        )
    }
}

/** A sheet's body that changes with its tabs: the new tab slides in from the side it is on. */
@Composable
fun TabSwap(tab: Int, content: @Composable ColumnScope.(Int) -> Unit) {
    AnimatedContent(
        tab,
        transitionSpec = {
            val way = if (targetState > initialState) 1 else -1
            // The new tab waits until the old one is mostly gone, so the two never read on top of each other.
            (fadeIn(KwMotion.enter(delay = KwMotion.Fast / 2)) + slideInHorizontally(KwMotion.enter(delay = KwMotion.Fast / 2)) { way * it / 6 }) togetherWith
                (fadeOut(KwMotion.exit()) + slideOutHorizontally(KwMotion.exit()) { -way * it / 6 }) using
                SizeTransform(clip = false) { _, _ -> KwMotion.move(KwMotion.Base) }
        },
        label = "tab",
    ) { t -> Column(Modifier.fillMaxWidth()) { content(t) } }
}

/** Mist over the top and bottom of a full-bleed scene, so the HUD reads on bright grass and cloud. */
@Composable
fun Mist(top: Dp = 190.dp, bottom: Dp = 260.dp) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(top).background(Brush.verticalGradient(0f to Color(0xBF140E14), 0.65f to Color(0x401E1822), 1f to Color.Transparent)))
        if (bottom > 0.dp) Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottom)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x99140E12)))),
        )
    }
}

// Costs and amounts.

/**
 * "Needs 20 more gold" for one short resource, "Needs more dew, gold and iron" for several, or
 * null when [store] covers [cost]. Several amounts made the line too long for a button or a
 * notice, and the cost beside the button already shows them in red.
 */
fun shortfall(store: Stock, cost: Stock): String? {
    val missing = cost.parts.filter { (r, n) -> store[r] < n }
    if (missing.isEmpty()) return null
    missing.singleOrNull()?.let { (r, n) -> return "Needs ${n - store[r]} more ${r.label}" }
    val names = missing.map { it.first.label }
    return "Needs more " + names.dropLast(1).joinToString(", ") + " and " + names.last()
}

/** A cost as icons and numbers. Amounts the store cannot cover show in red. */
@Composable
fun CostRow(cost: Stock, store: Stock?, modifier: Modifier = Modifier, iconSize: Dp = 18.dp) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        for ((r, n) in cost.parts) Amount(r.icon, "$n", short = store != null && store[r] < n, iconSize = iconSize)
    }
}

/** Body text on parchment. */
@Composable
fun Note(text: String, modifier: Modifier = Modifier, color: Color = KwColors.InkMuted, small: Boolean = false) {
    BasicText(text, modifier, style = (if (small) Kw.type.bodySmall else Kw.type.body).copy(color = color))
}

/** Body text on the dark village, with the drop that keeps it readable over cloud. */
@Composable
fun LightNote(text: String, modifier: Modifier = Modifier) {
    BasicText(text, modifier, style = Kw.type.body.copy(color = KwColors.LightCream, shadow = KwTextShadow.OnDark))
}

/** A thing in a brass medal, as rows lead with in the mockups. */
@Composable
fun Medal(icon: KwIcon, size: Dp = 44.dp) {
    Box(
        Modifier.size(size).kwFrame(Corners.Circle, KwBrush.disc(KwColors.BrassHi, KwColors.Brass, KwColors.BrassLo), rings = listOf(Ring(1.5.dp, KwColors.BronzeMid))),
        contentAlignment = Alignment.Center,
    ) { KwIconImage(icon, size * 0.7f) }
}

/** A square tile with a thing and a count badge, as the army and troops-spent rows show. */
@Composable
fun UnitTile(icon: KwIcon, count: Int, modifier: Modifier = Modifier, size: Dp = 52.dp, dark: Boolean = true) {
    Box(modifier.size(size + 5.dp)) {
        Box(
            Modifier.size(size).kwFrame(Corners(11.dp), CssRadial(0.5f, 0.35f, false, listOf(0f to KwColors.SelectedHi, 1f to Color(0xFFE8CF9C))), rings = listOf(Ring(1.dp, KwColors.RowLine))),
            contentAlignment = Alignment.Center,
        ) { KwIconImage(icon, size * 0.8f) }
        Box(
            Modifier.align(Alignment.BottomEnd)
                .kwFrame(Corners(11.dp), if (dark) KwBrush.vertical(KwColors.WoodHi, KwColors.Wood) else KwBrush.vertical(KwColors.BannerHi, KwColors.BannerLo), rings = listOf(Ring(1.5.dp, KwColors.BronzeHi)))
                .padding(horizontal = 6.dp, vertical = 1.dp),
        ) { BasicText("$count", style = Kw.type.number.copy(fontSize = Kw.type.number.fontSize * 0.93f, color = Color.White)) }
    }
}

/**
 * A row card that answers a tap and, optionally, a long press. The kit's rows take a plain click,
 * so this keeps the editor's long press and the accessibility labels.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TapRow(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    clickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
    faded: Boolean = false,
    live: Boolean = false,
    vertical: Dp = 8.dp,
    sound: Sfx? = Sfx.Tap,
    content: @Composable RowScope.() -> Unit,
) {
    val tappable = onClick != null || onLongClick != null
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .kwAppear()
            .then(if (tappable) Modifier.kwPress(source, 0.98f) else Modifier)
            .fillMaxWidth()
            .then(if (faded) Modifier.kwFrame(Corners(12.dp), KwBrush.vertical(Color(0x66FFFAEC), Color(0x66FFFAEC))) else Modifier.rowCard(live = live))
            .then(
                if (tappable) Modifier.combinedClickable(
                    interactionSource = source, indication = null,
                    role = Role.Button, onClickLabel = clickLabel, onClick = { if (onClick != null) { sound?.let(Audio::play); onClick() } },
                    onLongClickLabel = longClickLabel, onLongClick = onLongClick,
                ) else Modifier,
            )
            .padding(horizontal = 10.dp, vertical = vertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

/** A short blocking reason or warning on parchment. */
@Composable
fun Warning(text: String, modifier: Modifier = Modifier) {
    BasicText(text, modifier, style = Kw.type.bodySmall.copy(color = KwColors.Short))
}

/**
 * A parchment sheet over everything, drawn in the app's own tree. Back, a tap on the dim layer,
 * the close button or a drag down past 120dp closes it. The body scrolls; the foot stays put.
 */
@Composable
fun Sheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String,
    leading: (@Composable () -> Unit)? = null,
    closable: Boolean = true,
    bottomBar: (@Composable () -> Unit)? = null,
    maxHeight: Float = 1f,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    // A sheet rustles open and shut; the first composition is silent, since every sheet starts closed.
    val shown = remember { mutableStateOf(visible) }
    LaunchedEffect(visible) {
        if (visible != shown.value) Audio.play(if (visible) Sfx.SheetOpen else Sfx.SheetClose)
        shown.value = visible
    }
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(KwMotion.enter(KwMotion.Slow)), exit = fadeOut(KwMotion.exit(KwMotion.Base))) {
            Box(
                Modifier.fillMaxSize().background(Brush.verticalGradient(0.3f to Color(0x33000000), 1f to Color(0x990A0604)))
                    .clickable(interactionSource = null, indication = null, role = Role.Button, onClickLabel = "Close", onClick = onDismiss),
            )
        }
        AnimatedVisibility(
            visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(KwMotion.enter(KwMotion.Slow)) { it },
            exit = slideOutVertically(KwMotion.exit(KwMotion.Base)) { it },
        ) {
            SheetBody(onDismiss, title, leading, closable, bottomBar, maxHeight, content)
        }
    }
}

/** The sheet itself, without the animation, so screenshot tests can draw it in place. */
@Composable
fun SheetBody(
    onDismiss: () -> Unit,
    title: String,
    leading: (@Composable () -> Unit)? = null,
    closable: Boolean = true,
    bottomBar: (@Composable () -> Unit)? = null,
    /** The most of the screen's height the sheet may take, so a long list leaves the HUD above it in view. */
    maxHeight: Float = 1f,
    content: @Composable ColumnScope.() -> Unit,
) {
    val drag = remember { Animatable(0f) }
    val closeAt = with(LocalDensity.current) { 120.dp.toPx() }
    val scope = rememberCoroutineScope()
    ParchmentSheet(
        title,
        Modifier
            .layout { m, c ->
                val p = m.measure(if (c.hasBoundedHeight) c.copy(maxHeight = (c.maxHeight * maxHeight).roundToInt()) else c)
                layout(p.width, p.height) { p.place(0, 0) }
            }
            .statusBarsPadding().padding(top = 24.dp).fillMaxWidth().wrapContentHeight()
            .offset { IntOffset(0, drag.value.roundToInt()) }
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { d -> scope.launch { drag.snapTo((drag.value + d).coerceAtLeast(0f)) } },
                onDragStopped = { if (drag.value > closeAt) onDismiss() else drag.animateTo(0f, spring(dampingRatio = 0.7f)) },
            )
            // The sheet takes its own touches, so they never reach the dim layer behind it.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
            .imePadding(),
        onClose = if (closable) onDismiss else null,
        leading = leading,
        bottomBar = bottomBar?.let { bar ->
            {
                Column(Modifier.background(KwBrush.vertical(KwColors.WoodBarHi, KwColors.WoodBarLo))) {
                    bar()
                    Spacer(Modifier.navigationBarsPadding())
                }
            }
        },
    ) {
        // The rows of a sheet arrive one after another as it opens.
        CompositionLocalProvider(LocalAppearOrder provides remember { AppearOrder() }) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                content()
                if (bottomBar == null) Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}
