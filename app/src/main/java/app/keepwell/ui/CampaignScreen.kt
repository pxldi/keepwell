package app.keepwell.ui

import app.keepwell.ui.kit.kwClickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.keepwell.core.Campaign
import app.keepwell.core.Defence
import app.keepwell.core.Incursions
import app.keepwell.ui.kit.KwMotion
import app.keepwell.ui.kit.KwButton
import app.keepwell.core.Nudges
import app.keepwell.audio.Sfx
import app.keepwell.core.GameState
import app.keepwell.core.Gates
import app.keepwell.core.Outposts
import app.keepwell.core.describe
import app.keepwell.core.Target
import app.keepwell.core.Troop
import app.keepwell.core.Training
import app.keepwell.core.Village
import app.keepwell.ui.kit.coachTarget
import app.keepwell.ui.kit.BackButton
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.KwShadow
import app.keepwell.ui.kit.KwTextShadow
import app.keepwell.ui.kit.PlaceMarker
import app.keepwell.ui.kit.PlaceState
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.StarRating
import app.keepwell.ui.kit.BoxShadow
import app.keepwell.ui.kit.kwFrame
import app.keepwell.ui.kit.rowCard
import kotlin.math.roundToInt

/** The name of campaign [map], as the map's title bar shows it. */
fun mapName(map: Int) = Campaign.CAMPAIGNS[map] ?: "Campaign $map"

/** What the card at the foot of the map shows: the picked place, or the village's own defence. */
enum class MapCard { Place, Home }

/**
 * The map of the lands around the village, drawn by Godot (CampaignScene). Places not yet open sit
 * under cloud. Tapping a place or its plaque shows what holds it. The village Battle button opens
 * it, so every fight starts here. [card], [expanded] and the place picked first, [start], are where
 * the screen starts, for tests.
 */
@Composable
fun CampaignScreen(
    vm: GameUi, onBack: () -> Unit, onArmy: () -> Unit, card: MapCard = MapCard.Place, expanded: Boolean = false, start: String? = null,
) {
    val s = vm.state
    // Taking a place moves the selection on to the next goal.
    var picked by remember(s.taken) { mutableStateOf(start ?: firstPick(s)?.id ?: Campaign.TARGETS.first().id) }
    var shown by remember { mutableStateOf(card) }
    var open by remember { mutableStateOf(expanded) }
    val target = Campaign.target(picked)?.takeIf { Campaign.open(s, it) } ?: firstPick(s) ?: Campaign.TARGETS.first()
    // The map shown is the picked place's campaign; the header switches between opened campaigns.
    val map = target.campaign
    val places = Campaign.places(s, vm.today, map)
    // The raider camp at the Hearth's gate stands for the village's own fights and shows their card.
    // A tap there leaves a closed card closed, so the camp the camera glides to stays in view above it.
    val pick = { id: String ->
        if (id == CampaignMap.SIEGE) shown = MapCard.Home else {
            picked = id
            shown = MapCard.Place
        }
    }
    val siege = Siege.of(s, vm.today, vm.raiders)
    val focus = if (shown == MapCard.Home) CampaignMap.SIEGE else target.id

    Box(Modifier.fillMaxSize()) {
        CampaignScene(s, map, focus, pick, vm.today, siege) { at -> Plaques(s, places, target.id, at, pick, siege, shown == MapCard.Home) }
        CampaignChrome(vm, target, shown, open, onBack, onArmy, onCard = { shown = it; open = true }, onOpen = { open = it }, onPick = pick)
    }
}

/**
 * A thin title bar, a chip for an outpost under attack, and the card for the place or the
 * defence, all kept to the edges so the map shows between them. The defence and the raiders have
 * no chip: the raider camp on the map opens their card.
 */
