package app.keepwell.screen

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import android.provider.Settings
import android.telecom.TelecomManager
import app.keepwell.core.GameState
import app.keepwell.core.LockPlan
import app.keepwell.core.LockSettings
import app.keepwell.core.LockableApp
import app.keepwell.core.ScreenLock
import app.keepwell.core.Snapshot
import app.keepwell.core.Tally
import app.keepwell.core.UsageEvent
import app.keepwell.remind.KeptInbox
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.ZoneId

/**
 * The screen lock outside the game. Its settings and the day's habits live in their own
 * preferences file, as the sound settings do, so the lock service reads them without the save.
 * The app writes the habits down after every change ([publish]); the service only reads.
 */
object ScreenTime {
    private const val PREFS = "screen_lock"

    /** How far before midnight the usage events are read, to find an app already in front at midnight. */
    const val LOOKBACK_MS = 6 * 3_600_000L

    private val json = Json { ignoreUnknownKeys = true }

    private fun prefs(context: Context): SharedPreferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** The plan for today, with a change that waited for today taken in and written back. */
    fun plan(context: Context, today: LocalDate = LocalDate.now()): LockPlan {
        val text = prefs(context).getString("plan", null) ?: return LockPlan()
        val plan = runCatching { json.decodeFromString(LockPlan.serializer(), text) }.getOrDefault(LockPlan())
        val settled = plan.settled(today)
        if (settled != plan) save(context, settled)
        return settled
    }

    fun save(context: Context, plan: LockPlan) {
        prefs(context).edit().putString("plan", json.encodeToString(LockPlan.serializer(), plan)).apply()
    }

    /** Writes down the day's habits for the lock. Called after every change to the game. */
    fun publish(context: Context, state: GameState, today: LocalDate) {
        val snap = Snapshot.of(state.habits, today)
        val habits = snap.habits.joinToString("\n") { "${it.id}\t${it.name.replace('\t', ' ').replace('\n', ' ')}\t${if (it.open) 1 else 0}" }
        val kept = snap.kept.joinToString("\n")
        val p = prefs(context)
        if (p.getString("day", null) == today.toString() && p.getString("habits", null) == habits && p.getString("kept", null) == kept) return
        p.edit().putString("day", today.toString()).putString("habits", habits).putString("kept", kept).apply()
    }

