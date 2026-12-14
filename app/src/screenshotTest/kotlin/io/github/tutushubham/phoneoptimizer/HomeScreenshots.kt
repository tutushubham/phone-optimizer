package io.github.tutushubham.phoneoptimizer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.designsystem.Fold
import io.github.tutushubham.designsystem.FoldOrientation

// The layout with stand-in cards: the real cards read the phone, so each feature module shows its own.
@Composable
private fun Shot(
    width: Int = 360,
    height: Int = 800,
    fold: Fold? = null,
) {
    val cards =
        listOf("Battery", "Memory", "Shortcuts", "Cache helper").map<String, @Composable () -> Unit> { name ->
            {
                Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                    Column(Modifier.padding(16.dp)) {
                        Text(name, style = MaterialTheme.typography.titleMedium)
                        Text("Stand-in card", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    DsTheme(colorScheme = lightColorScheme(), darkTheme = false, dynamicColor = false) {
        Surface { HomeLayout(cards, AdaptiveInfo.of(width.dp, height.dp, fold)) }
    }
}

@PreviewTest
@Preview(widthDp = 360, heightDp = 800)
@Composable
fun Closed() = Shot()

@PreviewTest
@Preview(widthDp = 360, heightDp = 800, fontScale = 2f)
@Composable
fun ClosedLargeText() = Shot()

@PreviewTest
@Preview(widthDp = 700, heightDp = 840)
@Composable
fun FlatMedium() = Shot(width = 700, height = 840)

@PreviewTest
@Preview(widthDp = 840, heightDp = 900, fontScale = 2f)
@Composable
fun FlatExpandedLargeText() = Shot(width = 840, height = 900)

// Simulated half-opened folds; 160 dpi makes one pixel one dp.
@PreviewTest
@Preview(device = "spec:width=700dp,height=840dp,dpi=160")
@Composable
fun Book() {
    Shot(700, 840, Fold(IntRect(350, 0, 350, 840), FoldOrientation.Vertical, halfOpened = true))
}

@PreviewTest
@Preview(device = "spec:width=700dp,height=840dp,dpi=160")
@Composable
fun Tabletop() {
    Shot(700, 840, Fold(IntRect(0, 420, 700, 420), FoldOrientation.Horizontal, halfOpened = true))
}
