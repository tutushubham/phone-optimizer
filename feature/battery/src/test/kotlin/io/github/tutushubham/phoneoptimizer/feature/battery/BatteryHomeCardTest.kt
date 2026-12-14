package io.github.tutushubham.phoneoptimizer.feature.battery

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.tutushubham.device.BatteryHealth
import io.github.tutushubham.device.BatteryStatus
import io.github.tutushubham.device.ChargingState
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

private fun <T : Any> reported(value: T) = Measurement(value, Source.Reported, Instant.EPOCH)

@RunWith(RobolectricTestRunner::class)
class BatteryHomeCardTest {
    @get:Rule
    val compose = createComposeRule()

    private val empty = BatteryStatus(null, null, null, null, null, null, null, null, false)
    private var opened = 0

    private fun show(status: BatteryStatus) {
        compose.setContent { MaterialTheme { BatteryHomeCard(BatteryReading(status, null)) { opened++ } } }
    }

    @Test
    fun oneClickableNodeHoldsTheWholeReading() {
        show(
            empty.copy(
                levelPercent = reported(82),
                charging = ChargingState.Charging,
                temperatureCelsius = reported(38f),
            ),
        )
        compose
            .onNode(hasClickAction())
            .assert(hasText("Battery"))
            .assert(hasText("82%"))
            .assert(hasText("Charging, 38.0 degrees Celsius"))
            .performClick()
        assertEquals(1, opened)
        compose.onAllNodesWithText("Battery saver is on").assertCountEquals(0)
        compose.onAllNodesWithText("Phone reports overheating").assertCountEquals(0)
    }

    @Test
    fun missingValuesSayNotReportedAndNeverZero() {
        show(empty)
        compose.onNodeWithText("Not reported by this phone").assertExists()
        compose.onNodeWithText("temperature not reported by this phone", substring = true).assertExists()
        compose.onAllNodesWithText("0", substring = true).assertCountEquals(0)
    }

    @Test
    fun theChargingIconShowsOnlyWhileCharging() {
        var status by mutableStateOf(empty.copy(charging = ChargingState.Charging))
        compose.setContent { MaterialTheme { BatteryHomeCard(BatteryReading(status, null)) {} } }
        compose.onNodeWithTag(CHARGING_ICON, useUnmergedTree = true).assertExists()
        listOf(ChargingState.Discharging, ChargingState.NotCharging, ChargingState.Full, null).forEach {
            status = empty.copy(charging = it)
            compose.onNodeWithTag(CHARGING_ICON, useUnmergedTree = true).assertDoesNotExist()
        }
    }

    @Test
    fun saverAndOverheatAreSaidInWords() {
        show(empty.copy(powerSaveOn = true, health = BatteryHealth.Overheat))
        compose.onNodeWithText("Battery saver is on").assertExists()
        compose.onNodeWithText("Phone reports overheating").assertExists()
        compose.onNodeWithText("Let it cool").assertExists()
    }
}
