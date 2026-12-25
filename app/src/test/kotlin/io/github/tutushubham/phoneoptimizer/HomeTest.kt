package io.github.tutushubham.phoneoptimizer

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Looper
import android.os.PowerManager
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Home with the real features of this flavor, fed by the phone's broadcasts. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "h1600dp")
class HomeTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun settle() {
        shadowOf(Looper.getMainLooper()).idle()
        compose.waitForIdle()
    }

    @Suppress("DEPRECATION")
    private fun battery(
        level: Int,
        status: Int,
    ) {
        RuntimeEnvironment.getApplication().sendStickyBroadcast(
            Intent(Intent.ACTION_BATTERY_CHANGED)
                .putExtra(BatteryManager.EXTRA_LEVEL, level)
                .putExtra(BatteryManager.EXTRA_SCALE, 100)
                .putExtra(BatteryManager.EXTRA_STATUS, status)
                .putExtra(BatteryManager.EXTRA_TEMPERATURE, 380),
        )
        settle()
    }

    private fun shows(text: String) {
        compose.onNodeWithText(text, substring = true).assertExists()
    }

    @Test
    fun batteryOnHomeFollowsTheBroadcastAndEqualsTheBatteryScreen() {
        battery(82, BatteryManager.BATTERY_STATUS_CHARGING)
        shows("82%")
        shows("Charging, 38.0")
        battery(47, BatteryManager.BATTERY_STATUS_DISCHARGING)
        shows("47%")
        shows("Discharging, 38.0")
        compose.onAllNodesWithText("82%").assertCountEquals(0)
        compose.onNodeWithText("47%").performClick()
        settle()
        shows("About these numbers")
        shows("47%")
        shows("Discharging")
        shows("38.0")
    }

    @Test
    fun batterySaverOnHomeFollowsTheSystem() {
        battery(50, BatteryManager.BATTERY_STATUS_DISCHARGING)
        compose.onAllNodesWithText("Battery saver is on").assertCountEquals(0)
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app.getSystemService(Context.POWER_SERVICE) as PowerManager).setIsPowerSaveMode(true)
        app.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        settle()
        compose.onNodeWithText("Battery saver is on").assertExists()
    }

    @Test
    fun everyFeatureHasACardAndHomeClaimsNothing() {
        val cache =
            androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().getString(
                CacheFeature().title,
            )
        listOf("Battery", "Memory", "Shortcuts", cache).forEach { compose.onNodeWithText(it).assertExists() }
        // No elevated mode exists, in play or full; and no banned words (X9).
        val banned = Regex("(?i)elevated|optimi[sz]e\\b|boost|speed up|score")
        compose
            .onAllNodes(
                SemanticsMatcher("banned copy") { node ->
                    node.config.any { it.key.name == "Text" && banned.containsMatchIn(it.value.toString()) }
                },
            ).assertCountEquals(0)
    }
}
