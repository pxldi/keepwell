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
import app.keepwell.core.FightStage
import app.keepwell.core.GameState
import app.keepwell.core.Habit
import app.keepwell.core.Kind
import app.keepwell.core.KeepStage
import app.keepwell.core.Onboarding
import app.keepwell.core.Starter
import app.keepwell.core.Tour
import app.keepwell.core.Troop
import app.keepwell.core.Village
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

private fun hasCamp(s: GameState): Boolean =
    s.buildings.any { it.kind == Kind.Camp } || s.sites.any { it.kind == Kind.Camp }

/** The building the tour points to in the build sheet, or null when it points to none. */
fun tourBuild(s: GameState): Kind? = when {
    s.tour == Tour.Build -> if (!hasCamp(s)) Kind.Camp else Kind.Barracks
    s.tour == Tour.Fight && Onboarding.fight(s) == FightStage.Camp -> Kind.Camp
    s.tour == Tour.Fight && Onboarding.fight(s) == FightStage.Workshop -> Kind.Barracks
    else -> null
}

/** A new habit as the welcome's [pick] suggests it; null is "My own", a blank one. */
fun starterHabit(id: String, pick: Starter?): Habit =
    if (pick == null) Habit(id, "") else Habit(id, pick.name, yields = pick.goal.pays, goal = pick.goal)

private fun kicker(t: Tour) = "${t.title} · ${t.number} of ${Tour.STEPS.size}"

/**
 * The first screen of a new game, after the mockup welcome-coc: the Hearth's flame, the name, the
 * idea in one line, and a first habit to pick. "Light the hearth" opens the editor with the pick.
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
                    "Each habit you keep brings in a share of the harvest. Its goal raises a building of its own.",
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
                "Light the hearth", { onPick(picks[chosen]) }, Modifier.padding(top = 16.dp).fillMaxWidth(),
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
        "Change the name if you like. Its goal raises a building in the village. Then tap Add habit.",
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
)

/**
 * The tour's coach mark for the step the game is at and the screen the player is on, with a pointer
 * at the control to use. It never blocks the controls: the player does each step with the real ones.
 */
@Composable
fun TourLayer(vm: GameUi, overlays: Overlays, screen: TourScreen, onNewHabit: () -> Unit) {
    val s = vm.state
    if (s.tour == Tour.Done || s.tour == Tour.Welcome || vm.fight != null) return
    if (s.tour == Tour.Sky) {
        if (screen == TourScreen.Village) SkyStep(vm.sky, kicker(Tour.Sky), onDone = vm::tourNext)
        return
    }
    val keep = if (s.tour == Tour.Keep) Onboarding.keep(s, vm.today, vm.timeOfDay) else null
    // Once the habit is kept, the Today sheet closes so the store it went to is in view.
    LaunchedEffect(keep is KeepStage.Kept) { if (keep is KeepStage.Kept) overlays.today = false }
    val coach = coachFor(vm, overlays, screen, keep, onNewHabit) ?: return
    val targets = LocalCoachTargets.current
    Box(Modifier.fillMaxSize()) {
        coach.target?.let { key -> targets?.get(key)?.let { CoachPointer(it, pointed = coach.pointed) } }
        val place = when (coach.place) {
            Place.Top -> Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp)
            Place.UnderTitle -> Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 64.dp)
            Place.Middle -> Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 250.dp)
            Place.Bottom -> Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 96.dp)
        }
        // The card swallows its own taps, so none falls through to the village; the clickable comes
        // after the padding so the space round the card stays open to the controls under it.
        CoachMark(
            kicker(s.tour), coach.title, coach.body,
            place.padding(horizontal = 16.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
            action = coach.action, onAction = coach.onAction,
        )
    }
}

private fun coachFor(vm: GameUi, o: Overlays, screen: TourScreen, keep: KeepStage?, onNewHabit: () -> Unit): Coach? {
    val s = vm.state
    val sheet = o.today || o.building || o.trading || o.growth || vm.selected != null || vm.selectedWall != null
    return when (s.tour) {
        Tour.Habit -> if (o.editing != null || screen != TourScreen.Village) null else Coach(
            "Make your first habit",
            "Something small you mean to do each day. Keeping it brings the village what it needs.",
            action = "Make a habit", onAction = onNewHabit,
        )
        Tour.Keep -> keepCoach(vm, o, screen, keep)
        Tour.Build -> buildCoach(vm, o, screen, sheet)
        Tour.Fight -> fightCoach(vm, o, screen, sheet)
        Tour.Farewell -> if (screen != TourScreen.Village) null else Coach(
            "The Wolf den is yours",
            "Its spoils are in the store. Next comes the Hearth: it reaches ${Village.hearthName(2)} after " +
                "${Kind.Hall.levels[1].activeDays} days you show up, and opens more to build. " +
                (s.habits.firstOrNull()?.let { "Come back tomorrow and keep ${it.name}." } ?: "Come back tomorrow."),
            action = "To the village", onAction = vm::tourNext,
        )
        else -> null
    }
}

