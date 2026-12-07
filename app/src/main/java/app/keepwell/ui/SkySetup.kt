package app.keepwell.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.keepwell.core.LocalSky
import app.keepwell.core.Town
import app.keepwell.ui.kit.BoxShadow
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.FramedPanel
import app.keepwell.ui.kit.GhostButton
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwRadius
import app.keepwell.ui.kit.KwToggle
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.kwFrame
import app.keepwell.ui.kit.rowCard
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * The owner's local sky for the screens: whether it is on, and the ways to turn it on.
 * [app.keepwell.sky.SkyModel] is the real one; tests pass a fake.
 */
interface SkyUi {
    /** Null while it is off. */
    val sky: LocalSky?

    /** The town the owner typed, or null when the phone's own location was used. */
    val place: String?

    /** True when the owner already allowed the rough location. */
    fun allowed(): Boolean

    /** Reads the phone's rough location and turns the sky on; false when no location came. */
    suspend fun locate(): Boolean

    /** Towns of that name, or null when Open-Meteo could not be reached. */
    suspend fun search(name: String): List<Town>?

    fun use(town: Town)

    /** Turns the sky off and forgets the position and the weather. */
    fun turnOff()
}

/** Where the opt-in stands. */
sealed interface SkyStage {
    data object Ask : SkyStage
    data object Locating : SkyStage

    /** A town to type instead: the permission was refused, or [unread] when the phone gave no location. */
    data class Typing(val unread: Boolean, val found: Found = Found.Idle) : SkyStage
}

/** What the town search turned up. */
sealed interface Found {
    data object Idle : Found
    data object Busy : Found
    data object Offline : Found
    data class Towns(val towns: List<Town>) : Found
}

/** The opt-in's words and buttons for [stage], without the permission or the network behind them. */
@Composable
fun SkyPanel(
    stage: SkyStage,
    onYes: () -> Unit,
    onNo: () -> Unit,
    modifier: Modifier = Modifier,
    kicker: String? = null,
    query: String = "",
    onQuery: (String) -> Unit = {},
    onFind: () -> Unit = {},
    onPick: (Town) -> Unit = {},
) {
    Column(modifier) {
        if (kicker != null) BasicText(kicker, style = Kw.type.label.copy(color = KwColors.Label))
        val title = when (stage) {
            SkyStage.Ask -> "Use the sky where you are?"
            SkyStage.Locating -> "Finding where you are"
            is SkyStage.Typing -> "Type a town instead"
        }
        BasicText(title, Modifier.padding(top = 2.dp), style = Kw.type.sheetTitle.copy(color = KwColors.Ink))
        when (stage) {
            SkyStage.Ask -> {
                Body("The village then follows your sunrise and sunset, your rain and your snow.")
                Body(
                    "For that, Keepwell reads your rough location (about 10 km) and sends it to open-meteo.com, " +
                        "a free weather service with no account, while the app is open. Nothing else leaves the phone.",
                )
                Body("You can change this in Settings.", faint = true)
                Buttons("Not now", onNo, "Yes", onYes)
            }
            SkyStage.Locating -> {
                Body("This can take a few seconds.")
                Buttons("Not now", onNo)
            }
            is SkyStage.Typing -> {
                Body((if (stage.unread) "The phone gave no location. " else "") + "Type the nearest town. Its name goes to open-meteo.com to find it.")
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    TownField(query, onQuery, onFind, Modifier.weight(1f))
                    KwButton("Find", onFind, Modifier.padding(start = 8.dp), tone = ButtonTone.Ember, size = ButtonSize.Small, enabled = query.isNotBlank(), reason = "Type a town first")
                }
                when (val f = stage.found) {
                    Found.Idle -> {}
                    Found.Busy -> Body("Looking for it.", faint = true)
                    Found.Offline -> Body("No connection. Try again later.", faint = true)
                    is Found.Towns -> if (f.towns.isEmpty()) Body("No town of that name.", faint = true) else {
                        Spacer(Modifier.height(6.dp))
                        for (t in f.towns) {
                            TapRow({ onPick(t) }, Modifier.padding(top = 6.dp), clickLabel = "Use ${t.name}", vertical = 6.dp) {
                                RowText(t.name, t.area.ifEmpty { null }, Modifier.weight(1f))
                            }
                        }
                    }
                }
                Buttons("Keep it off", onNo)
            }
        }
    }
}

@Composable
private fun Body(text: String, faint: Boolean = false) {
    BasicText(text, Modifier.padding(top = 6.dp), style = (if (faint) Kw.type.bodySmall else Kw.type.body).copy(color = if (faint) KwColors.InkFaint else KwColors.InkSoft))
}

@Composable
private fun Buttons(quiet: String, onQuiet: () -> Unit, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        GhostButton(quiet, onQuiet, Modifier.offset(x = (-8).dp), color = KwColors.InkMuted)
        Spacer(Modifier.weight(1f))
        if (action != null) KwButton(action, onAction, tone = ButtonTone.Ember, size = ButtonSize.Small)
    }
}

