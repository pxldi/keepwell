package app.keepwell.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.keepwell.core.Actions
import app.keepwell.core.Construction
import app.keepwell.core.FocusOutcome
import app.keepwell.core.Rules
import app.keepwell.core.Training
import app.keepwell.core.GameState
import app.keepwell.core.Village
import app.keepwell.ui.kit.BackButton
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.Amount
import app.keepwell.ui.kit.FramedPanel
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwFill
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwTextShadow
import app.keepwell.ui.kit.LabeledProgressBar
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.SegmentedChoice
import app.keepwell.ui.kit.countUp
import app.keepwell.ui.kit.kwStamp
import app.keepwell.ui.kit.rememberKwHaptics

/**
 * A focus session puts the builders to work: every minute is one ember, with a bonus for finishing.
 * Switching to another app ends the session early at half the minutes; locking the phone does not.
 * Nothing earned is taken away. [onBuild] and [onTrain] open the build sheet and the army, for
 * when a session would have nothing to speed up.
 */
@Composable
fun FocusScreen(vm: GameUi, onBack: () -> Unit, onBuild: (() -> Unit)? = null, onTrain: (() -> Unit)? = null) {
    // A session that ends while this screen shows gets its result card here; leaving the screen drops it.
    DisposableEffect(vm) {
        vm.focusOnScreen = true
        onDispose {
            vm.focusOnScreen = false
            vm.closeFocusOutcome()
        }
    }
    Box(Modifier.fillMaxSize()) {
        World(see = true) {
            VillageScene(vm.state, Modifier.fillMaxSize(), rememberIsoCam(centre = Village.SIZE / 2f + 1f, half = 9f, reach = Village.OPEN.last() / 2f))
        }
        Mist(bottom = 360.dp)
        FocusHud(vm, onBack, onBuild, onTrain)
    }
}

/** The session over the village: the clock while it runs, its result once it ends, the lengths to pick otherwise. */
@Composable
fun FocusHud(vm: GameUi, onBack: () -> Unit, onBuild: (() -> Unit)? = null, onTrain: (() -> Unit)? = null) {
    val left = vm.focusSecondsLeft
    val running = left != null
    val outcome = vm.focusOutcome
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            BasicText(
                if (running && busy(vm.state)) "Builders at work" else "Focus",
                Modifier.padding(start = 14.dp),
                style = Kw.type.display.copy(fontSize = Kw.type.display.fontSize * 0.85f, color = KwColors.LightCream, shadow = KwTextShadow.Embossed),
            )
        }
        // Before a start the picker below explains the session, so the notes up here are only for a running one.
        if (running) {
            LightNote("Lock the phone if you like. Switching apps ends the session early, at half the embers.", Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp))
            LightNote(workLine(vm.state, true), Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp))
        }
        Spacer(Modifier.weight(1f))
        if (left != null) {
            val total = vm.focusMinutes * 60
            var leaving by remember { mutableStateOf(false) }
            BasicText(
                "%d:%02d".format(left / 60, left % 60),
                Modifier.fillMaxWidth(),
                style = Kw.type.hero.copy(
                    fontFamily = Kw.type.title.fontFamily, fontSize = Kw.type.hero.fontSize * 1.2f, lineHeight = Kw.type.hero.lineHeight * 1.2f,
                    color = Color(0xFFFFF3D6), textAlign = TextAlign.Center, shadow = Shadow(Color(0xFF3A1A0A), Offset(0f, 6f), 0f),
                ),
            )
            FramedPanel(Modifier.padding(16.dp).fillMaxWidth()) {
                val earned = (total - left) / 60
                LabeledProgressBar(1f - left.toFloat() / total, if (earned == 0) "The first ember comes after a minute" else "$earned embers so far", fill = KwFill.Embers)
                Spacer(Modifier.height(12.dp))
                if (leaving) {
                    Note("Leave early for half the embers and no banked screen time?", Modifier.padding(horizontal = 4.dp))
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KwButton("Keep going", { leaving = false }, Modifier.weight(1f), tone = ButtonTone.Ember)
                        KwButton("Leave early", { leaving = false; vm.leaveFocus() }, Modifier.weight(1f), tone = ButtonTone.Gold)
                    }
                } else {
                    KwButton("Leave early", { leaving = true }, Modifier.fillMaxWidth(), tone = ButtonTone.Gold)
                }
            }
        } else if (outcome != null) {
            FramedPanel(Modifier.padding(16.dp).fillMaxWidth()) { FocusResultCard(outcome, vm::closeFocusOutcome) }
        } else {
            FramedPanel(Modifier.padding(16.dp).fillMaxWidth()) { FocusPicker(vm, onOpen = {}, onBuild = onBuild, onTrain = onTrain) }
        }
    }
}

/**
 * The lengths and the start. While a session runs it offers the way back to it. [onOpen] shows
 * the session; it also runs right after a start. When nothing is being built or trained,
 * [onBuild] and [onTrain] offer something for the session to speed up.
 */
