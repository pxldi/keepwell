package app.keepwell.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.keepwell.core.LockPlan
import app.keepwell.core.LockSettings
import app.keepwell.core.LockableApp
import app.keepwell.core.ScreenLock
import app.keepwell.ui.kit.BoxShadow
import app.keepwell.ui.kit.ButtonSize
import app.keepwell.ui.kit.ButtonTone
import app.keepwell.ui.kit.Chevron
import app.keepwell.ui.kit.Corners
import app.keepwell.ui.kit.Kw
import app.keepwell.ui.kit.KwBrush
import app.keepwell.ui.kit.KwButton
import app.keepwell.ui.kit.KwColors
import app.keepwell.ui.kit.KwIcon
import app.keepwell.ui.kit.KwRadius
import app.keepwell.ui.kit.KwStepper
import app.keepwell.ui.kit.KwToggle
import app.keepwell.ui.kit.Ring
import app.keepwell.ui.kit.RowText
import app.keepwell.ui.kit.SectionLabel
import app.keepwell.ui.kit.kwFrame
import app.keepwell.ui.kit.rowCard
import kotlinx.coroutines.delay
import java.time.LocalDate

/**
 * What the screen time screens read and call. The real one is
 * [app.keepwell.screen.ScreenTimeModel]; screenshot tests pass a fake with fixed apps.
 */
interface ScreenTimeUi {
    val plan: LockPlan
    /** Usage access is granted. */
    val usage: Boolean
    /** Display over other apps is granted. */
    val overlay: Boolean
    /** Minutes in locked apps today. */
    val usedMinutes: Int
    /** Minutes of focus sessions held to the end today. */
    val focusMinutes: Int
    /** The apps that can be locked, or null until [loadApps] has read them. */
    val apps: List<LockableApp>?
    fun icon(pkg: String): ImageBitmap?
    fun label(pkg: String): String
    fun refresh()
    fun change(wanted: LockSettings)
    fun loadApps()
    fun grantUsage()
    fun grantOverlay()
    /** Milliseconds left in which every change still applies at once ([ScreenLock.graceLeft]). */
    fun graceLeft(today: LocalDate): Long = 0L
}

/** True when the lock is on today but a permission it needs is missing, so it cannot lock anything. */
fun ScreenTimeUi.broken(today: LocalDate): Boolean = plan.on(today).on && (!usage || !overlay)

/**
 * The screen lock's settings, opened from the settings sheet: the switch, the minutes each kept
 * habit banks, the locked apps and the two permissions the lock needs.
 */
@Composable
fun ScreenTimeSheet(ui: ScreenTimeUi?, habits: Int, today: LocalDate, visible: Boolean, onClose: () -> Unit, onPick: () -> Unit) {
    Sheet(visible, onClose, "Screen time") {
        if (ui != null) ScreenTimeBody(ui, habits, today, onPick)
    }
}

