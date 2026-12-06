package app.keepwell.remind

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import java.time.LocalDate
import java.time.LocalTime

/**
 * Habits kept from a reminder's "Kept" button, waiting for the game to take them in. The receiver
 * only writes here, so it never races the open app over the save; the app takes them in when it
 * loads, comes back to the front, or hears a new one arrive.
 */
object KeptInbox {
    private const val PREFS = "kept_inbox"

    data class Entry(val habitId: String, val day: LocalDate, val at: LocalTime, val millis: Long)

    private fun prefs(context: Context): SharedPreferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // One key per habit and day, so a second tap on the same reminder changes nothing.
    fun add(context: Context, e: Entry) {
        prefs(context).edit().putString("${e.habitId}\n${e.day}", "${e.at}\n${e.millis}").commit()
    }

    /** True when something kept on [day] still waits, so the noon nudge stays quiet. */
    fun has(context: Context, day: LocalDate): Boolean = prefs(context).all.keys.any { it.endsWith("\n$day") }

    /** The habits kept on [day] that still wait, without taking them out. */
    fun waiting(context: Context, day: LocalDate): Set<String> =
        prefs(context).all.keys.filter { it.endsWith("\n$day") }.map { it.substringBefore("\n") }.toSet()

    /** Every waiting entry, oldest first, and the inbox emptied. */
    fun drain(context: Context): List<Entry> {
        val p = prefs(context)
        val all = p.all
        if (all.isEmpty()) return emptyList()
        p.edit().clear().commit()
        return all.mapNotNull { (k, v) ->
            val key = k.split("\n")
            val value = (v as? String)?.split("\n") ?: return@mapNotNull null
            runCatching { Entry(key[0], LocalDate.parse(key[1]), LocalTime.parse(value[0]), value[1].toLong()) }.getOrNull()
        }.sortedBy { it.millis }
    }

    /** Calls [onAdd] on the main thread whenever an entry arrives. Keep the result to stop listening. */
    fun listen(context: Context, onAdd: () -> Unit): SharedPreferences.OnSharedPreferenceChangeListener {
        val l = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key != null) onAdd() }
        prefs(context).registerOnSharedPreferenceChangeListener(l)
        return l
    }

    fun stop(context: Context, l: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs(context).unregisterOnSharedPreferenceChangeListener(l)
}

/** The "Kept" button on a reminder: the habit goes into the inbox and the reminder goes away. */
class KeptReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = Reminders.habitIdOf(intent) ?: return
        KeptInbox.add(context, KeptInbox.Entry(id, LocalDate.now(), LocalTime.now(), System.currentTimeMillis()))
        Reminders.dismiss(context, id)
    }
}