@Composable
fun CampaignChrome(
    vm: GameUi, target: Target, card: MapCard, open: Boolean, onBack: () -> Unit, onArmy: () -> Unit,
    onCard: (MapCard) -> Unit, onOpen: (Boolean) -> Unit, onPick: (String) -> Unit,
) {
    val s = vm.state
    val map = target.campaign
    val places = Campaign.of(map)
    Box(Modifier.fillMaxSize()) {
        Mist(top = 110.dp, bottom = 0.dp)
        // Once a second map opens, the title lists the open maps. A pill beside it squeezed the
        // name, and one under it looked like a button for a place.
        val maps = Campaign.CAMPAIGNS.keys.filter { Campaign.opened(s, it) }
        var choosing by remember { mutableStateOf(false) }
        if (choosing) Box(Modifier.fillMaxSize().kwClickable(onClickLabel = "Close the list of lands", depth = 1f, sound = null) { choosing = false })
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp, start = 14.dp, end = 14.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BackButton(onBack)
            val takenCount = places.count { Campaign.taken(s, it) }
            val stars = places.sumOf { s.stars[it.id] ?: 0 }
            // One glass strip, since Godot's cloud is white where the bar sits.
            Row(
                Modifier.weight(1f, fill = false)
                    .then(if (maps.size > 1) Modifier.kwClickable(onClickLabel = "Choose a land", depth = 0.98f) { choosing = !choosing } else Modifier)
                    .glass().padding(start = 12.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicText(
                    mapName(map), Modifier.weight(1f, fill = false),
                    style = Kw.type.title.copy(color = Color(0xFFFFF3D6), shadow = KwTextShadow.OnDark), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (maps.size > 1) Caret(up = choosing)
                BasicText("$takenCount taken", style = Kw.type.label.copy(color = Color(0xFFE3CFA5), shadow = KwTextShadow.OnDark), maxLines = 1)
                KwIconImage(KwIcon.Star, 18.dp)
                BasicText("$stars/${places.size * 3}", style = Kw.type.number.copy(color = KwColors.LightCream))
            }
        }
        if (choosing) Column(
            Modifier.padding(start = 52.dp, top = 6.dp).glass().padding(vertical = 4.dp),
        ) {
            for (m in maps) {
                val ps = Campaign.of(m)
                Row(
                    Modifier.kwClickable(onClickLabel = "Go to ${mapName(m)}", depth = 0.98f) {
                        choosing = false
                        if (m != map) onPick((firstPick(s, m) ?: ps.first()).id)
                    }.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BasicText(
                        mapName(m), Modifier.widthIn(min = 170.dp),
                        style = Kw.type.titleSmall.copy(color = if (m == map) KwColors.GoldHi else Color(0xFFFFF3D6), shadow = KwTextShadow.OnDark),
                        maxLines = 1,
                    )
                    KwIconImage(KwIcon.Star, 16.dp)
                    BasicText("${ps.sumOf { s.stars[it.id] ?: 0 }}/${ps.size * 3}", style = Kw.type.number.copy(color = KwColors.LightCream))
                }
            }
        }
        // A map with nothing left to take points at the land where the next place waits.
        elsewhere(s, map)?.let { t ->
            if (!choosing) Row(
                Modifier.padding(start = 52.dp, top = 6.dp)
                    .kwClickable(onClickLabel = "Go to ${mapName(t.campaign)}", depth = 0.98f) { onPick(t.id) }
                    .glass().padding(start = 8.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Chip("Next")
                BasicText(mapName(t.campaign), style = Kw.type.titleSmall.copy(color = Color(0xFFFFF3D6), shadow = KwTextShadow.OnDark), maxLines = 1)
            }
        }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            // An open card reaches the title, and the chip on top of it would cover the header.
            if (!open) vm.outpostRaid?.let { t ->
                Row(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp)) {
                    MapChip(KwIcon.Battle, "Outpost") { onPick(t.id); onCard(MapCard.Place) }
                }
            }
            when (card) {
                MapCard.Place -> PlaceCard(vm, target, open, onOpen, onArmy)
                MapCard.Home -> HomeCard(vm, open, onOpen, onArmy)
            }
        }
    }
}

