package app.keepwell.screen

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import app.keepwell.MainActivity
import app.keepwell.R
import app.keepwell.core.ScreenLock
import app.keepwell.core.Tally
import app.keepwell.core.UsageEvent
import java.time.LocalDate

/**
 * The hard lock. While the lock is on and the screen is on, it reads the usage events about once a
 * second. When a locked app comes to the front with nothing left in the bank, it opens
 * [LockActivity] over it. While a locked app is in front with minutes left, its notification counts
 * them down and a second one warns at the last minute.
 */
class LockService : Service() {
    private lateinit var thread: HandlerThread
    private lateinit var handler: Handler
    private var tally: Tally? = null
    private var day: LocalDate? = null
    /** Events are read again from a little before the last read, since Android records them late. */
    private var cursor = 0L
    private var lastKeys = emptySet<UsageEvent>()
    private var never = emptySet<String>()
    private var shownText: String? = null
    private var warnedBank = -1
    private var lockedAt = 0L
    private var polling = false
    private val labels = HashMap<String, String>()

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> handler.post { polling = false; handler.removeCallbacks(tick) }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> handler.post { startPolling() }
            }
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!polling) return
            try {
                check()
            } catch (e: Exception) {
                Log.e("Keepwell", "Screen lock check failed", e)
            }
            if (polling) handler.postDelayed(this, POLL_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        thread = HandlerThread("screen-lock").apply { start() }
        handler = Handler(thread.looper)
        registerReceiver(
            screen,
            IntentFilter().apply { addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_USER_PRESENT) },
            RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        channels(this)
        try {
            val first = note("Screen lock on", "Locked apps open with minutes you bank by keeping habits.")
            // Android 13 has no special-use type and takes the service without one.
            if (Build.VERSION.SDK_INT >= 34) startForeground(NOTE, first, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else startForeground(NOTE, first)
        } catch (e: Exception) {
            // A restart from the background can be refused; the app starts the lock again when it opens.
            Log.w("Keepwell", "Screen lock could not start", e)
            stopSelf()
            return START_NOT_STICKY
        }
        handler.post {
            never = ScreenTime.neverLock(this)
            if (getSystemService(PowerManager::class.java).isInteractive) startPolling()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterReceiver(screen)
        polling = false
        thread.quitSafely()
        getSystemService(NotificationManager::class.java).cancel(WARN)
        super.onDestroy()
    }

    private fun startPolling() {
        if (polling) return
        polling = true
        handler.post(tick)
    }

    private fun check() {
        val today = LocalDate.now()
        if (!ScreenTime.armed(this, today)) {
            polling = false
            stopSelf()
            return
        }
        val settings = ScreenTime.plan(this, today).on(today)
        val apps = settings.apps - never
        val now = System.currentTimeMillis()
        val t = read(today, now)
        val bank = ScreenTime.bank(this, settings, today)
        val left = ScreenLock.remaining(bank.minutes, t.used(apps, now))
        val front = t.inFront.firstOrNull { it in apps }
        if (front == null) {
            show("Screen lock on", "${minutes(left)} of ${bank.minutes} min left today")
            return
        }
        val name = labels.getOrPut(front) { ScreenTime.label(this, front) }
        if (left <= 0L) {
            show("$name is locked", "Keep a habit to bank ${settings.perHabit} min.")
            lock(front)
            return
        }
        show("$name: ${minutes(left)} min left", "Banked today: ${bank.minutes} min")
        if (left <= ScreenLock.WARN_MS && warnedBank != bank.minutes) {
            warnedBank = bank.minutes
            warn(name)
        }
    }

    /** Today's tally, carried on from the last read. A new day starts its totals at midnight. */
    private fun read(today: LocalDate, now: Long): Tally {
        val known = tally
        if (known == null) {
            val start = ScreenTime.dayStart(today)
            val events = ScreenTime.events(this, start - ScreenTime.LOOKBACK_MS, now)
            lastKeys = events.filter { it.time >= now - OVERLAP_MS }.toSet()
            day = today
            cursor = now
            return Tally(start, start - ScreenTime.LOOKBACK_MS).fold(events).also { tally = it }
        }
        var t = known
        val from = cursor - OVERLAP_MS
        val events = ScreenTime.events(this, from, now)
        val fresh = events.filter { it !in lastKeys }
        lastKeys = events.filter { it.time >= now - OVERLAP_MS }.toSet()
        cursor = now
        if (day != today) {
            val start = ScreenTime.dayStart(today)
            t = t.fold(fresh.filter { it.time < start }).nextDay(start)
            t = t.fold(fresh.filter { it.time >= start })
            day = today
        } else {
            t = t.fold(fresh)
        }
        tally = t
        return t
    }

    private fun lock(pkg: String) {
        val at = SystemClock.elapsedRealtime()
        if (at - lockedAt < RELOCK_MS) return
        lockedAt = at
        startActivity(LockActivity.intent(this, pkg))
    }

    private fun show(title: String, text: String) {
        val key = "$title\n$text"
        if (key == shownText) return
        shownText = key
        getSystemService(NotificationManager::class.java).notify(NOTE, note(title, text))
    }

    private fun note(title: String, text: String): Notification = Notification.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_notify)
        .setContentTitle(title)
        .setContentText(text)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setCategory(Notification.CATEGORY_STATUS)
        .setVisibility(Notification.VISIBILITY_PUBLIC)
        .setContentIntent(openApp(this))
        .build()

    private fun warn(name: String) {
        val note = Notification.Builder(this, CHANNEL_WARN)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle("1 minute left")
            .setContentText("$name locks in a minute. Keep a habit to bank more time.")
            .setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setTimeoutAfter(ScreenLock.WARN_MS)
            .setContentIntent(openApp(this))
            .build()
        getSystemService(NotificationManager::class.java).notify(WARN, note)
    }

    companion object {
        private const val CHANNEL = "screen-lock"
        private const val CHANNEL_WARN = "screen-lock-warn"
        private const val NOTE = 0x6c6f636b
        private const val WARN = NOTE + 1
        private const val POLL_MS = 1_000L
        private const val OVERLAP_MS = 5_000L
        /** The lock screen is not opened again sooner than this, while the first one comes up. */
        private const val RELOCK_MS = 1_500L

        /** Whole minutes left, rounded up, so the last seconds read "1 min" and not "0 min". */
        fun minutes(ms: Long): Long = (ms + 59_999L) / 60_000L

        fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
            context, 3,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )

        fun channels(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Screen lock", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Minutes left in locked apps while the lock is on"
                    setShowBadge(false)
                },
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_WARN, "Screen lock warning", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "One minute before a locked app locks"
                },
            )
        }
    }
}
