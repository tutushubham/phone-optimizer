package io.github.tutushubham.phoneoptimizer.feature.cachehelper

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

private val apps =
    listOf(
        AppRow("a", "Camera", system = false, cacheBytes = 48_000_000),
        AppRow("b", "Maps", system = false, cacheBytes = 312_000_000),
        AppRow("c", "A browser with a very long application name", system = false, cacheBytes = 96_000_000),
        AppRow("d", "Settings", system = true, cacheBytes = null),
    )
private val picked = CacheHelperState(selected = listOf("b", "a"))
private val running = picked.copy(queue = GuidedQueue(listOf("b", "a"), position = 1, opened = setOf("b")))

@Composable
private fun Shot(
    state: CacheHelperState = picked,
    sizes: Sizes = Sizes.Granted,
    width: Int = 360,
    height: Int = 800,
    fold: Fold? = null,
    dark: Boolean = false,
    direction: LayoutDirection = LayoutDirection.Ltr,
) {
    DsTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Surface {
                CacheHelperScreen(
                    apps = if (sizes == Sizes.Granted) apps else apps.map { it.copy(cacheBytes = null) },
                    state = state,
                    sizes = sizes,
                    actions = CacheHelperActions(),
                    info = AdaptiveInfo.of(width.dp, height.dp, fold),
                )
            }
        }
    }
}

@PreviewTest
@Preview(widthDp = 360, heightDp = 800)
@Composable
fun CompactList() = Shot()

@PreviewTest
@Preview(widthDp = 360, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun CompactNoAccessDark() = Shot(CacheHelperState(), Sizes.Needed, dark = true)

@PreviewTest
@Preview(widthDp = 360, heightDp = 640, fontScale = 2f)
@Composable
fun CompactQueueLargeFont() = Shot(running, height = 640)

@PreviewTest
@Preview(widthDp = 800, heightDp = 900)
@Composable
fun MediumQueueRtl() = Shot(running, width = 800, height = 900, direction = LayoutDirection.Rtl)

@PreviewTest
@Preview(widthDp = 1100, heightDp = 700)
@Composable
fun ExpandedList() = Shot(width = 1100, height = 700)

@PreviewTest
@Preview(widthDp = 700, heightDp = 800)
@Composable
fun TabletopQueue() =
    Shot(
        running,
        width = 700,
        height = 800,
        fold = Fold(IntRect(0, 1050, 1838, 1050), FoldOrientation.Horizontal, halfOpened = true),
    )