@Composable
fun ColumnScope.FocusPicker(vm: GameUi, onOpen: () -> Unit, onBuild: (() -> Unit)? = null, onTrain: (() -> Unit)? = null) {
    // The countdown notification needs this. A no still lets the session run, with no notification.
    val context = LocalContext.current
    val kw = rememberKwHaptics()
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        kw.light()
        vm.startFocus()
        onOpen()
    }
    val begin = {
        val granted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            kw.light()
            vm.startFocus()
            onOpen()
        } else {
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val left = vm.focusSecondsLeft
    if (left != null) {
        SectionLabel("A session is running")
        Note("%d:%02d left. ".format(left / 60, left % 60) + workLine(vm.state, true), Modifier.padding(horizontal = 4.dp))
        Spacer(Modifier.height(12.dp))
        KwButton("Back to the session", onOpen, Modifier.fillMaxWidth(), tone = ButtonTone.Ember, icon = KwIcon.Focus)
        return
    }
    SectionLabel("Focus session")
    Note("Each minute is 1 ember, +${Rules.FOCUS_FINISH_BONUS_PERCENT}% if you finish.", Modifier.padding(horizontal = 4.dp))
    Note(
        "Meanwhile builders work ${Village.FOCUS_BUILD_SPEED} times faster and training runs ${Training.FOCUS_SPEED} times faster. " +
            "A finished session banks half its minutes as screen time.",
        Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp),
    )
    Note(workLine(vm.state, false), Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp), color = KwColors.InkSoft)
    if (!busy(vm.state) && (onBuild != null || onTrain != null)) {
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onBuild != null) KwButton("Build", onBuild, Modifier.weight(1f), tone = ButtonTone.Gold, size = ButtonSize.Small, icon = KwIcon.Build)
            if (onTrain != null) KwButton("Train", onTrain, Modifier.weight(1f), tone = ButtonTone.Gold, size = ButtonSize.Small, icon = KwIcon.Army)
        }
    }
    Spacer(Modifier.height(10.dp))
    val lengths = if (vm.debug) listOf(1, 25, 50) else listOf(10, 25, 50)
    SegmentedChoice(
        lengths.map { if (it == 1) "1 min (demo)" else "$it min" },
        lengths.indexOf(vm.focusPlanned).coerceAtLeast(0),
        { vm.focusPlanned = lengths[it] },
    )
    Spacer(Modifier.height(12.dp))
    KwButton("Start · ${vm.focusPlanned} min", begin, Modifier.fillMaxWidth(), tone = ButtonTone.Ember, size = ButtonSize.Large, icon = KwIcon.Focus)
}

/** What a finished session paid, what it sped up and the screen time it banked. */
@Composable
fun ColumnScope.FocusResultCard(o: FocusOutcome, onClose: () -> Unit) {
    val r = o.result
    val kw = rememberKwHaptics()
    LaunchedEffect(Unit) { kw.firm() }
    val embers = countUp(o.embers, key = 1, delay = 140)
    SectionLabel(if (r.finished) "Session held" else "Session ended early")
    Row(
        Modifier.fillMaxWidth().kwStamp(key = 1, from = 1.5f),
        horizontalArrangement = Arrangement.Center,
    ) {
        Amount(KwIcon.Embers, "+$embers", iconSize = 34.dp, large = true)
    }
    Spacer(Modifier.height(6.dp))
    val lines = listOf(
        if (r.finished) "${r.minutesDone} min of focus, +${Rules.FOCUS_FINISH_BONUS_PERCENT}% for finishing."
        else "You left after ${r.minutesDone} of ${r.minutesPlanned} min, so half the minutes pay.",
        spedLine(o),
        if (r.finished) "${o.banked} min of screen time banked for today." else "Only a session held to the end banks screen time.",
    )
    for (line in lines) Note(line, Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp))
    Spacer(Modifier.height(12.dp))
    KwButton("Done", onClose, Modifier.fillMaxWidth(), tone = ButtonTone.Ember)
}

/** True when a session would speed something up: a site or a training queue. */
private fun busy(s: GameState): Boolean = s.sites.isNotEmpty() || Training.busy(s)

/** "the farm", "level 2 of the hall". */
private fun siteName(c: Construction): String =
    if (c.upgrade) "level ${c.level} of the ${c.kind.label.lowercase()}" else "the ${c.kind.label.lowercase()}"

private fun spedLine(o: FocusOutcome): String {
    val training = "Training ran ${Training.FOCUS_SPEED} times faster."
    if (o.sites.isEmpty()) return if (o.trained) training else "Nothing was being built or trained, so nothing was sped up."
    val names = o.sites.take(2).map(::siteName) + if (o.sites.size > 2) listOf("${o.sites.size - 2} more") else emptyList()
    val on = if (names.size == 1) names[0] else names.dropLast(1).joinToString(", ") + " and " + names.last()
    return "Builders worked ${Village.FOCUS_BUILD_SPEED} times faster on $on." + if (o.trained) " $training" else ""
}

/**
 * What a session speeds up and when it is done, for a [running] one or one about to start. Says
 * so plainly when nothing is being built or trained.
 */
private fun workLine(s: GameState, running: Boolean): String {
    val first = s.sites.minByOrNull { it.left }
    val training = Training.busy(s)
    if (first == null && !training) {
        return if (running) "Nothing is being built or trained, so this session speeds nothing up. It still pays embers."
        else "Nothing is being built or trained, so a session now would speed nothing up."
    }
    val train = if (!training) "" else {
        val ms = s.queues.keys.maxOf { Training.timeLeft(s, it) }
        val done = shortTime((ms + Training.FOCUS_SPEED - 1) / Training.FOCUS_SPEED)
        if (first == null) {
            if (running) "Training runs ${Training.FOCUS_SPEED} times faster now: done in $done."
            else "Training would be done in $done."
        } else if (running) " Training runs ${Training.FOCUS_SPEED} times faster too." else " Training would be done in $done."
    }
    if (first == null) return train
    val ready = shortTime(Actions.timeLeft(s, first, true))
    val what = siteName(first).replaceFirstChar { it.uppercase() }
    val others = if (s.sites.size > 1) " ${s.sites.size - 1} more under way." else ""
    return (if (running) "Builders work ${Village.FOCUS_BUILD_SPEED} times faster now. $what is ready in $ready." else "$what would be ready in $ready.") + others + train
}
