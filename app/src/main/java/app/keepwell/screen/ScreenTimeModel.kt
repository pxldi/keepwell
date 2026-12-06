package app.keepwell.screen

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.keepwell.core.LockPlan
import app.keepwell.core.LockSettings
import app.keepwell.core.LockableApp
import app.keepwell.core.ScreenLock
import app.keepwell.ui.ScreenTimeUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** The screen lock for the app's screens: the plan, the permissions and today's minutes. */
class ScreenTimeModel(private val app: Application, private val scope: CoroutineScope) : ScreenTimeUi {
    override var plan by mutableStateOf(ScreenTime.plan(app))
        private set
    override var usage by mutableStateOf(ScreenTime.usage(app))
        private set
    override var overlay by mutableStateOf(ScreenTime.overlay(app))
        private set
    override var usedMinutes by mutableIntStateOf(0)
        private set
    override var focusMinutes by mutableIntStateOf(0)
        private set
    override var apps by mutableStateOf<List<LockableApp>?>(null)
        private set
    private val icons = mutableStateMapOf<String, ImageBitmap>()

    override fun icon(pkg: String): ImageBitmap? = icons[pkg]

    /** Reads everything again: the app came to the front, perhaps back from the system settings. */
    override fun refresh() {
        val today = LocalDate.now()
        plan = ScreenTime.plan(app, today)
        usage = ScreenTime.usage(app)
        overlay = ScreenTime.overlay(app)
        focusMinutes = ScreenTime.focusMinutes(app, today)
        val locked = plan.on(today).apps
        scope.launch {
            val ms = withContext(Dispatchers.IO) { ScreenTime.usedMs(app, locked) }
            usedMinutes = (ms / 60_000L).toInt()
        }
        ScreenTime.ensure(app)
    }

    override fun change(wanted: LockSettings) {
        plan = ScreenLock.change(ScreenTime.plan(app), wanted, LocalDate.now(), System.currentTimeMillis())
        ScreenTime.save(app, plan)
        ScreenTime.ensure(app)
    }

    override fun graceLeft(today: LocalDate): Long = ScreenLock.graceLeft(plan, today, System.currentTimeMillis())

    override fun loadApps() {
        if (apps != null) return
        scope.launch {
            val list = withContext(Dispatchers.IO) { ScreenTime.lockable(app) }
            apps = list
            val px = (40 * app.resources.displayMetrics.density).toInt()
            withContext(Dispatchers.IO) {
                for (a in list) {
                    val bmp = runCatching { iconBitmap(a.pkg, px) }.getOrNull() ?: continue
                    withContext(Dispatchers.Main) { icons[a.pkg] = bmp }
                }
            }
        }
    }

    private fun iconBitmap(pkg: String, px: Int): ImageBitmap {
        val d = app.packageManager.getApplicationIcon(pkg)
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, px, px)
        d.draw(Canvas(bmp))
        return bmp.asImageBitmap()
    }

    override fun label(pkg: String): String = apps?.firstOrNull { it.pkg == pkg }?.label ?: ScreenTime.label(app, pkg)

    override fun grantUsage() = ScreenTime.grantUsage(app)

    override fun grantOverlay() = ScreenTime.grantOverlay(app)

    /** A focus session held to the end: half its minutes go into [day]'s bank. */
    fun addFocus(day: LocalDate, minutes: Int) {
        ScreenTime.addFocus(app, day, minutes)
        focusMinutes = ScreenTime.focusMinutes(app, LocalDate.now())
    }
}