/** A small open chevron beside the title: the kit's arrow icon read as a download sign at this size. */
@Composable
private fun Caret(up: Boolean) {
    Canvas(Modifier.size(12.dp, 8.dp)) {
        val w = size.width
        val h = size.height
        val (y0, y1) = if (up) h * 0.85f to h * 0.15f else h * 0.15f to h * 0.85f
        drawPath(
            Path().apply { moveTo(w * 0.1f, y0); lineTo(w / 2, y1); lineTo(w * 0.9f, y0) },
            Color(0xFFE3CFA5), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** The dark glass the map's labels sit on. */
private fun Modifier.glass() = kwFrame(Corners(14.dp), KwBrush.vertical(KwColors.GlassDeep, KwColors.GlassDeep), rings = listOf(Ring(1.5.dp, KwColors.GlassRingStrong)))

/** A crimson chip over the map's foot for a taken place under attack. */
@Composable
private fun MapChip(icon: KwIcon, label: String, onClick: () -> Unit) {
    Row(
        Modifier.kwClickable(onClickLabel = label, onClick = onClick)
            .kwFrame(
                Corners(16.dp), KwBrush.vertical(Color(0xE6A3302B), Color(0xE66A1719)),
                rings = listOf(Ring(1.5.dp, KwColors.GlassRingStrong)),
            )
            .padding(start = 6.dp, end = 12.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        KwIconImage(icon, 26.dp)
        BasicText(label, style = Kw.type.titleSmall.copy(color = Color(0xFFFFF3D6), shadow = KwTextShadow.OnDark))
    }
}

/**
 * The place to take next, marked Next: the first open one not yet taken, on campaign [map] or on
 * any. A camp that can be raided again is never next, so a map with every place taken has none.
 */
fun nextGoal(s: GameState, map: Int? = null): Target? =
    (if (map == null) Campaign.TARGETS else Campaign.of(map)).firstOrNull { Campaign.open(s, it) && !Campaign.taken(s, it) && !it.repeatable }

/** The place the map shows first: the next goal, or with none left, the first open camp to raid again. */
fun firstPick(s: GameState, map: Int? = null): Target? =
    nextGoal(s, map) ?: (if (map == null) Campaign.TARGETS else Campaign.of(map)).firstOrNull { it.repeatable && Campaign.open(s, it) }

/** On campaign [map] with nothing left to take, the next goal on another map, if one is open. */
fun elsewhere(s: GameState, map: Int): Target? = if (nextGoal(s, map) != null) null else nextGoal(s)?.takeIf { it.campaign != map }

/**
 * The parchment card at the map's foot. Closed it is one row with the main button; a tap on the
 * row or the handle opens [more] under it.
 */
@Composable
private fun MapCardFrame(open: Boolean, onOpen: (Boolean) -> Unit, head: @Composable () -> Unit, more: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .kwFrame(Corners.top(20.dp), KwBrush.Parchment, rings = KwShadow.SheetRings, shadows = listOf(BoxShadow(y = (-10).dp, blur = 30.dp, color = Color.Black.copy(alpha = 0.45f))))
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().kwClickable(
                onClickLabel = if (open) "Show less" else "Show more", depth = 0.99f,
                sound = if (open) Sfx.SheetClose else Sfx.SheetOpen,
            ) { onOpen(!open) },
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 7.dp, bottom = 7.dp).size(40.dp, 4.dp).kwFrame(Corners(2.dp), KwBrush.vertical(KwColors.InkMuted, KwColors.InkMuted)))
            head()
        }
        AnimatedVisibility(
            open,
            enter = expandVertically(KwMotion.enter(KwMotion.Slow), expandFrom = Alignment.Top) + fadeIn(KwMotion.enter(KwMotion.Base, KwMotion.Fast)),
            exit = shrinkVertically(KwMotion.exit(KwMotion.Base), shrinkTowards = Alignment.Top) + fadeOut(KwMotion.exit(KwMotion.Fast)),
        ) { Column { more() } }
    }
}

