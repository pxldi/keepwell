package app.keepwell.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.keepwell.core.Building
import app.keepwell.core.GameState
import app.keepwell.core.Habit
import app.keepwell.core.HabitDay
import app.keepwell.core.Hint
import app.keepwell.core.Hints
import app.keepwell.core.Homes
import app.keepwell.core.KeepStage
import app.keepwell.core.Kind
import app.keepwell.core.Lamp
import app.keepwell.core.Onboarding
import app.keepwell.core.Rhythms
import app.keepwell.core.DayCall
import app.keepwell.core.Schedule
import app.keepwell.core.Starter
import app.keepwell.core.Theme
import app.keepwell.core.Tour
import app.keepwell.core.Troop
import app.keepwell.core.Villagers
import java.time.LocalDateTime
import java.time.LocalTime
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.ChoiceCard
import app.keepwell.ui.kit.CoachMark
import app.keepwell.ui.kit.CoachPointer
import app.keepwell.ui.kit.FlameMedallion
import app.keepwell.ui.kit.FramedPanel
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwIconImage
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.GhostButton
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwRadius
import app.keepwell.ui.kit.KwShadow
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.SegmentedChoice
import app.keepwell.ui.kit.kwClickable
import app.keepwell.ui.kit.kwFrame
import app.keepwell.ui.kit.rememberKwHaptics
import app.keepwell.ui.kit.LocalCoachTargets
import app.keepwell.ui.kit.StepDots

/** The full screens the tour can find the player on. */
enum class TourScreen { Village, Army, Campaign, Other }

/** The building the tour points to in the build sheet: its tower, until one stands or is under way. */
fun tourBuild(s: GameState): Kind? =
    if (s.tour == Tour.Build && s.sites.none { it.kind == Onboarding.BUILD } && !Onboarding.towered(s)) Onboarding.BUILD else null

/**
 * The building the tour turns the camera to: the first habit's home once it is kept, and again at
 * the farewell, so the tour ends with the habit's villager in view.
 */
fun tourHome(vm: GameUi, todayOpen: Boolean): Building? {
    val s = vm.state
    val show = when (s.tour) {
        Tour.Keep -> !todayOpen && Onboarding.keep(s, vm.today, vm.timeOfDay) is KeepStage.Kept
        Tour.Farewell -> true
        else -> false
    }
    return if (show) Onboarding.home(s) else null
}

private fun kicker(t: Tour) = "${t.title} · ${t.number} of ${Tour.STEPS.size}"

/** A habit's name short enough that a coach mark's title stays on one line and its body on two. */
internal fun tourName(h: Habit, max: Int = 14): String = h.name.trim().let { if (it.length > max) it.take(max - 1).trimEnd() + "…" else it }

/**
 * The first screen of a new game: the name, and habits to start with in four groups. The owner picks
 * up to [Onboarding.MOST], says when the daily reminder should come, and the village starts with them.
 * Whoever has a habit of their own in mind writes it instead ([onOwn]).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeScreen(onStart: (List<Starter>, LocalTime?) -> Unit, onOwn: () -> Unit, chosen: List<Starter> = emptyList()) {
    var picks by remember { mutableStateOf(chosen) }
    var call by remember { mutableIntStateOf(2) }
    val ask = rememberNotifyAsk()
    val kw = rememberKwHaptics()
    Column(
        Modifier.fillMaxSize()
            .background(Backdrop)
            // The village under the welcome takes no taps. A clickable here would read as one big button.
            .pointerInput(Unit) { detectTapGestures {} }
            .statusBarsPadding(),
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
            Row(Modifier.padding(top = 22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                FlameMedallion(null, size = 62.dp)
                Column {
                    BasicText("Keepwell", style = Kw.type.display.copy(color = KwColors.Ink))
                    BasicText("Keep a habit and a small village grows.", style = Kw.type.body.copy(color = KwColors.InkSoft))
                }
            }
            BasicText("What do you want to keep?", Modifier.padding(top = 26.dp), style = Kw.type.sheetTitle.copy(color = KwColors.Ink))
            BasicText("Two or three are plenty to begin with. You can change them any time.", Modifier.padding(top = 2.dp), style = Kw.type.body.copy(color = KwColors.InkMuted))
            for (theme in Theme.entries) {
                BasicText(theme.label, Modifier.padding(top = 18.dp, bottom = 8.dp, start = 2.dp), style = Kw.type.section.copy(color = KwColors.InkSoft))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (s in Onboarding.STARTERS.filter { it.theme == theme }) {
                        val on = s in picks
                        PickChip(s.icon.icon, s.name, weekly(s), on) {
                            if (on) picks = picks - s
                            else if (picks.size < Onboarding.MOST) { kw.light(); picks = picks + s }
                            else kw.reject()
                        }
                    }
                }
            }
            GhostButton("Write my own instead", onOwn, Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp, bottom = 10.dp))
        }
        Column(
            Modifier.fillMaxWidth().kwFrame(Corners.top(KwRadius.Sheet), KwBrush.Card, shadows = KwShadow.Card)
                .navigationBarsPadding().padding(horizontal = 18.dp).padding(top = 16.dp, bottom = 16.dp),
        ) {
            BasicText("One reminder a day", Modifier.padding(start = 4.dp, bottom = 8.dp), style = Kw.type.titleSmall.copy(color = KwColors.InkSoft))
            SegmentedChoice(listOf("None", "At ${clockText(DayCall.MORNING)}", "At ${clockText(DayCall.EVENING)}"), call, { call = it })
            KwButton(
                when (picks.size) {
                    0 -> "Start"
                    1 -> "Start with 1 habit"
                    else -> "Start with ${picks.size} habits"
                },
                {
                    if (call > 0) ask()
                    onStart(picks, listOf(null, DayCall.MORNING, DayCall.EVENING)[call])
                },
                Modifier.padding(top = 12.dp).fillMaxWidth(),
                size = ButtonSize.Large, enabled = picks.isNotEmpty(), reason = if (picks.isEmpty()) "Pick a habit first" else null,
            )
        }
    }
}

/** "3 times a week" for a starter that is not daily. */
private fun weekly(s: Starter): String? = (s.schedule as? Schedule.TimesPerWeek)?.let { "${it.times} times a week" }

