package io.github.tutushubham.phoneoptimizer.feature.memory

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.device.MemoryStatus
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MemoryScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(
        figures: MemoryFigures?,
        wide: Boolean = false,
    ) = compose.setContent {
        DsTheme(colorScheme = lightColorScheme(), darkTheme = false, dynamicColor = false) { MemoryScreen(figures, wide) }
    }

    @Test
    fun showsReportedFiguresAndNoAction() {
        show(MemoryFigures(totalBytes = 7_400_000_000, availableBytes = 2_900_000_000, low = false))
        compose.onNodeWithText("2.9 GB available of 7.4 GB (reported)").assertExists()
        compose.onNodeWithText("No (reported)").assertExists()
        // F6.2: nothing on this screen can be tapped to kill, clean or boost.
        compose.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun lowMemoryIsShownAsReported() {
        show(MemoryFigures(totalBytes = 7_400_000_000, availableBytes = 300_000_000, low = true), wide = true)
        compose.onNodeWithText("Yes (reported)").assertExists()
        compose.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun unreadableValuesSayNotReported() {
        show(null)
        // Header, Total, Available and Low memory.
        compose.onAllNodesWithText("Not reported").assertCountEquals(4)
    }

    @Test
    fun figuresRejectImpossibleReadings() {
        assertNull(status(total = 0, available = 0).figures())
        assertNull(status(total = 100, available = 200).figures())
        assertNull(status(total = 100, available = -1).figures())
        assertEquals(MemoryFigures(100, 40, true), status(total = 100, available = 40, low = true).figures())
        assertEquals(60L, MemoryFigures(100, 40, false).usedBytes)
    }

    @Test
    fun gigabytesAreDecimalWithOneDecimal() {
        assertEquals("7.4 GB", gigabytes(7_400_000_000, Locale.US))
        assertEquals("0.0 GB", gigabytes(0, Locale.US))
    }

    private fun status(
        total: Long,
        available: Long,
        low: Boolean = false,
    ): MemoryStatus {
        val now = Instant.EPOCH
        return MemoryStatus(Measurement(total, Source.Reported, now), Measurement(available, Source.Reported, now), low)
    }
}