private fun keepCoach(vm: GameUi, o: Overlays, screen: TourScreen, keep: KeepStage?): Coach? {
    if (screen != TourScreen.Village || o.editing != null) return null
    return when (keep) {
        null -> null
        is KeepStage.Open -> if (o.today) Coach(
            "Tap ${keep.habit.name}", "Do this once you have done it today. Its seal turns red and it brings in the day's harvest.",
            Place.Top, target = "habit:${keep.habit.id}",
        ) else Coach(
            "Keep it for today", "Done ${keep.habit.name} today? Open Today and tap it. Not yet? Do it now; the tour waits.",
            target = "today",
        )
        is KeepStage.Shut -> Coach(
            if (keep.closed) "${keep.habit.name} closed for today" else "${keep.habit.name} opens at ${clockText(keep.opens)}",
            (if (keep.closed) "A timed habit counts only inside its window. Tomorrow is another one. " else "A timed habit counts only inside its window. Keep it then. ") +
                "For now, on to the next step.",
            action = "Next", onAction = vm::tourNext,
        )
        is KeepStage.Kept -> if (o.today) null else Coach(
            keep.amount.parts.joinToString("  ") { (r, n) -> "+$n ${r.label}" },
            "The day's harvest went to the store, top right. Each habit you keep brings in its share of it, and farms and lumber camps make the harvest grow.",
            target = "bar:${(keep.amount.parts.firstOrNull()?.first ?: keep.habit.yields).name}", action = "Next", onAction = vm::tourNext,
        )
    }
}

private fun buildCoach(vm: GameUi, o: Overlays, screen: TourScreen, sheet: Boolean): Coach? {
    if (screen != TourScreen.Village || o.editing != null) return null
    val s = vm.state
    val needCamp = !hasCamp(s)
    val campSite = s.sites.firstOrNull { it.kind == Kind.Camp && !it.upgrade }
    val workshopSite = s.sites.firstOrNull { it.kind == Kind.Barracks && !it.upgrade }
    return when {
        // The placing bar already says how to move it, and an arrow would sit on those words.
        vm.placing != null -> Coach("A spot by the Hearth", "Tap Build here.", Place.Top, target = "place", pointed = false)
        o.building -> if (needCamp) Coach(
            "The army camp", "Tap it. Your troops gather here between fights.",
            Place.Top, target = "row:${Kind.Camp.name}",
        ) else Coach(
            "The workshop", "Tap it. It is paid from the store and wakes troops for your first fight.",
            Place.Top, target = "row:${Kind.Barracks.name}",
        )
        workshopSite != null || (campSite != null && Village.buildersFree(s) <= 0) -> if (sheet) null else Coach(
            "Builders at work",
            "This first one is quick. Later buildings take minutes or hours, and builders work ${Village.FOCUS_BUILD_SPEED} times faster while you focus.",
        )
        sheet -> null
        needCamp -> Coach("Build an army camp", "Your troops gather here between fights. Tap Build.", target = "build")
        else -> Coach("Build a workshop", "It wakes troops for the fight ahead. Tap Build.", target = "build")
    }
}

private fun fightCoach(vm: GameUi, o: Overlays, screen: TourScreen, sheet: Boolean): Coach? {
    if (o.editing != null) return null
    val s = vm.state
    val target = "Wolf den"
    return when (val stage = Onboarding.fight(s)) {
        FightStage.Camp -> when {
            screen != TourScreen.Village -> null
            o.building -> Coach("The army camp", "Tap it. Troops need a camp to gather in.", Place.Top, target = "row:${Kind.Camp.name}")
            vm.placing != null -> Coach("A spot by the Hearth", "Tap Build here.", Place.Top, target = "place", pointed = false)
            s.sites.any { it.kind == Kind.Camp } -> if (sheet) null else Coach("Builders at work", "The army camp is nearly up.")
            sheet -> null
            else -> Coach("Build an army camp first", "Troops need a camp to gather in. Tap Build.", target = "build")
        }
        FightStage.Workshop -> when {
            screen != TourScreen.Village -> null
            o.building -> Coach("The workshop", "Tap it. Troops need one to wake.", Place.Top, target = "row:${Kind.Barracks.name}")
            vm.placing != null -> Coach("A spot by the Hearth", "Tap Build here.", Place.Top, target = "place", pointed = false)
            s.sites.any { it.kind == Kind.Barracks } -> if (sheet) null else Coach("Builders at work", "The workshop is nearly up.")
            sheet -> null
            else -> Coach("Build a workshop first", "Troops need one to wake. Tap Build.", target = "build")
        }
        is FightStage.Train -> {
            val n = stage.more
            val what = if (n == 1) "1 clay brute" else "$n clay brutes"
            when (screen) {
                TourScreen.Army -> Coach(
                    "Train $what", "Tap the plus${if (n > 1) " $n times" else ""}. Each costs ${Troop.Warden.cost.food} dew, trains at the workshop and then waits in camp.",
                    Place.Bottom, target = "train:${Troop.Warden.name}",
                )
                TourScreen.Village -> if (sheet) null else Coach(
                    "Make a small army", "The $target is next. Train ${if (n == 1) "1 more clay brute" else "$n more clay brutes"} first. Tap Army.", target = "army",
                )
                else -> null
            }
        }
        is FightStage.Waiting -> when (screen) {
            TourScreen.Army -> Coach(
                "Training", "Today each troop takes a few seconds. Later ones take minutes, and every habit you keep trains them faster.",
                Place.Bottom,
            )
            TourScreen.Village -> if (sheet) null else Coach("Training", "Your clay brutes are nearly ready.", target = "army")
            else -> null
        }
        FightStage.Attack -> when {
            screen == TourScreen.Army -> Coach("Your army is ready", "Close the army and tap Battle.", Place.Bottom)
            screen == TourScreen.Campaign -> Coach(
                "Attack the $target", "Fog wolves hold it. In the fight, pick clay brutes and tap the grass to send them in, all from one side.",
                Place.UnderTitle, target = "attack",
            )
            screen != TourScreen.Village -> null
            sheet -> null
            else -> Coach("Your army is ready", "Tap Battle and attack the $target.", target = "battle")
        }
    }
}
