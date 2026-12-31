package io.github.tutushubham.phoneoptimizer.advanced.junkscan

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
import io.github.tutushubham.model.AccessState

private val done =
    JunkState(
        phase = Phase.Done,
        deletion =
            Deletion(
                total = 12,
                handled = 12,
                deleted = 12,
                freedBytes = 48_000_000,
                deletedSizes = listOf(20, 9, 7, 4, 3, 2, 1, 1, 1).map { it * 1_000_000L },
                freeBefore = 9_000_000_000,
                freeAfter = 9_100_000_000,
            ),
    )

private fun finding(
    name: String,
    category: Category,
    megabytes: Long,
) = Finding("/storage/emulated/0/Download/$name", category, megabytes * 1_000_000, 0)

private val results =
    JunkState(
        access = AccessState.Granted,
        phase = Phase.Results,
        scanned = ScanScope.AllFiles,
        findings =
            listOf(
                finding("trip-planner.apk", Category.Installers, 180),
                finding("reader.apk", Category.Installers, 90),
                finding("sync.log", Category.TempAndLog, 120),
                finding("export.tmp", Category.TempAndLog, 45),
                finding("crash.log", Category.TempAndLog, 1),
                finding("old-exports/", Category.EmptyFolders, 0),
            ),
        selected = setOf("/storage/emulated/0/Download/sync.log"),
    )

@Composable
private fun Shot(
    width: Int = 360,
    height: Int = 800,
    fold: Fold? = null,
    dark: Boolean = false,
    state: JunkState = done,
) {
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    DsTheme(colorScheme = scheme, darkTheme = dark, dynamicColor = false) {
        Surface {
            JunkScanScreen(state, JunkScanActions(), info = AdaptiveInfo.of(width.dp, height.dp, fold), resultAlreadyShown = true)
        }
    }
}

@PreviewTest
@Preview(widthDp = 360, heightDp = 800)
@Composable
fun Result() = Shot()

@PreviewTest
@Preview(widthDp = 360, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun ResultDark() = Shot(dark = true)

@PreviewTest
@Preview(widthDp = 360, heightDp = 1200, fontScale = 2f)
@Composable
fun ResultLargeText() = Shot(height = 1200)

@PreviewTest
@Preview(widthDp = 360, heightDp = 800, locale = "ar")
@Composable
fun ResultRightToLeft() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Shot() }
}

// A simulated half-opened fold across the middle; 160 dpi makes one pixel one dp.
@PreviewTest
@Preview(device = "spec:width=700dp,height=840dp,dpi=160")
@Composable
fun ResultTabletop() {
    Shot(
        width = 700,
        height = 840,
        fold = Fold(IntRect(0, 420, 700, 420), FoldOrientation.Horizontal, halfOpened = true),
    )
}

@PreviewTest
@Preview(widthDp = 360, heightDp = 800)
@Composable
fun Map() = Shot(state = results)

@PreviewTest
@Preview(widthDp = 360, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun MapDark() = Shot(dark = true, state = results)

@PreviewTest
@Preview(widthDp = 360, heightDp = 800, fontScale = 2f)
@Composable
fun MapLargeText() = Shot(state = results)

@PreviewTest
@Preview(widthDp = 360, heightDp = 800, locale = "ar")
@Composable
fun MapRightToLeft() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Shot(state = results) }
}

@PreviewTest
@Preview(widthDp = 360, heightDp = 560)
@Composable
fun MapShort() = Shot(height = 560, state = results)

@PreviewTest
@Preview(device = "spec:width=800dp,height=640dp,dpi=160")
@Composable
fun MapMedium() = Shot(width = 800, height = 640, state = results)

@PreviewTest
@Preview(device = "spec:width=700dp,height=840dp,dpi=160")
@Composable
fun MapTabletop() {
    Shot(
        width = 700,
        height = 840,
        fold = Fold(IntRect(0, 420, 700, 420), FoldOrientation.Horizontal, halfOpened = true),
        state = results,
    )
}
