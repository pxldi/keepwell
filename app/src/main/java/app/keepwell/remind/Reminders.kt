package app.keepwell.remind

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import app.keepwell.MainActivity
import app.keepwell.R
import app.keepwell.core.Habit
import app.keepwell.core.Nudges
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
    private const val NUDGE_CHANNEL = "nudges"
    private const val NUDGE_NOTE = 0x6e756467
    private const val EXTRA_ID = "habit"

    /** Brings the alarms in line with [new]: alarms for habits gone or without a time are cancelled. */
    fun sync(context: Context, old: List<Habit>, new: List<Habit>) {
        val timed = new.filter { it.remindAt != null }
        val keep = timed.map { it.id }.toSet()
        old.filter { it.id !in keep }.forEach { cancel(context, it.id) }
        timed.forEach { schedule(context, it, ZonedDateTime.now()) }
        // The noon nudge needs a habit to nudge about; it is set again with the first one.
        if (new.isEmpty()) context.getSystemService(AlarmManager::class.java).cancel(noonIntent(context))
        else scheduleNoon(context, ZonedDateTime.now())
    }

    /** One alarm at noon. It reads the save when it fires and stays quiet once the day is kept. */
    internal fun scheduleNoon(context: Context, after: ZonedDateTime) {
        val at = Rules.nextReminder(Nudges.NOON, after).toInstant().toEpochMilli()
        val alarms = context.getSystemService(AlarmManager::class.java)
        if (alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, noonIntent(context))
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, noonIntent(context))
    }

    /** Raiders at the fog edge. A channel of its own, so the owner can silence nudges and keep reminders. */
    internal fun notifyRaiders(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(NUDGE_CHANNEL, "Nudges", NotificationManager.IMPORTANCE_LOW).apply {
                description = "At noon, on days nothing is done yet"
            },
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val note = Notification.Builder(context, NUDGE_CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle("Raiders gather at the fog edge")
            .setContentText("Nothing is lost. Drive them off for a little iron, or let them leave at midnight.")
            .setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        nm.notify(NUDGE_NOTE, note)
    }

    private fun noonIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, NudgeReceiver::class.java).setData(Uri.parse("keepwell://nudge/noon")),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** After a reboot or a clock change every alarm is set again from the save. */
    fun resyncFromSave(context: Context) {
        val state = StateStore(context.filesDir).load() ?: return
        sync(context, emptyList(), state.habits)
    }

    /** The owner kept the habit in the app, so a reminder still showing for it goes. */
    fun dismiss(context: Context, habitId: String) {
        context.getSystemService(NotificationManager::class.java).cancel(noteId(habitId))
    }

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
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Habit reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "At the time you set, for habits not kept yet that day"
            },
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val note = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(habit.name)
            .setContentText(text(habit))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
        // A habit with a window is kept in the app, where the window is checked; any other can be kept from here.
        if (habit.window == null) {
            val kept = PendingIntent.getBroadcast(
                context, 0,
                Intent(context, KeptReceiver::class.java).setData(Uri.parse("keepwell://kept/${Uri.encode(habit.id)}")).putExtra(EXTRA_ID, habit.id),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            note.addAction(Notification.Action.Builder(Icon.createWithResource(context, R.drawable.ic_notify), "Kept", kept).build())
        }
        nm.notify(noteId(habit.id), note.build())
    }

    private fun text(habit: Habit): String {
        val w = habit.window
        if (w != null) return "Open until %02d:%02d. The trader's cart is by the Hearth.".format(w.closes.hour, w.closes.minute)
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

/** Alarms do not survive a reboot, and a clock or zone change moves what "08:00" means. */
class ReminderResyncReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { Reminders.resyncFromSave(context) } finally { pending.finish() }
        }
    }
}

/** Noon came. Reads the save and speaks only if there are habits and nothing was done today. */
class NudgeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val s = StateStore(context.filesDir).load() ?: return@launch
                if (s.habits.isNotEmpty() && LocalDate.now() !in s.activeDays && !KeptInbox.has(context, LocalDate.now())) Reminders.notifyRaiders(context)
                if (s.habits.isNotEmpty()) Reminders.scheduleNoon(context, ZonedDateTime.now().plusMinutes(1))
            } finally {
                pending.finish()
            }
        }
    }
}