/** One habit to pick: its picture and name in a pill that turns coral. */
@Composable
private fun PickChip(icon: KwIcon, name: String, detail: String?, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.kwClickable(depth = 0.95f, role = Role.Checkbox, onClick = onClick)
            .semantics(mergeDescendants = true) { stateDescription = if (on) "Picked" else "Not picked" }
            .kwFrame(
                Corners(KwRadius.Row), KwBrush.solid(if (on) KwColors.CoralTint else KwColors.Card),
                rings = listOf(Ring(2.dp, if (on) KwColors.Coral else KwColors.Line)),
            )
            .padding(start = 9.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KwIconImage(icon, 28.dp)
        Column {
            BasicText(name, style = Kw.type.titleSmall.copy(color = if (on) KwColors.CoralDeep else KwColors.Ink))
            if (detail != null) BasicText(detail, style = Kw.type.caption.copy(color = KwColors.InkMuted))
        }
    }
}

/** The tour's word inside the editor, while the first habit is being made. */
@Composable
fun HabitTip(modifier: Modifier = Modifier) {
    CoachMark(
        kicker(Tour.Habit), "Make it yours",
        "Change the name if you like. Its goal adds a building. Then tap Add habit.",
        modifier,
    )
}

/**
 * Where a coach mark sits: high on the screen, clear of an open sheet; under the map's title pill;
 * low over the village, under the scene and clear of the bottom row's pointers; or at the foot, over
 * a list that is done with.
 */
private enum class Place { Top, UnderTitle, Middle, Bottom }

private class Coach(
    val title: String,
    val body: String,
    val place: Place = Place.Middle,
    val target: String? = null,
    val action: String? = null,
    val onAction: () -> Unit = {},
    /** False rings the target without an arrow, where an arrow would cover the words round it. */
    val pointed: Boolean = true,
    /** False draws the ring alone, where the screen already says what to tap. */
    val card: Boolean = true,
)

/**
 * The tour's coach mark for the step the game is at and the screen the player is on, with a pointer
 * at the control to use. It never blocks the controls: the player does each step with the real ones.
 */
@Composable
fun TourLayer(vm: GameUi, overlays: Overlays, screen: TourScreen, onNewHabit: () -> Unit) {
    val s = vm.state
    if (s.tour == Tour.Done || s.tour == Tour.Welcome || vm.fight != null) return
    val keep = if (s.tour == Tour.Keep) Onboarding.keep(s, vm.today, vm.timeOfDay) else null
    // Once the habit is kept, the Today sheet closes so the store it went to is in view.
    LaunchedEffect(keep is KeepStage.Kept) { if (keep is KeepStage.Kept) overlays.today = false }
    val coach = coachFor(vm, overlays, screen, keep, onNewHabit) ?: return
    CoachLayer(coach, kicker(s.tour))
}

/** A coach mark where [coach] places it, and the ring on its target when that is on screen. */
@Composable
private fun CoachLayer(coach: Coach, kicker: String?) {
    val targets = LocalCoachTargets.current
    Box(Modifier.fillMaxSize()) {
        coach.target?.let { key -> targets?.get(key)?.let { CoachPointer(it, pointed = coach.pointed) } }
        if (!coach.card) return@Box
        val place = when (coach.place) {
            Place.Top -> Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp)
            Place.UnderTitle -> Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 64.dp)
            Place.Middle -> Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 300.dp)
            Place.Bottom -> Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 96.dp)
        }
        // The card swallows its own taps, so none falls through to the village; the clickable comes
        // after the padding so the space round the card stays open to the controls under it.
        CoachMark(
            kicker, coach.title, coach.body,
            place.padding(horizontal = 16.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
            action = coach.action, onAction = coach.onAction,
        )
    }
}