/** The card for the picked place: its name and the attack, then what holds it and what it pays. */
@Composable
private fun PlaceCard(vm: GameUi, t: Target, open: Boolean, onOpen: (Boolean) -> Unit, onArmy: () -> Unit) {
    val s = vm.state
    val taken = Campaign.taken(s, t)
    val stars = s.stars[t.id] ?: 0
    val next = nextGoal(s)?.id == t.id
    val ready = Troop.entries.sumOf { Village.ready(s, it) }
    val gate = Gates.blocked(s, t, vm.today)
    val why = gate ?: app.keepwell.core.Deeds.blocked(s) ?: if (ready == 0) NobodyInCamp else null
    MapCardFrame(
        open, onOpen,
        head = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(50.dp).kwFrame(Corners.Circle, KwBrush.disc(KwColors.BrassHi, KwColors.Brass, KwColors.BrassLo), rings = listOf(Ring(2.5.dp, KwColors.Bronze), Ring(3.5.dp, KwColors.Outline))),
                    contentAlignment = Alignment.Center,
                ) { KwIconImage(KwIcon.Campaign, 34.dp) }
                Column(Modifier.weight(1f)) {
                    BasicText(t.name, style = Kw.type.titleLarge.copy(color = KwColors.Ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // As the place's plaque says: Next, or Again on a camp won before.
                        if (next) Chip("Next") else if (t.repeatable && stars > 0) Chip("Again")
                        if (taken) Chip(if (Incursions.isOne(t.id)) "Broken" else "Yours", crimson = false)
                        StarRating(stars, size = 16.dp)
                    }
                }
                if (!taken) KwButton(
                    "Attack", { vm.attack(t) }, Modifier.coachTarget("attack"),
                    enabled = why == null, reason = why, icon = KwIcon.Battle,
                )
            }
            // A gate's reason can be too long for the button's second line, so it also shows here in full.
            if (!taken && gate != null) Note(gate, Modifier.padding(top = 6.dp, start = 4.dp), small = true, color = KwColors.InkMuted)
        },
    ) {
        BasicText(t.blurb, Modifier.padding(top = 10.dp), style = Kw.type.bodyLarge.copy(fontStyle = FontStyle.Italic, color = KwColors.InkSoft))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val pays = if (t.repeatable && stars > 0) t.again else t.spoils
            PayBox(if (taken) "Taken" else "Spoils", Modifier.weight(1f)) {
                val note = when {
                    Incursions.isOne(t.id) -> "Broken this week. New camps come on Monday."
                    t.id in s.outposts -> "Yours, built up as an outpost. Double tribute."
                    else -> "Yours."
                }
                if (taken) Note(note, color = KwColors.InkSoft) else CostRow(pays, null, iconSize = 20.dp)
            }
            if (!t.tribute.isEmpty) PayBox(if (taken) "Each day" else "Then each day", Modifier.weight(1f)) { CostRow(t.tribute, null, iconSize = 20.dp) }
        }
        Row(Modifier.padding(top = 10.dp, start = 4.dp), verticalAlignment = Alignment.Top) {
            RowText("Held by", defenders(t), Modifier.weight(1f), titleColor = KwColors.Label)
            Column(horizontalAlignment = Alignment.End) {
                BasicText("Level", style = Kw.type.label.copy(color = KwColors.Label))
                BasicText("${t.age}", style = Kw.type.title.copy(color = KwColors.Ink))
            }
        }
        if (t.advice.isNotEmpty() && !taken) Note("Scouts: ${t.advice}", Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp), small = true, color = KwColors.InkSoft)
        ArmyLine(vm, onArmy, Modifier.padding(top = 8.dp))
        if (taken && !t.tribute.isEmpty && Village.hearth(s) >= Outposts.HEARTH) {
            if (vm.outpostRaid == t) {
                KwButton("Drive off the raiders", { vm.defendOutpost() }, Modifier.padding(top = 12.dp).fillMaxWidth(), tone = ButtonTone.Blue, icon = KwIcon.Defend)
                Note("Optional. Drive them off for iron, or let them leave at midnight.", Modifier.padding(top = 6.dp).fillMaxWidth(), color = KwColors.InkMuted)
            } else if (t.id !in s.outposts) {
                val why = Outposts.blocked(s, t)
                KwButton(
                    "Build up an outpost", { vm.buildOutpost(t.id) }, Modifier.padding(top = 12.dp).fillMaxWidth(),
                    enabled = why == null, reason = why, icon = KwIcon.Build,
                )
                Note("Doubles its tribute. Costs ${Outposts.cost(t).describe()}", Modifier.padding(top = 6.dp).fillMaxWidth(), color = KwColors.InkMuted)
            }
        }
    }
}

