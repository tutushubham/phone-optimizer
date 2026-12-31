package io.github.tutushubham.phoneoptimizer.feature.battery

import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.designsystem.Fold
import io.github.tutushubham.designsystem.FoldOrientation
import io.github.tutushubham.designsystem.LocalFoldProvider
import io.github.tutushubham.designsystem.MutableFoldProvider
import io.github.tutushubham.device.BatteryHealth
import io.github.tutushubham.device.BatteryStatus
import io.github.tutushubham.device.ChargingState
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import io.github.tutushubham.testing.FakeBatteryReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    temperature: Float? = 38f,
) = BatteryStatus(
    levelPercent = level?.let { reported(it) },
    charging = charging,
    temperatureCelsius = temperature?.let { reported(it) },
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
        BatteryScreen(BatteryReading(status, Plug.Usb), emptyList(), designCapacityMah, AdaptiveInfo.of(360.dp, 1600.dp))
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

    private fun rippling(value: Boolean) =
        compose
            .onNode(
                SemanticsMatcher("cell rippling $value") { node ->
                    node.config.any { it.key.name == "FillRippling" && it.value == value }
                },
            )

    @Test
    fun theCellRipplesOnlyWhileCharging() {
        val reader = FakeBatteryReader(status())
        val viewModel = BatteryViewModel(reader) { null }
        content { BatteryRoute(viewModel) }
        // A repeating animation never goes idle, so time is moved by hand.
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1_000)
        rippling(true).assertExists()
        listOf(ChargingState.Discharging, ChargingState.Full, ChargingState.NotCharging, null).forEach {
            reader.status.value = status(charging = it)
            compose.mainClock.advanceTimeBy(1_000)
            rippling(false).assertExists()
        }
    }

    @Test
    fun withoutALevelThereIsNoFillAndNoNumber() {
        show(status(level = null))
        rippling(false).assertExists()
        compose.onNodeWithText("Level not reported").assertExists()
        compose.onAllNodesWithText("%", substring = true).assertCountEquals(0)
    }

    private fun trend() = compose.onAllNodes(hasContentDescription("Temperature since you opened", substring = true))

    @Test
    fun theTemperatureLineNeedsTwoReadingsAndOutlastsTabletopPosture() {
        val reader = FakeBatteryReader(status(charging = ChargingState.Discharging, temperature = 36f))
        val viewModel = BatteryViewModel(reader) { null }
        val folds = MutableFoldProvider()
        content { CompositionLocalProvider(LocalFoldProvider provides folds) { BatteryRoute(viewModel) } }
        trend().assertCountEquals(0)

        reader.status.value = status(charging = ChargingState.Discharging, temperature = 38f)
        val line = "Temperature since you opened this screen, from 36.0 to 38.0 degrees Celsius, now 38.0"
        compose.onNode(hasContentDescription(line)).assertExists()

        folds.fold = Fold(IntRect(0, 800, 360, 800), FoldOrientation.Horizontal, halfOpened = true)
        compose.onNode(hasContentDescription(line)).assertExists()

        reader.status.value = status(charging = ChargingState.Discharging, temperature = null)
        trend().assertCountEquals(0)
    }

    // 420 dp is the middle of the window; a 48 dp status bar moves the fold that much nearer the top of the screen.
    @Test
    @Config(qualifiers = "w700dp-h840dp")
    fun theCellFitsAboveATabletopFoldUnderAStatusBar() {
        val fold = Fold(IntRect(0, 372, 700, 372), FoldOrientation.Horizontal, halfOpened = true)
        content {
            BatteryScreen(BatteryReading(status(), Plug.Usb), emptyList(), null, AdaptiveInfo.of(700.dp, 840.dp, fold))
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1_000)
        val cell = rippling(true).getUnclippedBoundsInRoot()
        assertTrue("cell ends at ${cell.bottom}", cell.bottom <= 356.dp)
        val temperature = compose.onNodeWithText("Temperature").getUnclippedBoundsInRoot()
        assertTrue("first row starts at ${temperature.top}", temperature.top >= 388.dp)
    }
}
