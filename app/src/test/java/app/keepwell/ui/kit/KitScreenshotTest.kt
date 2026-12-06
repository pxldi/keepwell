package app.keepwell.ui.kit

import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One golden per kit sample, in src/test/screenshots/kit. Record with
 * `./gradlew :app:recordRoborazziDebug`, check with `./gradlew :app:verifyRoborazziDebug`.
 * The kit uses its serif fallback here, since Robolectric has no font provider.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w420dp-h900dp-xhdpi")
class KitScreenshotTest(private val name: String) {
    @Before fun still() = stillMotion()

    @Test
    fun sample() {
        captureRoboImage("src/test/screenshots/kit/$name.png") { KitSampleFrame(KitSamples.named(name)) }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun samples(): List<Array<Any>> = KitSamples.all.map { arrayOf<Any>(it.name) }
    }
}
