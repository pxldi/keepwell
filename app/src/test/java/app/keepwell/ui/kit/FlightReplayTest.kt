package app.keepwell.ui.kit

import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** A storage chip flies only for what was earned: never for a refund, nor when it comes back from under a sheet. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class FlightReplayTest {
    @get:Rule val rule = createComposeRule()

    @Before fun moving() {
        Settings.Global.putFloat(RuntimeEnvironment.getApplication().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    private var amount by mutableStateOf(10)
    private var from: Int? = null
    private lateinit var flights: Flights

    private fun chip() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            FlightLayer {
                flights = LocalFlights.current!!
                StorageChip(KwIcon.Food, amount, 0.5f, KwFill.Food, key = "Food", from = from)
            }
        }
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
    }

    private fun rise(to: Int) {
        amount = to
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
    }

    @Test fun anEarningFlies() {
        chip()
        rise(22)
        assertTrue(flights.items.isNotEmpty())
    }

    @Test fun aRefundCountsUpWithoutAFlight() {
        chip()
        flights.refund()
        rise(22)
        assertEquals(0, flights.items.size)
    }

    @Test fun aChipComingBackCountsUpWithoutAFlight() {
        from = 10
        amount = 40
        chip()
        assertEquals(0, flights.items.size)
        // What is earned after it is back flies as usual.
        rise(52)
        assertTrue(flights.items.isNotEmpty())
    }
}
