package app.keepwell.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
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
import app.keepwell.core.Starter
import app.keepwell.core.Tour
import app.keepwell.core.Troop
import app.keepwell.core.Villagers
import java.time.LocalDateTime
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
import app.keepwell.ui.kit.KwTextShadow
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

/** A new habit as the welcome's [pick] suggests it; null is "My own", a blank one. */
fun starterHabit(id: String, pick: Starter?): Habit =
    if (pick == null) Habit(id, "") else Habit(id, pick.name, yields = pick.goal.pays, goal = pick.goal)

private fun kicker(t: Tour) = "${t.title} · ${t.number} of ${Tour.STEPS.size}"

/** A habit's name short enough that a coach mark's title stays on one line and its body on two. */
internal fun tourName(h: Habit, max: Int = 14): String = h.name.trim().let { if (it.length > max) it.take(max - 1).trimEnd() + "…" else it }

/**
 * The first screen of a new game, after the mockup welcome-coc: the Hearth's flame, the name, the
 * idea in one line, and a first habit to pick. "Start" opens the editor with the pick.
 */
@Composable
fun WelcomeScreen(onPick: (Starter?) -> Unit, @Suppress("UNUSED_PARAMETER") onSkip: () -> Unit = {}) {
    val picks: List<Starter?> = Onboarding.STARTERS + listOf(null)
    var chosen by remember { mutableIntStateOf(1) }
    Box(
        Modifier.fillMaxSize()
            .background(Brush.radialGradient(0f to Color(0x33281C14), 0.7f to Color(0xD91A141C), 1f to Color(0xF0141016)))
            // The village under the welcome takes no taps.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(28.dp))
            FlameMedallion(null, size = 84.dp)
            BasicText("Keepwell", Modifier.padding(top = 8.dp), style = Kw.type.hero.copy(color = KwColors.LightCream, shadow = KwTextShadow.Embossed))
            BasicText(
                "Keep your habits. The village grows.",
                style = Kw.type.section.copy(fontSize = Kw.type.section.fontSize * 1.14f, color = Color(0xFFF2C98A), shadow = KwTextShadow.OnDark, textAlign = TextAlign.Center),
            )
            FramedPanel(Modifier.padding(top = 18.dp).fillMaxWidth(), contentPadding = 12.dp) {
                BasicText("Pick a first habit", Modifier.fillMaxWidth(), style = Kw.type.sheetTitle.copy(color = KwColors.Ink, textAlign = TextAlign.Center))
                BasicText(
                    "Each habit you keep brings in a share of the harvest. Its goal adds a building of its own.",
                    Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 10.dp, start = 8.dp, end = 8.dp),
                    style = Kw.type.body.copy(color = KwColors.InkMuted, textAlign = TextAlign.Center),
                )
                for (row in picks.indices.chunked(3)) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 7.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        for (i in row) {
                            val p = picks[i]
                            ChoiceCard(
                                p?.goal?.kind?.icon ?: KwIcon.Plus, p?.name ?: "My own", chosen == i, { chosen = i },
                                Modifier.weight(1f).semantics { role = Role.RadioButton },
                                detail = p?.goal?.kind?.label?.lowercase() ?: "you choose",
                            )
                        }
                    }
                }
            }
            StepDots(Tour.STEPS.size, 0, Modifier.padding(top = 18.dp))
            KwButton(
                "Start", { onPick(picks[chosen]) }, Modifier.padding(top = 16.dp).fillMaxWidth(),
                tone = ButtonTone.Ember, size = ButtonSize.Large, icon = KwIcon.Begin,
            )
            Spacer(Modifier.height(16.dp))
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
    if (s.tour == Tour.Sky && screen == TourScreen.Village) {
        SkyStep(vm.sky, kicker(Tour.Sky), onDone = vm::tourNext)
        return
    }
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
    if (away && !(s.tour == Tour.Defend && screen == TourScreen.Campaign) && s.tour != Tour.Habit) {
        return Coach("Back to the village", "The tour goes on there.", if (screen == TourScreen.Army) Place.Bottom else Place.UnderTitle)
    }
    return when (s.tour) {
        Tour.Habit -> if (o.editing != null || screen != TourScreen.Village) null else Coach(
            "Make your first habit",
            "Something you mean to do each day.",
            action = "Make a habit", onAction = onNewHabit,
        )
        Tour.Keep -> keepCoach(vm, o, screen, keep)
        Tour.Build -> buildCoach(vm, o, screen, sheet)
        Tour.Defend -> defendCoach(o, screen, sheet)
        Tour.Farewell -> if (screen != TourScreen.Village || sheet) null else Coach(
            "Until tomorrow",
            s.habits.firstOrNull()?.let { "Keep ${tourName(it)} again and its villager goes back to work." } ?: "Keep a habit and the village grows.",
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

private fun defendCoach(o: Overlays, screen: TourScreen, sheet: Boolean): Coach? = when {
    o.editing != null -> null
    screen == TourScreen.Campaign -> Coach("Defend the Hearth", "Tap Defend and watch your tower.", Place.UnderTitle, target = "defend")
    screen != TourScreen.Village || sheet -> null
    else -> Coach("Raiders come once a day", "Your tower holds them off. Tap Battle.", target = "battle")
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
    val covered = o.today || o.building || o.trading || o.growth || o.sound || o.screen || o.apps || o.evening || o.editing != null ||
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
