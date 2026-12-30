package io.github.tutushubham.phoneoptimizer.feature.memory

import android.content.res.Configuration.UI_MODE_NIGHT_YES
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

private val normal = MemoryFigures(totalBytes = 7_400_000_000, availableBytes = 2_900_000_000, low = false)

private val readings = listOf(4.1e9f, 4.3e9f, 4.2e9f, 4.8e9f, 4.6e9f, 4.5e9f)

@Composable
private fun Shot(
    figures: MemoryFigures? = normal,
    used: List<Float?> = readings,
    width: Int = 360,
    height: Int = 900,
    fold: Fold? = null,
    dark: Boolean = false,
) {
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    DsTheme(colorScheme = scheme, darkTheme = dark, dynamicColor = false) {
        MemoryScreen(figures, used, AdaptiveInfo.of(width.dp, height.dp, fold))
    }
}

@PreviewTest
@Preview(widthDp = 360, heightDp = 900)
@Composable
fun Normal() = Shot()

@PreviewTest
@Preview(widthDp = 360, heightDp = 800)
@Composable
fun NotReported() = Shot(figures = null, used = emptyList())

@PreviewTest
@Preview(widthDp = 360, heightDp = 900)
@Composable
fun LowMemory() = Shot(figures = normal.copy(availableBytes = 300_000_000, low = true))

@PreviewTest
@Preview(widthDp = 360, heightDp = 1500, fontScale = 2f)
@Composable
fun LargeText() = Shot()

@PreviewTest
@Preview(widthDp = 360, heightDp = 900, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun Dark() = Shot(dark = true)

@PreviewTest
@Preview(widthDp = 360, heightDp = 900, locale = "ar")
@Composable
fun RightToLeft() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Shot() }
}

@PreviewTest
@Preview(widthDp = 840, heightDp = 700)
@Composable
fun Wide() = Shot(width = 840, height = 700)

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