@Composable
private fun ScreenTimeBody(ui: ScreenTimeUi, habits: Int, today: LocalDate, onPick: () -> Unit) {
    val plan = ui.plan
    val now = plan.on(today)
    val wanted = plan.wanted
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) { ui.loadApps() }
    Note(
        "Pick the apps that eat your time. They stay locked until you keep a habit. Each kept habit banks minutes " +
            "for today, and a focus session held to the end banks half its minutes. Every day starts locked.",
        Modifier.padding(top = 12.dp, start = 4.dp, end = 4.dp),
    )
    // The minutes left to take a change back; read again every 15 s while they run out.
    var tick by remember { mutableIntStateOf(0) }
    val grace = remember(tick, plan) { ui.graceLeft(today) }
    if (grace > 0) LaunchedEffect(tick) { delay(15_000); tick++ }
    // The switch turns on only once the lock can hold something, so a curious tap commits nothing.
    val ready = habits > 0 && wanted.apps.isNotEmpty() && ui.usage && ui.overlay
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth().rowCard().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            BasicText("Lock distracting apps", style = Kw.type.title.copy(color = KwColors.Ink))
            val detail = when {
                !wanted.on && habits == 0 -> "Add a habit first. Without one, nothing can be banked."
                !wanted.on && !ready -> "Choose at least one app and grant both permissions below first."
                now.on && !wanted.on -> "Turns off tomorrow. Tap to keep it on."
                wanted.on && grace > 0 -> "On. For ${minutesLeft(grace)} more, every change applies at once. After that, turning it off or unlocking an app waits until tomorrow."
                now.holds -> "On. Turning it off or unlocking an app waits until tomorrow."
                wanted.on -> "On."
                else -> "Off. Once it is on, you have ${ScreenLock.GRACE_MS / 60_000} minutes to change your mind. After that, turning it off waits until the next day."
            }
            BasicText(detail, style = Kw.type.body.copy(color = KwColors.InkSoft))
        }
        KwToggle(wanted.on, { on ->
            if (on && !ready) return@KwToggle
            if (on && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ask.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            ui.change(wanted.copy(on = on))
        }, enabled = wanted.on || ready)
    }
    if (ScreenLock.waiting(plan, today)) {
        Tomorrow(now, wanted, ui::label, Modifier.padding(top = 8.dp))
    }
    if (wanted.on && (!ui.usage || !ui.overlay)) {
        Warning("The lock cannot work until both permissions below are granted.", Modifier.padding(top = 8.dp, start = 4.dp))
    }

    // In the order of setting it up: the apps, the permissions, then the minutes.
    // Apps on their way out stay listed until tomorrow, so a tap can take the removal back.
    val listed = (now.apps + wanted.apps).sortedBy { ui.label(it).lowercase() }
    SectionLabel("Locked apps · ${wanted.apps.size}")
    for (pkg in listed) {
        val leaving = pkg !in wanted.apps
        TapRow(
            { ui.change(wanted.copy(apps = if (leaving) wanted.apps + pkg else wanted.apps - pkg)) },
            clickLabel = if (leaving) "Keep ${ui.label(pkg)} locked" else "Unlock ${ui.label(pkg)}",
            faded = leaving, vertical = 6.dp,
        ) {
            AppIcon(ui.icon(pkg), ui.label(pkg))
            RowText(ui.label(pkg), if (leaving) "Unlocks tomorrow. Tap to keep it locked." else null, Modifier.weight(1f))
            if (!leaving) BasicText("Unlock", style = Kw.type.label.copy(color = KwColors.Crimson))
        }
        Spacer(Modifier.height(6.dp))
    }
    TapRow(onPick, clickLabel = "Choose apps to lock", vertical = 6.dp) {
        Medal(KwIcon.Plus, 36.dp)
        RowText("Choose apps", "Search the apps on this phone", Modifier.weight(1f))
        Chevron()
    }

    SectionLabel("Permissions")
    Permission(
        "Usage access", "Lets Keepwell see which app is in front and for how long. Nothing leaves your phone.",
        ui.usage, ui::grantUsage,
    )
    Spacer(Modifier.height(6.dp))
    Permission("Display over other apps", "Lets the lock screen open over a locked app.", ui.overlay, ui::grantOverlay)

    SectionLabel("Each kept habit banks")
    Row(
        Modifier.fillMaxWidth().rowCard().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText("Minutes per habit", style = Kw.type.title.copy(color = KwColors.Ink))
            if (now.holds && grace == 0L) BasicText("A higher number applies tomorrow.", style = Kw.type.bodySmall.copy(color = KwColors.InkFaint))
        }
        val m = wanted.perHabit
        KwStepper(
            "$m min",
            onDecrement = { ui.change(wanted.copy(perHabit = m - ScreenLock.STEP)) },
            onIncrement = { ui.change(wanted.copy(perHabit = m + ScreenLock.STEP)) },
            canDecrement = m > ScreenLock.MIN_PER_HABIT,
            canIncrement = m < ScreenLock.MAX_PER_HABIT,
        )
    }
    Note(
        "Keepwell never locks itself, the phone app or the system settings. Taking a permission back turns the lock off, and Keepwell says so.",
        Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp, bottom = 24.dp), small = true,
    )
}

/** "1 min" or "7 min", rounded up, for the time left to take a change back. */
private fun minutesLeft(ms: Long): String = "${((ms + 59_999L) / 60_000L).coerceAtLeast(1L)} min"

/** What waits for tomorrow: the lock turning off, apps unlocking, more minutes per habit. */
@Composable
private fun Tomorrow(now: LockSettings, next: LockSettings, label: (String) -> String, modifier: Modifier = Modifier) {
    val parts = buildList {
        if (now.on && !next.on) add("the lock turns off")
        val gone = (now.apps - next.apps).map(label).sorted()
        if (gone.isNotEmpty()) add("${gone.joinToString()} ${if (gone.size == 1) "unlocks" else "unlock"}")
        if (next.perHabit > now.perHabit) add("each habit banks ${next.perHabit} min")
    }
    if (parts.isEmpty()) return
    Row(
        modifier.fillMaxWidth().rowCard(live = true).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        app.keepwell.ui.kit.KwIconImage(KwIcon.Timer, 26.dp)
        Column(Modifier.weight(1f)) {
            BasicText("Takes effect tomorrow", style = Kw.type.title.copy(color = KwColors.LiveText))
            BasicText(parts.joinToString("; ").capitalised() + ".", style = Kw.type.bodySmall.copy(color = KwColors.InkSoft))
        }
    }
}

@Composable
private fun Permission(title: String, why: String, granted: Boolean, onGrant: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().rowCard().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(title, style = Kw.type.title.copy(color = KwColors.Ink))
            BasicText(why, style = Kw.type.bodySmall.copy(color = KwColors.InkFaint))
        }
        if (granted) BasicText("Granted", style = Kw.type.label.copy(color = KwColors.InkMuted))
        else KwButton("Grant", onGrant, tone = ButtonTone.Gold, size = ButtonSize.Small)
    }
}

