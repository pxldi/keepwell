package app.keepwell.ui

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Light status bar icons while this is composed, for a screen with a dark top: the battle results
 * and the welcome. Everywhere else the icons are dark, over the village's pale cloud and the map's
 * sky (MainActivity sets that), and they turn dark again once no such screen is composed.
 */
@Composable
fun LightStatusIcons() {
    val view = LocalView.current
    DisposableEffect(view) {
        var c = view.context
        while (c is ContextWrapper && c !is Activity) c = c.baseContext
        val window = (c as? Activity)?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        lights++
        bars?.isAppearanceLightStatusBars = false
        onDispose {
            lights--
            if (lights == 0) bars?.isAppearanceLightStatusBars = true
        }
    }
}

/** How many [LightStatusIcons] are composed, so a result over the welcome keeps the icons light when one goes. */
private var lights = 0