/** The village's own fights: the daily defence, and raiders when they wait at the fog edge. */
@Composable
private fun HomeCard(vm: GameUi, open: Boolean, onOpen: (Boolean) -> Unit, onArmy: () -> Unit) {
    val s = vm.state
    val paid = s.defendedOn == vm.today
    MapCardFrame(
        open, onOpen,
        head = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KwIconImage(KwIcon.Defend, 50.dp)
                RowText(
                    "Hold the village",
                    if (paid) "Today's reward is paid" else "Pays up to ${Defence.most(s).describe()}",
                    Modifier.weight(1f),
                )
                KwButton(if (paid) "Again" else "Defend", vm::defend, tone = ButtonTone.Blue)
            }
            if (vm.raiders) Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KwIconImage(KwIcon.Battle, 50.dp)
                RowText("Raiders", "At the fog edge. Up to ${Nudges.most(Village.hearth(s))} iron", Modifier.weight(1f))
                KwButton("Fight", vm::fightRaiders, tone = ButtonTone.Crimson)
            }
        },
    ) {
        // The scout reports, so the owner can place towers and pick troops for who is coming.
        Note(
            "Defence: " + lower(Campaign.scoutLine(Campaign.waves(Village.hearth(s)), Defence.sides(Village.hearth(s)))) + if (s.watch.wisp) " A wisp from the night watch joins you." else "",
            Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp), small = true, color = KwColors.InkSoft,
        )
        if (vm.raiders) Note(
            "Raiders, optional: ${lower(Nudges.scoutLine(s))} Or let them leave at midnight.",
            Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp), small = true, color = KwColors.InkSoft,
        )
        Note(ladderLine(s.ladder.step), Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp), small = true, color = KwColors.InkSoft)
        Note(
            "Towers, walls and traps hold the village; your troops stay in camp. The more of it stands, the more it pays. Whatever breaks is repaired at once, win or lose.",
            Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp), small = true,
        )
        // Only the raiders at the fog edge are fought with the troops in camp.
        if (vm.raiders) ArmyLine(vm, onArmy, Modifier.padding(top = 8.dp))
    }
}

private fun lower(line: String) = line.replaceFirstChar { it.lowercaseChar() }

/** Where the defence ladder stands and what the next step does. */
internal fun ladderLine(step: Int): String = when (step) {
    0 -> "Ladder: step 0 of ${Defence.TOP}. Each defence held raises the next raiders and their pay one step; a loss steps back one and takes nothing."
    Defence.TOP -> "Ladder: top step. Raiders are ${Math.round(Defence.STEP_STRENGTH * step * 100)}% stronger and pay ${Math.round(Defence.STEP_PAY * step * 100)}% more. A loss steps back one and takes nothing."
    else -> "Ladder: step $step of ${Defence.TOP}. Raiders are ${Math.round(Defence.STEP_STRENGTH * step * 100)}% stronger and pay ${Math.round(Defence.STEP_PAY * step * 100)}% more. A loss steps back one and takes nothing."
}