@Composable
private fun TownField(value: String, onChange: (String) -> Unit, onDone: () -> Unit, modifier: Modifier) {
    val style = Kw.type.titleSmall.copy(color = KwColors.Ink)
    BasicTextField(
        value, onChange,
        modifier.semantics { contentDescription = "Town" },
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(KwColors.Crimson),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { if (value.isNotBlank()) onDone() }),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().height(40.dp)
                    .kwFrame(
                        Corners(KwRadius.Field), KwBrush.vertical(Color(0xD9FFFCF2), Color(0xD9FFFCF2)),
                        rings = listOf(Ring(1.dp, Color(0x4D7A5320))),
                        shadows = listOf(BoxShadow(y = 2.dp, blur = 3.dp, color = Color(0x407A5320), inset = true)),
                    )
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) BasicText("Town", style = style.copy(color = KwColors.InkFaint.copy(alpha = 0.6f)))
                inner()
            }
        },
    )
}

/**
 * The opt-in with its workings: "Yes" asks Android for the rough location and reads it; a refusal
 * or no location leads to typing a town. [onDone] says whether the sky is on at the end.
 */
@Composable
fun SkySetup(sky: SkyUi, onDone: (Boolean) -> Unit, modifier: Modifier = Modifier, kicker: String? = null) {
    var stage by remember { mutableStateOf<SkyStage>(SkyStage.Ask) }
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var job by remember { mutableStateOf<Job?>(null) }
    fun locate() {
        stage = SkyStage.Locating
        job = scope.launch { if (sky.locate()) onDone(true) else stage = SkyStage.Typing(unread = true) }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) locate() else stage = SkyStage.Typing(unread = false)
    }
    fun find() {
        val typing = stage as? SkyStage.Typing ?: return
        if (query.isBlank()) return
        stage = typing.copy(found = Found.Busy)
        job?.cancel()
        job = scope.launch {
            val towns = sky.search(query)
            (stage as? SkyStage.Typing)?.let { stage = it.copy(found = if (towns == null) Found.Offline else Found.Towns(towns)) }
        }
    }
    SkyPanel(
        stage,
        onYes = { if (sky.allowed()) locate() else ask.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
        onNo = { job?.cancel(); onDone(false) },
        modifier = modifier,
        kicker = kicker,
        query = query,
        onQuery = { query = it },
        onFind = ::find,
        onPick = { sky.use(it); onDone(true) },
    )
}

/**
 * The tour's step for the local sky: the opt-in on parchment over the dimmed village. It answers
 * "Yes" or "Not now" and then moves the tour on. A sky already on, as after a replayed tour, skips it.
 */
@Composable
fun SkyStep(sky: SkyUi?, kicker: String, onDone: () -> Unit) {
    // Read once: the sky turning on inside the step must not count as "already on" and move the tour twice.
    val skip = remember { sky == null || sky.sky != null }
    var done by remember { mutableStateOf(false) }
    val finish = { if (!done) { done = true; onDone() } }
    if (skip || sky == null) {
        LaunchedEffect(Unit) { finish() }
        return
    }
    LightStatusIcons()
    Box(
        Modifier.fillMaxSize()
            .background(Brush.radialGradient(0f to Color(0x33281C14), 0.7f to Color(0xB31A141C), 1f to Color(0xE0141016)))
            // The village under the step takes no taps.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
        ) {
            FramedPanel(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                SkySetup(sky, { finish() }, kicker = kicker)
            }
        }
    }
}

/** The settings row for the local sky: a switch, and the opt-in in a dialog when it is turned on. */
@Composable
fun SkySetting(sky: SkyUi) {
    var asking by remember { mutableStateOf(false) }
    val on = sky.sky
    Row(Modifier.fillMaxWidth().rowCard().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f)) {
            BasicText("Local sky", style = Kw.type.title.copy(color = KwColors.Ink))
            BasicText(skyDetail(on, sky.place), style = Kw.type.body.copy(color = KwColors.InkSoft))
        }
        KwToggle(on != null, { want -> if (want) asking = true else sky.turnOff() }, Modifier.semantics { role = Role.Switch; contentDescription = "Local sky" })
    }
    if (asking) {
        Dialog(onDismissRequest = { asking = false }) {
            // Scrolls, so a list of towns over the keyboard still reaches "Keep it off".
            Column(Modifier.imePadding().verticalScroll(rememberScrollState())) {
                FramedPanel(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                    SkySetup(sky, { asking = false })
                }
            }
        }
    }
}

/** What the settings row says under "Local sky". */
fun skyDetail(sky: LocalSky?, place: String?): String = when {
    sky == null -> "Daylight and weather where you are"
    else -> "Weather near ${place ?: "${sky.lat}, ${sky.lon}"}, from open-meteo.com"
}
