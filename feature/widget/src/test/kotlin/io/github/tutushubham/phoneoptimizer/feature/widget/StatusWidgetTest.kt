package io.github.tutushubham.phoneoptimizer.feature.widget

import android.content.Context
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasContentDescriptionEqualTo
import androidx.glance.testing.unit.hasTextEqualTo
import io.github.tutushubham.device.BatteryStatus
import io.github.tutushubham.device.ChargingState
import io.github.tutushubham.device.SystemScreen
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class StatusWidgetTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val full = DpSize(300.dp, 180.dp)
    private val wide = DpSize(300.dp, 60.dp)
    private val compact = DpSize(150.dp, 60.dp)
    private val spoken = listOf("Open battery saver settings", "Open display settings", "Open Phone Optimizer")

    private val status =
        BatteryStatus(
            levelPercent = Measurement(100, Source.entries.first(), Instant.EPOCH),
            charging = ChargingState.Charging,
            temperatureCelsius = Measurement(31f, Source.entries.first(), Instant.EPOCH),
            voltageMillivolts = null,
            health = null,
            technology = null,
            chargeCounterMicroAmpHours = null,
            cycleCount = null,
            powerSaveOn = false,
        )

    private fun render(
        size: DpSize,
        value: BatteryStatus?,
        texts: List<String>,
        buttons: List<String>,
    ) = runGlanceAppWidgetUnitTest {
        setContext(context)
        setAppWidgetSize(size)
        provideComposable { StatusWidgetBody(value) }
        texts.forEach { onNode(hasTextEqualTo(it)).assertExists() }
        spoken.forEach {
            val node = onNode(hasContentDescriptionEqualTo(it))
            if (it in buttons) node.assertExists() else node.assertDoesNotExist()
        }
    }

    @Test
    fun fullShowsLevelStateTimeAndThreeLabelledButtons() {
        val time =
            android.text.format.DateFormat
                .getTimeFormat(context)
                .format(java.util.Date(0))
        val texts = listOf("100%", "Charging · 31.0 °C", "Updated $time", "Battery saver", "Display", "Open")
        render(full, status, texts, spoken)
    }

    @Test
    fun wideShowsLevelAndThreeButtons() = render(wide, status, listOf("100%"), spoken)

    // widgetkit gives each part of the state its own row on a compact widget, so neither is cut off.
    @Test
    fun smallestShowsLevelStateAndOpenOnly() {
        render(compact, status, listOf("100%", "Charging", "31.0 °C"), listOf("Open Phone Optimizer"))
    }

    @Test
    fun largestFontKeepsEveryButton() {
        RuntimeEnvironment.setFontScale(2f)
        render(full, status, listOf("100%"), spoken)
    }

    @Test
    fun noReadingSaysSoInsteadOfGuessing() = render(full, null, listOf("—", "Battery level not available"), spoken)

    @Test
    fun linksOpenTheirScreenAndReportAMissingOne() {
        val opened = mutableListOf<SystemScreen>()
        WidgetButton.entries.forEach { button -> assertTrue(openWidgetLink(button.uri) { opened.add(it) }) }
        assertEquals(listOf(SystemScreen.BatterySaver, SystemScreen.Display), opened)
        assertTrue(openWidgetLink(null) { false })
        assertFalse(openWidgetLink(WidgetButton.Display.uri) { false })
    }
}
