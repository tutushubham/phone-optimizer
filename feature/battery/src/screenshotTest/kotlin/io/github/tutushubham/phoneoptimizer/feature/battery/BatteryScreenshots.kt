package io.github.tutushubham.phoneoptimizer.feature.battery

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.designsystem.Fold
import io.github.tutushubham.designsystem.FoldOrientation
import io.github.tutushubham.device.BatteryHealth
import io.github.tutushubham.device.BatteryStatus
import io.github.tutushubham.device.ChargingState
import io.github.tutushubham.model.Measurement
import io.github.tutushubham.model.Source
import java.time.Instant

private fun <T : Any> reported(value: T) = Measurement(value, Source.Reported, Instant.EPOCH)

private val normal =
    BatteryStatus(
        levelPercent = reported(82),
        charging = ChargingState.Charging,
        temperatureCelsius = reported(38f),
        voltageMillivolts = reported(4123),
        health = BatteryHealth.Good,
        technology = "Li-ion",
        chargeCounterMicroAmpHours = reported(2_962_000L),
        cycleCount = null,
        powerSaveOn = false,
    )

private val nothing = BatteryStatus(null, null, null, null, null, null, null, null, false)

private val temperatures = listOf(35.5f, 36f, 36.5f, 36.5f, 37f, 38f)

@Composable
private fun Shot(
    status: BatteryStatus? = normal,
    designCapacityMah: Int? = null,
    width: Int = 360,
    height: Int = 1000,
    fold: Fold? = null,
    dark: Boolean = false,
) {
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    DsTheme(colorScheme = scheme, darkTheme = dark, dynamicColor = false) {
        BatteryScreen(
            reading = status?.let { BatteryReading(it, if (it.charging == null) null else Plug.Usb) },
            temperatures = if (status?.temperatureCelsius == null) emptyList() else temperatures,
            designCapacityMah = designCapacityMah,
            info = AdaptiveInfo.of(width.dp, height.dp, fold),
        )
    }
}

@PreviewTest
@Preview(widthDp = 360, heightDp = 1000)
@Composable
fun Normal() = Shot()

@PreviewTest
@Preview(widthDp = 360, heightDp = 800)
@Composable
fun Loading() = Shot(status = null)

@PreviewTest
@Preview(widthDp = 360, heightDp = 1000)
@Composable
fun NotReported() = Shot(status = nothing)

@PreviewTest
@Preview(widthDp = 360, heightDp = 1200)
@Composable
fun CycleCountAndEstimate() = Shot(status = normal.copy(cycleCount = reported(312)), designCapacityMah = 4500)

@PreviewTest
@Preview(widthDp = 360, heightDp = 1200)
@Composable
fun Overheat() = Shot(status = normal.copy(health = BatteryHealth.Overheat))

@PreviewTest
@Preview(widthDp = 360, heightDp = 1800, fontScale = 2f)
@Composable
fun LargeText() = Shot()

@PreviewTest
@Preview(widthDp = 360, heightDp = 1000, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun Dark() = Shot(dark = true)

@PreviewTest
@Preview(widthDp = 360, heightDp = 1000, locale = "ar")
@Composable
fun RightToLeft() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Shot() }
}

@PreviewTest
@Preview(widthDp = 700, heightDp = 900)
@Composable
fun Medium() = Shot(width = 700, height = 900)

@PreviewTest
@Preview(widthDp = 840, heightDp = 900)
@Composable
fun Expanded() = Shot(width = 840, height = 900)

// The surface runs through the number: the hardest level to read.
private val crossed = normal.copy(levelPercent = reported(61))

@PreviewTest
@Preview(widthDp = 360, heightDp = 420)
@Composable
fun SurfaceThroughNumber() = Shot(status = crossed)

@PreviewTest
@Preview(widthDp = 360, heightDp = 420, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun SurfaceThroughNumberDark() = Shot(status = crossed, dark = true)

@PreviewTest
@Preview(widthDp = 700, heightDp = 360)
@Composable
fun ShortWindow() = Shot(width = 700, height = 360)

// A simulated half-opened fold across the middle; 160 dpi makes one pixel one dp.
@PreviewTest
@Preview(device = "spec:width=700dp,height=840dp,dpi=160")
@Composable
fun Tabletop() {
    Shot(
        width = 700,
        height = 840,
        fold = Fold(IntRect(0, 420, 700, 420), FoldOrientation.Horizontal, halfOpened = true),
    )
}

@Composable
private fun HomeShot(
    status: BatteryStatus = normal,
    levels: List<Float?> = emptyList(),
) {
    DsTheme(colorScheme = lightColorScheme(), darkTheme = false, dynamicColor = false) {
        Surface { BatteryHomeCard(BatteryReading(status, Plug.Usb), levels, onOpen = {}) }
    }
}

@PreviewTest
@Preview(widthDp = 360)
@Composable
fun HomeCard() = HomeShot()

@PreviewTest
@Preview(widthDp = 360)
@Composable
fun HomeCardHotWithSaver() = HomeShot(normal.copy(health = BatteryHealth.Overheat, powerSaveOn = true))

@PreviewTest
@Preview(widthDp = 360, fontScale = 2f)
@Composable
fun HomeCardNotReportedLargeText() = HomeShot(nothing)

@PreviewTest
@Preview(widthDp = 180)
@Composable
fun HomeCardTileWithTrend() = HomeShot(levels = listOf(70f, 72f, 71f, null, 76f, 80f, 82f))
