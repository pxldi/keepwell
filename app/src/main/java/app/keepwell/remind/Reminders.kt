package app.keepwell.remind

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import app.keepwell.MainActivity
import app.keepwell.R
import app.keepwell.core.DayCall
import app.keepwell.core.GameState
import app.keepwell.core.Habit
import app.keepwell.core.Rules
import app.keepwell.data.StateStore
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * One alarm per habit with a reminder time, always for its next occurrence. The alarm checks the
 * saved game when it fires and stays quiet if the habit is already kept, then sets the next one.
 */
object Reminders {
    private const val CHANNEL = "reminders"
    private const val CALL_ID = 7301
    internal const val QUIT_TITLE = "Keepwell"
    internal const val QUIT_TEXT = "Time for the evening check."
    private const val EXTRA_ID = "habit"

    /** Brings the alarms in line with [new]: alarms for habits gone or without a time are cancelled. */
    fun sync(context: Context, old: List<Habit>, new: List<Habit>) {
        val timed = new.filter { it.remindAt != null }
        val keep = timed.map { it.id }.toSet()
        old.filter { it.id !in keep }.forEach { cancel(context, it.id) }
        timed.forEach { schedule(context, it, ZonedDateTime.now()) }
        retireNoon(context)
    }

    /**
     * Earlier versions set a noon alarm for raiders at the fog edge and kept a "Nudges" channel for
     * it. Both go, so an updated install neither fires the old alarm nor lists the old setting.
     */
    private fun retireNoon(context: Context) {
        val old = Intent().setComponent(ComponentName(context, "app.keepwell.remind.NudgeReceiver")).setData(Uri.parse("keepwell://nudge/noon"))
        PendingIntent.getBroadcast(context, 0, old, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE)?.let {
            context.getSystemService(AlarmManager::class.java).cancel(it)
            it.cancel()
        }
        context.getSystemService(NotificationManager::class.java).deleteNotificationChannel("nudges")
    }

    /** After a reboot or a clock change every alarm is set again from the save. */
    fun resyncFromSave(context: Context) {
        val state = StateStore(context.filesDir).load() ?: return
        sync(context, emptyList(), state.habits)
        syncCall(context, state)
    }

    /** The owner kept the habit in the app, so a reminder still showing for it goes. */
    fun dismiss(context: Context, habitId: String) {
        context.getSystemService(NotificationManager::class.java).cancel(noteId(habitId))
    }

    /** Sets the alarm of the one daily reminder ([DayCall]) to its next time, or takes it away. */
    fun syncCall(context: Context, state: GameState, after: ZonedDateTime = ZonedDateTime.now()) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            context, 0, Intent(context, CallReceiver::class.java).setData(Uri.parse("keepwell://call")),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val time = state.rhythm.call
        if (time == null) { alarms.cancel(pi); return }
        val at = Rules.nextReminder(time, after).toInstant().toEpochMilli()
        if (alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    /**
     * The saved village with the habits kept from outside today and not taken in yet counted as kept.
     * [kept] was kept just now: an app still running may have taken it in and not saved it yet.
     */
    fun current(context: Context, day: LocalDate = LocalDate.now(), kept: String? = null): GameState? {
        val s = StateStore(context.filesDir).load() ?: return null
        val waiting = KeptInbox.waiting(context, day) + setOfNotNull(kept)
        return if (waiting.isEmpty()) s else s.copy(habits = s.habits.map { if (it.id in waiting) it.copy(doneOn = it.doneOn + day) else it })
    }

    /** Shows the daily reminder, or takes it away when there is nothing left to say. */
    internal fun showCall(context: Context, state: GameState? = current(context)) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val call = state?.let { DayCall.of(it, LocalDate.now(), LocalTime.now()) }
        if (call == null) { nm.cancel(CALL_ID); return }
        channel(nm)
        val note = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(call.title)
            .setContentText(call.text)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(open(context))
        for (h in call.keep) {
            note.addAction(Notification.Action.Builder(Icon.createWithResource(context, R.drawable.ic_notify), "Kept ${h.name.trim()}", keptIntent(context, h.id)).build())
        }
        nm.notify(CALL_ID, note.build())
    }

