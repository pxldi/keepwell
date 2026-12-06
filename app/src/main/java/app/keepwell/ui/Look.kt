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
 * The storage chips in the HUD's top right, for the resources [keys] lists ([BarsOn]): food and
 * timber as large chips, embers and iron as a small second row ([Hud]). Chips slide in and out as
 * sheets open. A chip that comes back counts up from what it last showed, so what was earned while
 * it was hidden flies in then.
 *
 * A resource shown for the first time ([Hud.fresh]) gets a gold rim and a banner for
 * [Hud.FRESH_MS]; then [onSeen] records it, so the moment plays once.
 *
 * A tap on a chip opens what lies behind its number under the chips ([storeLines]) and a second
 * tap closes it. The chip takes the tap, so it never reaches the building drawn behind it.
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
    Column(modifier, horizontalAlignment = Alignment.End) {
        for (r in Hud.Primary) {
            AnimatedVisibility(
                r in keys,
                enter = fadeIn(KwMotion.enter()) + expandVertically(KwMotion.enter(), expandFrom = Alignment.Top) + slideInHorizontally(KwMotion.enter()) { it / 3 },
                exit = fadeOut(KwMotion.exit()) + shrinkVertically(KwMotion.exit(), shrinkTowards = Alignment.Top) + slideOutHorizontally(KwMotion.exit()) { it / 3 },
            ) { chip(r, large = true, Modifier.padding(bottom = 6.dp)) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            for ((i, r) in Hud.Secondary.withIndex()) {
                AnimatedVisibility(
                    r in keys,
                    enter = fadeIn(KwMotion.enter()) + androidx.compose.animation.expandHorizontally(KwMotion.enter(), expandFrom = Alignment.End) + slideInHorizontally(KwMotion.enter()) { it / 3 },
                    exit = fadeOut(KwMotion.exit()) + androidx.compose.animation.shrinkHorizontally(KwMotion.exit(), shrinkTowards = Alignment.End) + slideOutHorizontally(KwMotion.exit()) { it / 3 },
                ) {
                    // The gap sits before every chip but the first, so a lone chip still lines up at the right.
                    chip(r, large = false, Modifier.padding(start = if (i > 0) app.keepwell.ui.kit.SmallChipGap else 0.dp, bottom = 6.dp))
                }
            }
        }
        val shown = open?.takeIf { it in keys }
        AnimatedVisibility(
            shown != null,
            enter = fadeIn(KwMotion.enter()) + expandVertically(KwMotion.enter(), expandFrom = Alignment.Top),
            exit = fadeOut(KwMotion.exit()) + shrinkVertically(KwMotion.exit(), shrinkTowards = Alignment.Top),
        ) {
            // The last breakdown shown stays while it fades out.
            val last = remember { mutableStateOf(shown) }
            if (shown != null) last.value = shown
            last.value?.let { r ->
                val lines = storeLines(s, r)
                app.keepwell.ui.kit.NewResourceBanner(
                    lines.first(), lines.drop(1).joinToString("\n"),
                    Modifier.padding(top = 2.dp, bottom = 6.dp).kwClickable(onClickLabel = "Hide") { open = null },
                )
            }
        }
        val news = fresh?.let { Hud.news(it) }
        AnimatedVisibility(
            news != null,
            enter = fadeIn(KwMotion.enter()) + expandVertically(KwMotion.enter(), expandFrom = Alignment.Top),
            exit = fadeOut(KwMotion.exit()) + shrinkVertically(KwMotion.exit(), shrinkTowards = Alignment.Top),
        ) {
            // The last banner shown stays while it fades out.
            val last = remember { mutableStateOf(news) }
            if (news != null) last.value = news
            last.value?.let { (title, line) -> app.keepwell.ui.kit.NewResourceBanner(title, line, Modifier.padding(top = 2.dp)) }
        }
    }
}

/**
 * What a storage chip's tap shows: a title with the store against its cap, what waits in piles and
 * where, and what holds the resource ([Storage.holders]).
 */
fun storeLines(s: GameState, r: Res): List<String> {
    val cap = Storage.cap(s)[r]
    val out = mutableListOf("${r.label.capitalised()}: ${s.store[r]} of $cap")
    if (Storage.full(s, r)) out += "The store is full. More waits in piles."
    val pile = s.pile[r]
    if (pile > 0) {
        val spot = Piles.spot(s, r)
        val n = s.buildings.count { it.kind == spot }
        out += "$pile more in piles by the ${if (spot == Kind.Hall) "hearth" else plural(spot.label.lowercase(), n)}."
    }
    val (hall, rest) = Storage.holders(s, r).filter { it.amount > 0 }.partition { it.kind == Kind.Hall }
    out += (hall.map { "The hearth holds ${it.amount}" } + rest.map { "${if (it.count > 1) "${it.count} ${plural(it.kind.label.lowercase(), it.count)}" else "the ${it.kind.label.lowercase()}"} ${it.amount}" })
        .joinToString(", ").capitalised() + "."
    return out
}

/** "farm" or "farms", "granary" or "granaries". */
private fun plural(word: String, n: Int) = if (n == 1) word else if (word.endsWith("y")) word.dropLast(1) + "ies" else word + "s"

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

/** A passing message, on dark wood so it reads over grass and cloud. */
@Composable
fun Message(text: String, modifier: Modifier = Modifier) {
    FramedPanel(modifier.padding(horizontal = 16.dp).fillMaxWidth(), style = PanelStyle.Wood, contentPadding = 14.dp) {
        BasicText(text, style = Kw.type.body.copy(color = KwColors.LightCream))
    }
}