@Composable
private fun PayBox(label: String, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.rowCard().padding(horizontal = 12.dp, vertical = 8.dp)) {
        BasicText(label, style = Kw.type.label.copy(color = KwColors.Label))
        Spacer(Modifier.height(4.dp))
        content()
    }
}

/** A small enamel tag, such as Next on the place to take next. */
@Composable
fun Chip(text: String, crimson: Boolean = true) {
    BasicText(
        text,
        Modifier.kwFrame(
            Corners(8.dp),
            if (crimson) KwBrush.vertical(Color(0xFFC9473E), Color(0xFF7A1C1E)) else KwBrush.vertical(Color(0xFFA7D65A), Color(0xFF5B8D23)),
            rings = listOf(Ring(1.dp, KwColors.BronzeHi)),
        ).padding(horizontal = 8.dp, vertical = 1.dp),
        style = Kw.type.caption.copy(fontSize = Kw.type.caption.fontSize * 1.1f, color = Color.White),
    )
}

/** The troops in camp as tiles with counts, and the way to the army. */
@Composable
fun ArmyLine(vm: GameUi, onArmy: () -> Unit, modifier: Modifier = Modifier) {
    val s = vm.state
    Column(modifier) {
        val training = Training.queuedSpace(s)
        SectionLabel(
            "Your army · ${Village.used(s)} of ${Village.space(s)}" + when {
                Training.armyReady(s) -> " · ready"
                training > 0 -> " · $training training, all in ${shortTime(Training.allDone(s))}"
                else -> ""
            },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            val have = Troop.entries.filter { Village.ready(s, it) > 0 }
            // The names fit beside two tiles at most. With more kinds they took no width and stood
            // one letter to a line, so then the tiles scroll alone.
            Row(
                Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (t in have) UnitTile(t.icon, Village.ready(s, t))
                if (have.isEmpty()) Note("Nobody in camp.")
                else if (have.size <= 2) Column(Modifier.padding(start = 4.dp)) {
                    for (t in have) {
                        val n = Village.ready(s, t)
                        BasicText("$n ${if (n == 1) t.label else t.plural}", style = Kw.type.bodySmall.copy(color = KwColors.InkMuted))
                    }
                }
            }
            BasicText(
                "Edit",
                Modifier.kwClickable(onClickLabel = "Open the army", depth = 0.97f, onClick = onArmy).padding(8.dp),
                style = Kw.type.section.copy(color = KwColors.Crimson, textAlign = TextAlign.End),
            )
        }
    }
}

fun defenders(t: Target): String {
    val counts = t.posts.groupingBy { it.kind }.eachCount()
    // A boss is named, not counted.
    val units = counts.entries.sortedByDescending { it.key.boss }.joinToString(", ") { (k, n) ->
        if (k.boss) k.label else "$n " + if (n == 1) k.label.lowercase() else k.plural
    }
    val towers = t.sites.count { it.damage > 0 }
    return if (towers == 0) units else "$units and ${if (towers == 1) "a tower" else "$towers towers"}"
}

// The plaques.

/**
 * The name plaques over the open places, and the raider camp's plaque at the Hearth, which shows a
 * shield while today's defence is open, crossed swords on crimson while raiders wait and a dull
 * shield once the day is held. Hidden places get none.
 */