/** An app's own icon, or its first letter on a brass disc while the icon loads. */
@Composable
private fun AppIcon(icon: ImageBitmap?, label: String) {
    if (icon != null) {
        Image(icon, null, Modifier.size(36.dp))
        return
    }
    Box(
        Modifier.size(36.dp).kwFrame(Corners(10.dp), KwBrush.disc(KwColors.BrassHi, KwColors.Brass, KwColors.BrassLo), rings = listOf(Ring(1.dp, KwColors.BronzeMid))),
        contentAlignment = Alignment.Center,
    ) { BasicText(label.take(1).uppercase(), style = Kw.type.title.copy(color = KwColors.InkSoft)) }
}

/** Every app that can be locked, with a search field. A tap locks or unlocks one. */
@Composable
fun AppPickerSheet(ui: ScreenTimeUi?, today: LocalDate, visible: Boolean, onClose: () -> Unit) {
    // A page pushed over the screen-time sheet: the arrow leads back to it, so it has no X.
    Sheet(visible, onClose, "Choose apps", leading = { app.keepwell.ui.kit.BackButton(onClose) }, closable = false) {
        if (ui == null) return@Sheet
        LaunchedEffect(Unit) { ui.loadApps() }
        var query by remember { mutableStateOf("") }
        val wanted = ui.plan.wanted
        val locked = ui.plan.on(today).apps
        Spacer(Modifier.height(12.dp))
        SearchWell(query) { query = it }
        val apps = ui.apps
        if (apps == null) {
            Note("Reading the apps on this phone…", Modifier.padding(16.dp).fillMaxWidth(), small = true)
            return@Sheet
        }
        val shown = apps.filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
        Spacer(Modifier.height(8.dp))
        for (a in shown) {
            val on = a.pkg in wanted.apps
            TapRow(
                { ui.change(wanted.copy(apps = if (on) wanted.apps - a.pkg else wanted.apps + a.pkg)) },
                clickLabel = if (on) "Unlock ${a.label}" else "Lock ${a.label}",
                vertical = 6.dp,
            ) {
                AppIcon(ui.icon(a.pkg), a.label)
                RowText(a.label, if (!on && a.pkg in locked) "Unlocks tomorrow" else null, Modifier.weight(1f))
                KwToggle(on, { ui.change(wanted.copy(apps = if (it) wanted.apps + a.pkg else wanted.apps - a.pkg)) })
            }
            Spacer(Modifier.height(6.dp))
        }
        if (shown.isEmpty()) Note("No app matches “${query.trim()}”.", Modifier.padding(16.dp).fillMaxWidth(), small = true)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SearchWell(value: String, onChange: (String) -> Unit) {
    val style = Kw.type.titleSmall.copy(fontWeight = FontWeight.Bold, color = KwColors.Ink)
    BasicTextField(
        value, onChange,
        Modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(KwColors.Crimson),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().height(42.dp)
                    .kwFrame(
                        Corners(KwRadius.Field), KwBrush.vertical(Color(0xD9FFFCF2), Color(0xD9FFFCF2)),
                        rings = listOf(Ring(1.dp, Color(0x4D7A5320))),
                        shadows = listOf(BoxShadow(y = 2.dp, blur = 3.dp, color = Color(0x407A5320), inset = true)),
                    )
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) BasicText("Search apps", style = style.copy(color = KwColors.InkFaint.copy(alpha = 0.6f), fontWeight = FontWeight.Medium))
                inner()
            }
        },
    )
}

/**
 * The lock in the habits list: today's minutes in locked apps against the bank, or, when a
 * permission was taken back, a plain line that the lock is off and a button to grant it again.
 */
@Composable
fun ScreenTimeLine(ui: ScreenTimeUi, bankMinutes: Int, today: LocalDate, modifier: Modifier = Modifier) {
    val now = ui.plan.on(today)
    if (!now.on) return
    if (ui.broken(today)) {
        val missing = if (!ui.usage) "usage access" else "display over other apps"
        Row(
            modifier.fillMaxWidth().rowCard(live = true).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Medal(KwIcon.Lock, 36.dp)
            Column(Modifier.weight(1f)) {
                BasicText("Screen lock is off", style = Kw.type.title.copy(color = KwColors.LiveText))
                BasicText("Keepwell has no $missing, so locked apps stay open.", style = Kw.type.bodySmall.copy(color = KwColors.InkSoft))
            }
            KwButton("Grant", { if (!ui.usage) ui.grantUsage() else ui.grantOverlay() }, tone = ButtonTone.Gold, size = ButtonSize.Small)
        }
        return
    }
    val left = (bankMinutes - ui.usedMinutes).coerceAtLeast(0)
    Row(
        modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        app.keepwell.ui.kit.KwIconImage(KwIcon.Lock, 26.dp)
        Column(Modifier.weight(1f)) {
            BasicText("Scrolling: ${ui.usedMinutes} of $bankMinutes min banked", style = Kw.type.titleSmall.copy(color = KwColors.InkSoft), maxLines = 1)
            BasicText(
                if (left == 0) "Locked apps stay shut until you keep a habit." else "$left min left in locked apps today.",
                style = Kw.type.bodySmall.copy(color = if (left == 0) KwColors.Crimson else KwColors.InkFaint),
            )
        }
    }
}
