package app.keepwell.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.keepwell.core.LocalSky
import app.keepwell.core.OpenMeteo
import app.keepwell.core.Town
import app.keepwell.ui.kit.KwTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class SkySetupTest {
    @get:Rule val rule = createComposeRule()

    private val paris = Town("Paris", "Île-de-France Region, France", 48.9, 2.3)

    /** A sky whose location and towns are set by the test; nothing reaches the network. */
    private class FakeSky(
        val allow: Boolean = true,
        val fix: LocalSky? = null,
        val towns: List<Town>? = emptyList(),
        on: LocalSky? = null,
    ) : SkyUi {
        override var sky by mutableStateOf(on)
        override var place by mutableStateOf<String?>(null)
        var searched = mutableListOf<String>()
        override fun allowed() = allow
        override suspend fun locate(): Boolean {
            sky = fix ?: return false
            return true
        }
        override suspend fun search(name: String): List<Town>? = towns.also { searched += name }
        override fun use(town: Town) {
            sky = OpenMeteo.at(town.lat, town.lon)
            place = town.name
        }
        override fun turnOff() {
            sky = null
            place = null
        }
    }

    @Test fun theAskSaysWhatLeavesThePhoneAndOffersYesAndNotNow() {
        var yes = 0
        var no = 0
        rule.setContent { KwTheme { SkyPanel(SkyStage.Ask, onYes = { yes++ }, onNo = { no++ }) } }
        rule.onNodeWithText("about 10 km", substring = true).assertExists()
        rule.onNodeWithText("open-meteo.com", substring = true).assertExists()
        rule.onNodeWithText("Nothing else leaves the phone", substring = true).assertExists()
        rule.onNodeWithText("Yes").performClick()
        rule.onNodeWithText("Not now").performClick()
        assertEquals(1, yes)
        assertEquals(1, no)
    }

    @Test fun yesWithTheLocationAllowedTurnsTheSkyOn() {
        val sky = FakeSky(fix = LocalSky(48.9, 2.3))
        var done: Boolean? = null
        rule.setContent { KwTheme { SkySetup(sky, { done = it }) } }
        rule.onNodeWithText("Yes").performClick()
        rule.waitForIdle()
        assertEquals(true, done)
        assertEquals(LocalSky(48.9, 2.3), sky.sky)
    }

    @Test fun notNowLeavesItOff() {
        val sky = FakeSky(fix = LocalSky(48.9, 2.3))
        var done: Boolean? = null
        rule.setContent { KwTheme { SkySetup(sky, { done = it }) } }
        rule.onNodeWithText("Not now").performClick()
        assertEquals(false, done)
        assertNull(sky.sky)
    }

    @Test fun noLocationLeadsToATownToType() {
        val sky = FakeSky(fix = null, towns = listOf(paris))
        var done: Boolean? = null
        rule.setContent { KwTheme { SkySetup(sky, { done = it }) } }
        rule.onNodeWithText("Yes").performClick()
        rule.onNodeWithText("Type a town instead").assertExists()
        rule.onNodeWithText("Its name goes to open-meteo.com", substring = true).assertExists()
        rule.onNodeWithContentDescription("Town").performTextInput("Paris")
        rule.onNodeWithText("Find").performClick()
        rule.onNodeWithText("Île-de-France Region, France").performClick()
        assertEquals(true, done)
        assertEquals(LocalSky(48.9, 2.3), sky.sky)
        assertEquals("Paris", sky.place)
        assertEquals(listOf("Paris"), sky.searched)
    }

    @Test fun anOfflineSearchSaysSoAndKeepItOffLeavesItOff() {
        val sky = FakeSky(fix = null, towns = null)
        var done: Boolean? = null
        rule.setContent { KwTheme { SkySetup(sky, { done = it }) } }
        rule.onNodeWithText("Yes").performClick()
        rule.onNodeWithContentDescription("Town").performTextInput("Paris")
        rule.onNodeWithText("Find").performClick()
        rule.onNodeWithText("No connection. Try again later.").assertExists()
        rule.onNodeWithText("Keep it off").performClick()
        assertEquals(false, done)
        assertNull(sky.sky)
    }

    @Test fun theTourStepMovesOnOnceWhenTheSkyTurnsOn() {
        val sky = FakeSky(fix = LocalSky(48.9, 2.3))
        var next = 0
        rule.setContent { KwTheme { SkyStep(sky, "Your sky · 3 of 7", onDone = { next++ }) } }
        rule.onNodeWithText("Your sky · 3 of 7").assertExists()
        rule.onNodeWithText("Yes").performClick()
        rule.waitForIdle()
        assertEquals(1, next)
    }

    @Test fun theTourStepPassesOverASkyAlreadyOn() {
        var next = 0
        rule.setContent { KwTheme { SkyStep(FakeSky(on = LocalSky(48.9, 2.3)), "Your sky · 3 of 7", onDone = { next++ }) } }
        rule.waitForIdle()
        assertEquals(1, next)
        rule.onNodeWithText("Yes").assertDoesNotExist()
    }

    @Test fun theSettingsSwitchTurnsTheSkyOffAndAsksBeforeTurningItOn() {
        val sky = FakeSky(fix = LocalSky(48.9, 2.3), on = LocalSky(52.5, 13.4))
        rule.setContent { KwTheme { SkySetting(sky) } }
        rule.onNodeWithText("Weather near 52.5, 13.4", substring = true).assertExists()
        rule.onNodeWithContentDescription("Local sky").performClick()
        assertNull(sky.sky)
        rule.onNodeWithText("Daylight and weather", substring = true).assertExists()
        rule.onNodeWithContentDescription("Local sky").performClick()
        rule.onNodeWithText("Use the sky where you are?").assertExists()
        rule.onNodeWithText("Yes").performClick()
        rule.waitForIdle()
        assertEquals(LocalSky(48.9, 2.3), sky.sky)
        rule.onNodeWithText("Use the sky where you are?").assertDoesNotExist()
    }

    @Test fun theSettingsLineNamesTheTownOrThePosition() {
        assertTrue(skyDetail(null, null).startsWith("Daylight and weather"))
        assertEquals("Weather near Paris from open-meteo.com, while the app is open.", skyDetail(LocalSky(48.9, 2.3), "Paris"))
        assertEquals("Weather near 48.9, 2.3 from open-meteo.com, while the app is open.", skyDetail(LocalSky(48.9, 2.3), null))
    }
}