    /** A habit was kept from outside the app, so a daily reminder on screen says what is left now. */
    internal fun refreshCall(context: Context, state: GameState?) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.activeNotifications.any { it.id == CALL_ID }) showCall(context, state)
    }

    fun dismissCall(context: Context) = context.getSystemService(NotificationManager::class.java).cancel(CALL_ID)

    private fun open(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE,
    )

    /** Keeps [habitId] today without opening the app ([KeptReceiver]). */
    fun keptIntent(context: Context, habitId: String): PendingIntent = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, KeptReceiver::class.java).setData(Uri.parse("keepwell://kept/${Uri.encode(habitId)}")).putExtra(EXTRA_ID, habitId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun channel(nm: NotificationManager) = nm.createNotificationChannel(
        NotificationChannel(CHANNEL, "Habit reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "At the times you set, while a habit is still open that day"
        },
    )

    internal fun schedule(context: Context, habit: Habit, after: ZonedDateTime) {
        val at = Rules.nextReminder(habit.remindAt ?: return, after).toInstant().toEpochMilli()
        val alarms = context.getSystemService(AlarmManager::class.java)
        val pi = alarmIntent(context, habit.id)
        if (alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    private fun cancel(context: Context, habitId: String) {
        context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context, habitId))
    }

    internal fun notify(context: Context, habit: Habit) {
        val nm = context.getSystemService(NotificationManager::class.java)
        channel(nm)
        val note = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(title(habit))
            .setContentText(text(habit))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open(context))
        // A habit with a window is kept in the app, where the window is checked; any other can be kept
        // from here. A quit habit is confirmed in the app, in the evening.
        if (habit.window == null && !habit.quit) {
            note.addAction(Notification.Action.Builder(Icon.createWithResource(context, R.drawable.ic_notify), "Kept", keptIntent(context, habit.id)).build())
        }
        nm.notify(noteId(habit.id), note.build())
    }

    /**
     * The reminder's title. A quit habit's name never shows: a notification can be read on the
     * lock screen and over the owner's shoulder.
     */
    internal fun title(habit: Habit): String = if (habit.quit) QUIT_TITLE else habit.name

    internal fun text(habit: Habit): String {
        if (habit.quit) return QUIT_TEXT
        val w = habit.window
        if (w != null) return "Open until %02d:%02d. The trader is by the Hearth.".format(w.closes.hour, w.closes.minute)
        return "Still open today."
    }

    internal fun habitIdOf(intent: Intent): String? = intent.getStringExtra(EXTRA_ID)

    // The habit id in the data URI keeps each habit's PendingIntent apart; extras alone would not.
    private fun alarmIntent(context: Context, habitId: String): PendingIntent = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, ReminderReceiver::class.java).setData(Uri.parse("keepwell://reminder/${Uri.encode(habitId)}")).putExtra(EXTRA_ID, habitId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun noteId(habitId: String) = habitId.hashCode()
}

/** A habit's reminder time came. Reads the save, speaks if the habit is still due, sets tomorrow's. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = Reminders.habitIdOf(intent) ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val habit = StateStore(context.filesDir).load()?.habits?.firstOrNull { it.id == id } ?: return@launch
                if (Rules.shouldRemind(habit, LocalDate.now(), LocalTime.now())) Reminders.notify(context, habit)
                // A minute on, so an alarm delivered a moment early does not set itself for today again.
                Reminders.schedule(context, habit, ZonedDateTime.now().plusMinutes(1))
            } finally {
                pending.finish()
            }
        }
    }
}

/** The time of the one daily reminder came: it speaks if there is something to say, and sets tomorrow's. */
class CallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Reminders.showCall(context)
                StateStore(context.filesDir).load()?.let { Reminders.syncCall(context, it, ZonedDateTime.now().plusMinutes(1)) }
            } finally {
                pending.finish()
            }
        }
    }
}

/** Alarms do not survive a reboot, and a clock or zone change moves what "08:00" means. */
class ReminderResyncReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { Reminders.resyncFromSave(context) } finally { pending.finish() }
        }
    }
}
