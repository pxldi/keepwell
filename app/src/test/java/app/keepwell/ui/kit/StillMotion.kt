package app.keepwell.ui.kit

import android.provider.Settings
import org.robolectric.RuntimeEnvironment

/**
 * Turns animations off as the system's Remove animations does, so a golden shows every component
 * at rest. The kit then skips rows arriving, stars popping and flights ([kwReducedMotion]).
 */
fun stillMotion() {
    val resolver = RuntimeEnvironment.getApplication().contentResolver
    Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
}
