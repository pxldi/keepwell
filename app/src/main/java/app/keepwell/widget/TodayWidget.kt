package app.keepwell.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import app.keepwell.MainActivity
import app.keepwell.R
import app.keepwell.core.GameState
import app.keepwell.core.Habit
import app.keepwell.core.HabitDay
import app.keepwell.core.Homes
import app.keepwell.core.Rules
import app.keepwell.remind.Reminders
import app.keepwell.ui.picture
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** What the widget shows: a title, the habits in order with whether each is kept, and whether a gift waits. */
data class WidgetFace(val title: String, val habits: List<Pair<Habit, HabitDay>>, val gift: Boolean)

/**
 * Today's habits on the phone's home screen. A tap on an open one keeps it: it goes into the inbox
 * the reminders use ([app.keepwell.remind.KeptInbox]), and the village takes it in when it next
 * opens. A habit with a time window opens the app, where the window is checked. Quit habits are
 * left out, since others can see the phone's home screen.
 */
class TodayWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { draw(context, Reminders.current(context) ?: GameState()) } finally { pending.finish() }
        }
    }

    companion object {
        /** The most habits that fit side by side. */
        const val MOST = 4

        fun face(s: GameState, day: LocalDate, at: LocalTime): WidgetFace {
            val shown = Rules.forToday(s.habits, day).filter { !it.quit }
            val kept = shown.count { day in it.doneOn }
            // The owner's order, so nothing moves under a tap. A list too long to fit puts the open ones
            // first and hides none that is left to do.
            val order = shown.map { it to Homes.day(it, day, at) }
                .let { l -> if (l.size > MOST) l.sortedBy { (_, d) -> if (d == HabitDay.Kept) 1 else 0 } else l }
            val title = when {
                shown.isEmpty() -> "Today"
                kept == shown.size -> "Every habit kept"
                else -> "Today · $kept of ${shown.size}"
            }
            return WidgetFace(title, order.take(MOST), s.gifts.waiting > 0)
        }

        /** Draws [s] on every widget on the home screen, if there is one. */
        fun draw(context: Context, s: GameState) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val me = ComponentName(context, TodayWidget::class.java)
            if (manager.getAppWidgetIds(me).isEmpty()) return
            manager.updateAppWidget(me, views(context, face(s, LocalDate.now(), LocalTime.now())))
        }

        private fun views(context: Context, f: WidgetFace): RemoteViews {
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE,
            )
            val v = RemoteViews(context.packageName, R.layout.widget_today)
            v.setTextViewText(R.id.widget_title, if (f.habits.isEmpty()) "Tap to pick a habit" else f.title)
            v.setViewVisibility(R.id.widget_gift, if (f.gift) View.VISIBLE else View.GONE)
            v.setOnClickPendingIntent(android.R.id.background, open)
            v.removeAllViews(R.id.widget_habits)
            for ((h, day) in f.habits) {
                val kept = day == HabitDay.Kept
                val t = RemoteViews(context.packageName, R.layout.widget_token)
                t.setImageViewResource(R.id.token_disc, h.picture.res)
                t.setInt(R.id.token_disc, "setBackgroundResource", if (kept) R.drawable.widget_disc_kept else R.drawable.widget_disc)
                t.setViewVisibility(R.id.token_check, if (kept) View.VISIBLE else View.GONE)
                t.setTextViewText(R.id.token_name, h.name.trim())
                t.setContentDescription(R.id.token, if (kept) "${h.name.trim()}, kept" else "Keep ${h.name.trim()}")
                t.setOnClickPendingIntent(R.id.token, if (!kept && h.window == null) Reminders.keptIntent(context, h.id) else open)
                v.addView(R.id.widget_habits, t)
            }
            return v
        }
    }
}
