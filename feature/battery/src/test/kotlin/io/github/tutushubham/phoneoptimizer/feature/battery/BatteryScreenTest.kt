package io.github.tutushubham.phoneoptimizer.feature.battery

import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.device.BatteryHealth
import io.github.tutushubham.device.BatteryStatus
import io.github.tutushubham.device.ChargingState
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import io.github.tutushubham.testing.FakeBatteryReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

private fun <T : Any> reported(value: T) = Measurement(value, Source.Reported, Instant.EPOCH)

private fun status(
    level: Int? = 82,
    charging: ChargingState? = ChargingState.Charging,
    health: BatteryHealth? = BatteryHealth.Good,
    counter: Long? = 2_962_000,
    cycles: Int? = null,
) = BatteryStatus(
    levelPercent = level?.let { reported(it) },
    charging = charging,
    temperatureCelsius = reported(38f),
    voltageMillivolts = reported(4123),
    health = health,
    technology = "Li-ion",
    chargeCounterMicroAmpHours = counter?.let { reported(it) },
    cycleCount = cycles?.let { reported(it) },
    powerSaveOn = false,
)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h1600dp")
class BatteryScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun content(block: @Composable () -> Unit) =
        compose.setContent {
            DsTheme(colorScheme = lightColorScheme(), darkTheme = false, dynamicColor = false) { block() }
        }

    private fun show(
        status: BatteryStatus,
        designCapacityMah: Int? = null,
    ) = content {
        BatteryScreen(BatteryReading(status, Plug.Usb), designCapacityMah, AdaptiveInfo.of(360.dp, 1600.dp))
    }

    // One merged node, so one TalkBack focus item, reading exactly these words in this order.
    private fun item(vararg words: String) =
        compose
            .onNode(
                SemanticsMatcher("one item reading ${words.toList()}") { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.map { it.text } == words.toList()
                },
            ).assertExists()

    @Test
    fun eachRowIsOneItemWithSpokenUnitsAndSource() {
        show(status())
        item("Temperature", "38.0 degrees Celsius", "Reported by phone")
        item("Charge counter", "2,962 milliamp hours", "Reported by phone")
        item("82%", "Charging", "USB power")
    }

    @Test
    fun missingValuesSaySoAndShowNoNumberOrSource() {
        show(status(cycles = null, health = null))
        item("Cycle count", "Not reported by this phone")
        item("Health", "Unknown")
    }

    @Test
    fun reportedCycleCountIsShown() {
        show(status(cycles = 312))
        item("Cycle count", "312", "Reported by phone")
    }

    @Test
    fun withoutDesignCapacityThereIsNoEstimateOrPercentageBeyondTheLevel() {
        show(status())
        compose.onNodeWithText("Capacity estimate is hidden", substring = true).assertExists()
        compose.onAllNodesWithText("Estimate").assertCountEquals(0)
        compose.onAllNodesWithText("%", substring = true).assertCountEquals(1)
    }

    @Test
    fun anEstimateIsLabelledWithItsMethodAndNeverAsAHealthPercentage() {
        show(status(), designCapacityMah = 4500)
        // 2,962 mAh at 82% is 3,612 mAh.
        item("Capacity", "3,612 milliamp hours", "Estimate")
        compose.onNodeWithText("Charge counter divided by level", substring = true).assertExists()
        compose.onAllNodesWithText("%", substring = true).assertCountEquals(1)
    }

    @Test
    fun estimateNeedsBothCounterAndLevel() {
        assertEquals(3612, estimatedCapacityMah(status()))
        assertNull(estimatedCapacityMah(status(counter = null)))
        assertNull(estimatedCapacityMah(status(level = null)))
        assertNull(estimatedCapacityMah(status(level = 0)))
    }

    @Test
    fun badHealthIsACautionWithThePhonesWord() {
        show(status(health = BatteryHealth.Overheat))
        compose.onNodeWithText("This is what Android reports", substring = true).assertExists()
        compose.onNodeWithText("Caution", substring = true).assertExists()
    }

    @Test
    fun aboutExpandsAndIsTheOnlyAction() {
        show(status())
        compose.onAllNodes(hasClickAction()).assertCountEquals(1)
        compose.onAllNodesWithText("charge left now", substring = true).assertCountEquals(0)
        compose.onNodeWithText("About these numbers").performScrollTo().performClick()
        compose.onNodeWithText("charge left now", substring = true).assertExists()
    }

    @Test
    fun screenFollowsTheReaderAndAnnouncesStepsAtMostEveryFiveSeconds() {
        val reader = FakeBatteryReader(status(level = 82, charging = ChargingState.Discharging))
        val viewModel = BatteryViewModel(reader) { null }
        content { BatteryRoute(viewModel) }
        val announced = { words: String -> compose.onNode(hasContentDescription(words)).assertExists() }
        compose.onNodeWithText("82%").assertExists()
        announced("Battery 80% or more, Discharging")

        compose.mainClock.autoAdvance = false
        reader.status.value = status(level = 82)
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Charging").assertExists()
        announced("Battery 80% or more, Charging")

        reader.status.value = status(level = 86)
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("86%").assertExists()
        announced("Battery 80% or more, Charging")

        compose.mainClock.advanceTimeBy(5_000)
        announced("Battery 85% or more, Charging")
    }

    @Test
    fun plugTypesFollowTheBroadcastValues() {
        assertEquals(listOf(null, Plug.Ac, Plug.Usb, Plug.Wireless, Plug.Dock), listOf(0, 1, 2, 4, 8).map(::plugOf))
    }
}