private fun coachFor(vm: GameUi, o: Overlays, screen: TourScreen, keep: KeepStage?, onNewHabit: () -> Unit): Coach? {
    val s = vm.state
    val sheet = o.today || o.building || o.trading || o.growth || vm.selected != null || vm.selectedWall != null
    // The rest of the tour happens in the village; on the army or the map a mark leads back.
    val away = screen == TourScreen.Army || screen == TourScreen.Campaign
    if (away && s.tour != Tour.Habit) {
        return Coach("Back to the village", "The tour goes on there.", if (screen == TourScreen.Army) Place.Bottom else Place.UnderTitle)
    }
    return when (s.tour) {
        Tour.Habit -> if (o.editing != null || screen != TourScreen.Village) null else Coach(
            "Make your first habit",
            "Something you mean to do each day.",
            action = "Make a habit", onAction = onNewHabit,
        )
        Tour.Keep -> keepCoach(vm, o, screen, keep)
        Tour.Gift -> if (screen != TourScreen.Village || sheet || o.editing != null || o.gift) null else Coach(
            "It brought a gift", "Every full day brings one. Tap the box.", target = "gift",
        )
        Tour.Build -> buildCoach(vm, o, screen, sheet)
        Tour.Farewell -> if (screen != TourScreen.Village || sheet) null else Coach(
            "Until tomorrow",
            when {
                s.habits.isEmpty() -> "Keep a habit and the village grows."
                s.habits.size == 1 -> "Keep ${tourName(s.habits[0])} again and the next gift comes."
                else -> "Keep all ${s.habits.size} on one day and the next gift comes."
            },
            target = TOUR_HOME, pointed = false, action = "To the village", onAction = vm::tourNext,
        )
        else -> null
    }
}

/** The coach target the village puts on the first habit's home building ([tourHome]). */
const val TOUR_HOME = "home"

private fun keepCoach(vm: GameUi, o: Overlays, screen: TourScreen, keep: KeepStage?): Coach? {
    if (screen != TourScreen.Village || o.editing != null) return null
    return when (keep) {
        null -> null
        is KeepStage.Open -> if (o.today) Coach(
            "Tap ${tourName(keep.habit)}", "Tap it once you have kept it today.",
            Place.Top, target = "habit:${keep.habit.id}",
        ) else Coach(
            "Keep it for today", "Did ${tourName(keep.habit)} today? Hold its medal. The tour waits.",
            target = "habit:${keep.habit.id}",
        )
        is KeepStage.Shut -> Coach(
            if (keep.closed) "${tourName(keep.habit)} closed for today" else "${tourName(keep.habit)} opens at ${clockText(keep.opens)}",
            "It counts only in its window. For now, on to the next step.",
            action = "Next", onAction = vm::tourNext,
        )
        is KeepStage.Kept -> if (o.today) null else Coach(
            "${tourName(keep.habit)} kept",
            keptLine(vm, keep.habit),
            target = TOUR_HOME, pointed = false, action = "Next", onAction = vm::tourNext,
        )
    }
}

/**
 * What the kept habit changed in the village, as the scene shows it now. Before the owner's day
 * starts the villager and the lamp still show the day before, so the line says when they turn.
 */
private fun keptLine(vm: GameUi, habit: Habit): String {
    val s = vm.state
    val now = LocalDateTime.of(vm.today, vm.timeOfDay)
    val working = Villagers.of(s, now, s.habits.size).firstOrNull { it.habit.id == habit.id }?.day == HabitDay.Kept
    val lit = Onboarding.home(s)?.let { Homes.lamps(s, vm.today, vm.timeOfDay, Rhythms.starts(s))[it.id] } == Lamp.Lit
    return if (working && lit) "Its villager goes to work, and its lamp is lit." else "Its villager and lamp show it from ${clockText(Rhythms.starts(s))}."
}

