package io.github.tutushubham.phoneoptimizer.feature.brightness

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import io.github.tutushubham.device.SystemScreen
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.safety.Safety
import io.github.tutushubham.testing.FakeAccessProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
// Tall enough that every button is on screen.
@Config(qualifiers = "w360dp-h900dp")
class BrightnessScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val resolver = ApplicationProvider.getApplicationContext<Context>().contentResolver
    private val access = FakeAccessProvider(AccessId.WriteSettings)
    private val opened = mutableListOf<SystemScreen>()

    @Before
    fun phoneAtAutoAndSixtyFourPercent() {
        Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 1)
        Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, 163)
        Settings.System.putInt(resolver, Settings.System.SCREEN_OFF_TIMEOUT, 30_000)
    }

    private fun show() =
        compose.setContent {
            BrightnessRoute(access = access, screens = { opened.add(it) })
        }

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun level() = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS)

    private fun mode() = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE)

    @Test
    fun withoutAccessTheTapExplainsFirstAndChangesNothing() {
        show()

        tap("Set brightness to 20%")

        compose.onNodeWithText("Change your screen brightness").assertExists()
        assertEquals(0, access.requests)
        compose.onNodeWithText("Not now").performClick()
        assertEquals(0, access.requests)
        assertEquals(163, level())
        assertEquals(emptyList<SystemScreen>(), opened)
    }

    @Test
    fun afterARefusedGrantThePresetsOpenDisplaySettings() {
        show()
        tap("Set brightness to 20%")
        compose.onNodeWithText("Continue").performClick()
        assertEquals(1, access.requests)
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()

        tap("Set brightness to 20%")

        assertEquals(listOf(SystemScreen.Display), opened)
        assertEquals(163, level())
        assertEquals(1, mode())
    }

    @Test
    fun presetThenRestoreWritesOnlyTheTwoBrightnessSettings() {
        access.granted = true
        show()
        compose.onNodeWithText("Restore previous brightness").assertIsNotEnabled()

        tap("Set brightness to 20%")
        compose.waitUntil { level() == 51 }
        assertEquals(0, mode())
        // The screen reads the phone again only after the change is in the history.
        compose.waitUntil { compose.onAllNodesWithText("Brightness: 20%").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Restore previous brightness").assertIsEnabled()

        tap("Restore previous brightness")
        compose.waitUntil { level() == 163 && mode() == 1 }
        assertEquals(30_000, Settings.System.getInt(resolver, Settings.System.SCREEN_OFF_TIMEOUT))
    }

    @Test
    @Config(qualifiers = "w320dp-h480dp", fontScale = 2f)
    fun onASmallScreenWithTheLargestFontRestoreIsReachedByScrolling() {
        show()
        repeat(6) { compose.onRoot().performTouchInput { swipeUp() } }

        compose.onNodeWithText("Restore previous brightness").assertIsDisplayed()
    }

    @Test
    fun theSnackbarAfterTwoTapsNamesWhatItsRestoreReturns() {
        access.granted = true
        show()
        tap("Turn auto-brightness off")
        compose.waitUntil { compose.onAllNodesWithText("auto on.", substring = true).fetchSemanticsNodes().isNotEmpty() }

        tap("Set brightness to 20%")
        val message = "Brightness set to 20%. Previous: 64%, auto on."
        compose.waitUntil { compose.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Restore").performClick()

        compose.waitUntil { level() == 163 && mode() == 1 }
    }

    @Test
    fun aHalfAcceptedPresetIsNotReportedAsNoChange() {
        access.granted = true
        val phone = FakeSettings().apply { refuseLevel = true }
        val context = ApplicationProvider.getApplicationContext<Context>()
        val presets = BrightnessPresets(phone, SavedBrightness(context), Safety({ it !in BRIGHTNESS_KEYS }, FakeHistory()))
        compose.setContent { BrightnessRoute(access = access, presets = presets, screens = { true }) }

        tap("Set brightness to 20%")

        val message = "The phone accepted only part of the change."
        compose.waitUntil { compose.onAllNodesWithText(message, substring = true).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(Brightness(auto = false, level = 163), phone.now)
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun aWideFlatWindowHasOneCentredColumn() {
        show()

        val button = compose.onNodeWithText("Restore previous brightness").getUnclippedBoundsInRoot()
        val title = compose.onNodeWithText("Brightness").getUnclippedBoundsInRoot()
        assertTrue(button.right - button.left <= 560.dp)
        assertEquals(500f, (button.left + button.right).value / 2, 1f)
        assertTrue(title.bottom < button.top)
        assertEquals(button.left.value, title.left.value, 1f)
    }
}
