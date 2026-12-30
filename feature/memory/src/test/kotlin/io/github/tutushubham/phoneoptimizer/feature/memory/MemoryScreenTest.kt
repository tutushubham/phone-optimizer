package io.github.tutushubham.phoneoptimizer.feature.memory

import android.app.ActivityManager
import android.content.Context
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.designsystem.Fold
import io.github.tutushubham.designsystem.FoldOrientation
import io.github.tutushubham.device.MemoryStatus
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Instant
import java.util.Locale

private const val EXPLAINER = "Android keeps apps in memory"
private const val TREND = "Used memory since you opened this screen"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MemoryScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val normal = MemoryFigures(totalBytes = 7_400_000_000, availableBytes = 2_900_000_000, low = false)

    private fun show(
        figures: MemoryFigures?,
        used: List<Float?> = emptyList(),
        info: AdaptiveInfo = AdaptiveInfo.of(360.dp, 800.dp, null),
    ) = compose.setContent { Themed { MemoryScreen(figures, used, info) } }

    @Test
    fun showsReportedFiguresAndNoAction() {
        show(normal)
        // The ring is one screen reader stop: the amount, what it is and the used share.
        compose
            .onNode(hasText("2.9 GB") and hasText("available (reported)") and hasText("Used 4.5 GB of 7.4 GB"))
            .assertIsDisplayed()
        compose.onNodeWithText("No (reported)").assertExists()
        // F6.2: nothing on this screen can be tapped to kill, clean or boost.
        compose.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun lowMemoryIsShownAsReported() {
        show(normal.copy(availableBytes = 300_000_000, low = true), info = AdaptiveInfo.of(700.dp, 900.dp, null))
        compose.onNodeWithText("Yes (reported)").assertExists()
        compose.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun unreadableValuesSayNotReported() {
        show(null)
        // The header, Total, Available and Low memory.
        compose.onAllNodesWithText("Not reported").assertCountEquals(4)
        // No figures, so no ring and no amount "available".
        compose.onNodeWithText("available (reported)").assertDoesNotExist()
        compose.onNodeWithText("Since you opened this screen").assertDoesNotExist()
    }

    @Test
    fun noLineOnceTheValuesAreUnavailable() {
        show(null, used = listOf(4_100_000_000f, 4_500_000_000f))
        compose.onNodeWithContentDescription(TREND, substring = true).assertDoesNotExist()
        compose.onNodeWithText("Since you opened this screen").assertDoesNotExist()
    }

    @Test
    fun lineAppearsFromTheSecondReading() {
        show(normal, used = listOf(4_100_000_000f, 4_500_000_000f))
        compose.onNodeWithContentDescription("$TREND, between 4.1 GB and 4.5 GB, now 4.5 GB").assertExists()
        compose.onNodeWithText("Since you opened this screen").assertExists()
    }

    @Test
    fun oneReadingIsNotALine() {
        show(normal, used = listOf(4_500_000_000f, null))
        compose.onNodeWithContentDescription(TREND, substring = true).assertDoesNotExist()
        compose.onNodeWithText("Since you opened this screen").assertDoesNotExist()
    }

    @Test
    fun screenReadsThePhoneAndDrawsTheLineAfterTheNextReading() {
        report(available = 2_900_000_000)
        compose.setContent { Themed { MemoryRoute() } }
        compose.onNodeWithText("Used 4.5 GB of 7.4 GB").assertExists()
        compose.onNodeWithText("Since you opened this screen").assertDoesNotExist()

        report(available = 3_400_000_000)
        compose.mainClock.advanceTimeBy(10_001)
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasContentDescription(TREND, substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("$TREND, between 4.0 GB and 4.5 GB, now 4.0 GB").assertExists()
    }

    @Test
    @Config(qualifiers = "w700dp-h840dp-mdpi")
    fun tabletopKeepsTheRingAboveTheFoldAndTheRestBelow() {
        val fold = Fold(IntRect(0, 420, 700, 420), FoldOrientation.Horizontal, halfOpened = true)
        show(normal, used = listOf(4_100_000_000f, 4_500_000_000f), info = AdaptiveInfo.of(700.dp, 840.dp, fold))
        // 160 dpi: one pixel is one dp. The safe zone is the fold and 16 dp on each side.
        val ring = compose.onNode(hasText("available (reported)")).fetchSemanticsNode().boundsInRoot
        assertTrue("ring ends at ${ring.bottom}", ring.bottom <= 404f)
        val line = compose.onNodeWithContentDescription(TREND, substring = true).fetchSemanticsNode().boundsInRoot
        assertTrue("line starts at ${line.top}", line.top >= 436f)
    }

    @Test
    @Config(qualifiers = "w360dp-h500dp", fontScale = 2f)
    fun largeTextInAShortWindowStillReachesTheExplainer() {
        show(normal, used = listOf(4_100_000_000f, 4_500_000_000f), info = AdaptiveInfo.of(360.dp, 500.dp, null))
        compose.onNodeWithText(EXPLAINER, substring = true).performScrollTo().assertIsDisplayed()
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

    private fun report(available: Long) {
        val manager =
            ApplicationProvider.getApplicationContext<Context>().getSystemService(ActivityManager::class.java)
        shadowOf(manager).setMemoryInfo(
            ActivityManager.MemoryInfo().apply {
                totalMem = 7_400_000_000
                availMem = available
            },
        )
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

@Composable
private fun Themed(content: @Composable () -> Unit) {
    DsTheme(colorScheme = lightColorScheme(), darkTheme = false, dynamicColor = false, content = content)
}
