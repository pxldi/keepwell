package app.keepwell.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RobolectricTestRunner

/**
 * Renders every converted icon at 128 px on a flat backdrop. tools/ui/icon_diff.py renders the
 * source SVGs the same way and compares the two, which is how the converter is checked.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "xhdpi")
class KitIconTest {
    @Test
    fun icons() {
        for (icon in KwIcon.entries) {
            val name = "kw_icon_" + icon.name.replaceFirstChar { it.lowercase() }
            captureRoboImage("src/test/screenshots/icons/$name.png") {
                Box(Modifier.size(64.dp).background(Color(0xFFF0E0C0))) { KwIconImage(icon, 64.dp) }
            }
        }
    }

    /**
     * A row per icon at 24, 28, 29 and 48 dp. The first two draw the small, heavier-ink render and
     * the last two the full one; Close is a vector and has only one.
     */
    @Test
    fun sizes() {
        val icons = listOf(KwIcon.Defeat, KwIcon.Belltower, KwIcon.Spider, KwIcon.Bat, KwIcon.Food, KwIcon.Close)
        captureRoboImage("src/test/screenshots/icons/sizes.png") {
            Column(Modifier.background(Color(0xFFF0E0C0))) {
                for (icon in icons) {
                    Row {
                        for (size in listOf(24.dp, 28.dp, 29.dp, 48.dp)) {
                            Box(Modifier.size(52.dp)) { KwIconImage(icon, size) }
                        }
                    }
                }
            }
        }
    }
}