    fun snapshot(context: Context): Snapshot {
        val p = prefs(context)
        val day = p.getString("day", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val kept = p.getString("kept", "")!!.split("\n").filter { it.isNotEmpty() }.toSet()
        val habits = p.getString("habits", "")!!.split("\n").mapNotNull { line ->
            val f = line.split("\t")
            if (f.size < 3) null else Snapshot.Entry(f[0], f[1], f[2] == "1")
        }
        return Snapshot(day, kept, habits)
    }

    /** A focus session held to the end on [day]: half its minutes go into that day's bank. */
    fun addFocus(context: Context, day: LocalDate, minutes: Int) {
        val p = prefs(context)
        val before = if (p.getString("focusDay", null) == day.toString()) p.getInt("focusMinutes", 0) else 0
        p.edit().putString("focusDay", day.toString()).putInt("focusMinutes", before + minutes).apply()
    }

    fun focusMinutes(context: Context, today: LocalDate): Int {
        val p = prefs(context)
        return if (p.getString("focusDay", null) == today.toString()) p.getInt("focusMinutes", 0) else 0
    }

    /** Today's bank as the lock counts it: kept habits, reminders kept outside the app and focus. */
    data class Bank(val minutes: Int, val kept: Int, val open: List<String>, val perHabit: Int)

    fun bank(context: Context, settings: LockSettings, today: LocalDate): Bank {
        val (kept, open) = snapshot(context).on(today, KeptInbox.waiting(context, today))
        return Bank(ScreenLock.bank(kept, settings.perHabit, focusMinutes(context, today)), kept, open, settings.perHabit)
    }

    // Permissions.

    /** Usage access: which app is in front, and for how long. */
    fun usage(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        val mode = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return if (mode == AppOpsManager.MODE_DEFAULT) context.checkSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED
        else mode == AppOpsManager.MODE_ALLOWED
    }

    /** Display over other apps, which lets the lock screen open from the background. */
    fun overlay(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun grantUsage(context: Context) = open(context, Settings.ACTION_USAGE_ACCESS_SETTINGS)

    fun grantOverlay(context: Context) = open(context, Settings.ACTION_MANAGE_OVERLAY_PERMISSION)

    // Some versions take the app's own page and some only the list, so the list is the fallback.
    private fun open(context: Context, action: String) {
        val own = Intent(action, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(own)
        } catch (_: ActivityNotFoundException) {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    // The lock service.

    /** True when the lock is on for today and can work. */
    fun armed(context: Context, today: LocalDate = LocalDate.now()): Boolean {
        val s = plan(context, today).on(today)
        return s.on && s.apps.isNotEmpty() && usage(context) && overlay(context)
    }

    /** Starts the lock service when the lock can work and stops it when it cannot. */
    fun ensure(context: Context) {
        val intent = Intent(context, LockService::class.java)
        if (armed(context)) runCatching { context.startForegroundService(intent) }
        else context.stopService(intent)
    }

    // Apps.

    /**
     * Apps that are never locked: Keepwell, the phone, the system settings (where the permissions
     * are taken back) and the home screen, which the lock screen sends the owner to.
     */
    fun neverLock(context: Context): Set<String> {
        val pm = context.packageManager
        val settings = pm.resolveActivity(Intent(Settings.ACTION_SETTINGS), 0)?.activityInfo?.packageName
        val home = pm.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        val dialer = runCatching { context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }.getOrNull()
        return setOfNotNull(context.packageName, settings, home, dialer, "com.android.settings")
    }

    /** Installed apps with a launcher icon, by name, without those in [neverLock]. */
    fun lockable(context: Context): List<LockableApp> {
        val pm = context.packageManager
        val never = neverLock(context)
        val launch = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), PackageManager.ResolveInfoFlags.of(0))
        return launch.distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName !in never }
            .map { LockableApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .sortedBy { it.label.lowercase() }
    }

    /** The app's name, or its package when it is gone. */
    fun label(context: Context, pkg: String): String = runCatching {
        val pm = context.packageManager
        pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString()
    }.getOrDefault(pkg)

    // Usage.

    fun dayStart(day: LocalDate): Long = day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** Activity launches and leaves between [from] and [to], oldest first. */
    fun events(context: Context, from: Long, to: Long): List<UsageEvent> {
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptyList()
        val list = usm.queryEvents(from, to) ?: return emptyList()
        val out = ArrayList<UsageEvent>()
        val e = UsageEvents.Event()
        while (list.hasNextEvent()) {
            list.getNextEvent(e)
            val kind = when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> UsageEvent.Kind.Resumed
                UsageEvents.Event.ACTIVITY_PAUSED -> UsageEvent.Kind.Paused
                UsageEvents.Event.SCREEN_NON_INTERACTIVE, UsageEvents.Event.KEYGUARD_SHOWN, UsageEvents.Event.DEVICE_SHUTDOWN -> UsageEvent.Kind.AllClosed
                else -> null
            } ?: continue
            out += UsageEvent(e.timeStamp, e.packageName ?: "", e.className ?: "", kind)
        }
        return out
    }

    /** Today's tally of foreground time up to [now], read in one go. */
    fun tally(context: Context, today: LocalDate, now: Long): Tally {
        val start = dayStart(today)
        return Tally(start, start - LOOKBACK_MS).fold(events(context, start - LOOKBACK_MS, now))
    }

    /** Milliseconds the locked apps were in front today. */
    fun usedMs(context: Context, apps: Set<String>, now: Long = System.currentTimeMillis()): Long =
        if (apps.isEmpty() || !usage(context)) 0L else tally(context, LocalDate.now(), now).used(apps, now)
}

/** A reboot or an update stops the lock service; this starts it again. */
class LockBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        ScreenTime.ensure(context)
    }
}