private fun buildCoach(vm: GameUi, o: Overlays, screen: TourScreen, sheet: Boolean): Coach? {
    if (screen != TourScreen.Village || o.editing != null) return null
    val s = vm.state
    val site = s.sites.any { it.kind == Onboarding.BUILD }
    return when {
        // The placing bar already says how to move it, and an arrow would sit on those words.
        vm.placing != null -> Coach("A spot for the tower", "Tap Build here.", Place.Top, target = "place", pointed = false)
        o.building -> if (site) null else Coach(
            "The tower", "Tap it. It shoots raiders.",
            Place.Top, target = "row:${Onboarding.BUILD.name}",
        )
        sheet -> null
        site -> Coach("Builders at work", "This first tower is quick. Later buildings take longer.")
        else -> Coach(
            "Spend your deed",
            (s.habits.firstOrNull()?.let { "Keeping ${tourName(it)} gave you a deed. " } ?: "A kept habit gives a deed. ") + "Tap Build.",
            target = "build",
        )
    }
}

/** The building a first-time moment asks for, which the build sheet puts on top while it shows. */
fun momentBuild(h: Hint?): Kind? = when (h) {
    Hint.Camp -> Kind.Camp
    Hint.Workshop -> Kind.Barracks
    else -> null
}

/**
 * A first-time moment ([Hint.ringed]) after the tour: a coach mark rings the control that starts the
 * system, and follows it through the sheet or screen it opens. A due moment counts as shown only
 * once its ring is on screen, so one picked while Today covers the village is not spent unseen:
 * [onShown] marks it then, and [shown] is the moment on screen since. It ends with OK ([onDone]),
 * or once what it asks for is done, and the next due moment may then take its place. Nothing waits for it, so it has no Skip.
 */
@Composable
fun MomentLayer(vm: GameUi, overlays: Overlays, screen: TourScreen, shown: Hint?, onShown: (Hint) -> Unit, onDone: () -> Unit) {
    val s = vm.state
    if (s.tour != Tour.Done || vm.fight != null) return
    // A moment whose system was started gives way, so the next one can come on a later day.
    val live = shown?.takeIf { Hints.shows(it, s, vm.today) }
    val hint = live ?: Hints.due(s, vm.today)?.takeIf { it.ringed }
    val coach = hint?.let { momentCoach(vm, overlays, screen, it, first = live == null, onDone) } ?: return
    // Words about a control that is not on screen would only confuse, so the card goes with its ring.
    if (coach.target?.let { LocalCoachTargets.current?.get(it) } == null) return
    if (live == null) LaunchedEffect(hint) { onShown(hint) }
    CoachLayer(coach, kicker = null)
}

/** The coach target on the Attack button of the den's card on the map. */
val DEN_ATTACK = "attack:${Hints.DEN.id}"

/**
 * The coach mark for moment [h] on [screen], or null where its control is out of sight. A [first]
 * showing waits for the village with nothing over it, so the ring is sure to be seen.
 */
private fun momentCoach(vm: GameUi, o: Overlays, screen: TourScreen, h: Hint, first: Boolean, onDone: () -> Unit): Coach? {
    val title = h.title ?: return null
    val covered = o.today || o.building || o.trading || o.growth || o.sound || o.screen || o.apps || o.evening || o.gift || o.friends || o.editing != null ||
        vm.selected != null || vm.selectedWall != null || vm.selectedTrap != null || vm.selectedKeepsake != null ||
        vm.wallDraft != null || vm.trapping != null || vm.placingKeepsake != null || vm.chronicle != null || vm.news != null
    // Build and Battle get no arrow: at a corner tile it would lie on the chips above the tile.
    fun ring(body: String, target: String, place: Place = Place.Middle, pointed: Boolean = true) =
        Coach(title, body, place, target = target, action = "OK", onAction = onDone, pointed = pointed)
    if (first && (screen != TourScreen.Village || covered || vm.placing != null)) return null
    return when (h) {
        Hint.Camp, Hint.Workshop -> {
            val kind = momentBuild(h) ?: return null
            val placing = vm.placing
            when {
                screen != TourScreen.Village -> null
                // The placing bar already says where to tap, so the ring is enough.
                placing != null -> if (placing.kind == kind) Coach(title, "", target = "place", pointed = false, card = false) else null
                o.building && o.editing == null -> ring(if (h == Hint.Camp) "It holds the troops you train. Tap Army camp." else "It trains troops for your attacks. Tap Workshop.", "row:${kind.name}", Place.Top)
                covered -> null
                else -> ring(h.text, "build", pointed = false)
            }
        }
        Hint.Train -> when {
            // A card would cover the army sheet's header or its rows, so the ring marks the button alone.
            screen == TourScreen.Army -> Coach(title, "", target = "train:${Troop.Warden.name}", pointed = false, card = false)
            screen != TourScreen.Village || covered || vm.placing != null -> null
            else -> ring(h.text, "army")
        }
        Hint.Raid -> when {
            screen == TourScreen.Campaign -> ring("Tap Attack and watch your troops.", DEN_ATTACK, Place.UnderTitle)
            screen != TourScreen.Village || covered || vm.placing != null -> null
            else -> ring(h.text, "battle", pointed = false)
        }
        else -> null
    }
}