@Composable
private fun Plaques(
    s: GameState, places: List<Target>, picked: String, place: (String) -> Offset, onPick: (String) -> Unit,
    siege: Siege, home: Boolean,
) {
    val goal = nextGoal(s, places.firstOrNull()?.campaign)?.id
    val open = places.filter { Campaign.open(s, it) }
    val gap = with(LocalDensity.current) { 12.dp.toPx() }
    val edge = with(LocalDensity.current) { 8.dp.toPx() }
    val states = open.map { t ->
        val won = (s.stars[t.id] ?: 0) > 0
        when {
            t.id == goal -> PlaceState.Next
            Incursions.isOne(t.id) || t.repeatable && won -> PlaceState.Again
            else -> PlaceState.Taken
        }
    }
    // The camp's plaque is laid out like a taken place's, after the places.
    val ids = open.map { it.id } + CampaignMap.SIEGE
    val kinds = states + PlaceState.Taken
    Layout(
        {
            for ((t, state) in open.zip(states)) {
                PlaceMarker(
                    t.name, state, Modifier.kwClickable(onClickLabel = "Show ${t.name}") { onPick(t.id) }, stars = s.stars[t.id] ?: 0,
                    againLabel = if (Incursions.isOne(t.id)) "Until Monday" else "Raid again",
                    // Only the picked place shows its name; the card under the map holds the rest.
                    // The next place only says so, even when picked.
                    compact = state == PlaceState.Next || t.id != picked || home,
                )
            }
            val said = when (siege) {
                Siege.Raid -> "Raider camp at the Hearth. Raiders wait at the fog edge."
                Siege.Camp -> "Raider camp at the Hearth. Today's defence is open."
                Siege.Ash -> "Burnt-out raider camp at the Hearth. Today's defence is done."
            }
            PlaceMarker(
                "Raider camp", PlaceState.Taken,
                Modifier.kwClickable(onClickLabel = "Defend the village") { onPick(CampaignMap.SIEGE) }.semantics { contentDescription = said },
                compact = true, glyph = if (siege == Siege.Raid) KwIcon.Battle else KwIcon.Defend,
                crimson = siege == Siege.Raid, dull = siege == Siege.Ash,
            )
        },
        Modifier.fillMaxSize(),
    ) { ms, c ->
        val ps = ms.map { it.measure(c.copy(minWidth = 0, minHeight = 0)) }
        layout(c.maxWidth, c.maxHeight) {
            // Every place's marker is kept clear, then each plaque takes the first free spot.
            val dot = 16.dp.toPx()
            val taken = ids.map { Rect(place(it), dot) }.toMutableList()
            fun clampX(x: Float, w: Int) = x.coerceIn(edge, (c.maxWidth - w - edge).coerceAtLeast(edge))
            // The Next plaque goes first so it gets the spot above its place, then the picked
            // place's full plaque; the others sit above their place, or below or beside it when
            // that spot is already taken.
            val order = ps.indices.sortedBy { if (kinds[it] == PlaceState.Next) 0 else if (ids[it] == picked) 1 else 2 }
            for (i in order) {
                val pl = ps[i]
                val p = place(ids[i])
                val size = Size(pl.width.toFloat(), pl.height.toFloat())
                val r = run {
                    val x = clampX(p.x - pl.width / 2f, pl.width)
                    val left = clampX(p.x - gap - pl.width, pl.width)
                    val right = clampX(p.x + gap, pl.width)
                    val spots = listOf(
                        Offset(x, p.y - gap - pl.height),
                        Offset(x, p.y + gap),
                        Offset(left, p.y - pl.height / 2f),
                        Offset(right, p.y - pl.height / 2f),
                        Offset(left, p.y - gap - pl.height),
                        Offset(right, p.y - gap - pl.height),
                        Offset(left, p.y + gap),
                        Offset(right, p.y + gap),
                        Offset(x, p.y - 2 * gap - 2 * pl.height),
                        Offset(x, p.y + 2 * gap + pl.height),
                    ).map { Rect(it, size) }
                    // With the map crowded (ten places and the week's blight camps), no spot may be
                    // free: then the plaque takes the one it covers least of the others with.
                    fun covered(spot: Rect) = taken.sumOf { t -> spot.intersect(t).let { if (it.isEmpty) 0.0 else (it.width * it.height).toDouble() } }
                    spots.firstOrNull { spot -> taken.none { it.overlaps(spot) } } ?: spots.minBy(::covered)
                }
                taken += r
                pl.place(r.left.roundToInt(), r.top.roundToInt())
            }
        }
    }
}
