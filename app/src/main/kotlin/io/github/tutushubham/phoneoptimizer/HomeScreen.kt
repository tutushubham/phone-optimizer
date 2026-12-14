package io.github.tutushubham.phoneoptimizer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.FoldOrientation
import io.github.tutushubham.designsystem.TabletopLayout
import io.github.tutushubham.designsystem.TwoPane
import io.github.tutushubham.designsystem.WidthClass
import io.github.tutushubham.designsystem.rememberAdaptiveInfo
import io.github.tutushubham.feature.FeatureRegistry

private val Gap = 12.dp

/** Home shows the card of each of the registry's entries, in its order, or says that this build has none. */
@Composable
internal fun HomeScreen(
    registry: FeatureRegistry,
    onOpen: (NavKey) -> Unit,
    info: AdaptiveInfo = rememberAdaptiveInfo(),
) {
    val cards =
        registry.entries.map<_, @Composable () -> Unit> { entry ->
            { key(entry.id) { entry.HomeCard { onOpen(entry.route) } } }
        }
    HomeLayout(cards, info)
}

/**
 * The dashboard's layout (docs/screens/home.md, docs/ux-flows.md 6.4). The first two cards are the pair side by
 * side on medium widths and left of a book fold; the first one stays above a tabletop fold.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeLayout(
    cards: List<@Composable () -> Unit>,
    info: AdaptiveInfo,
) {
    Column(Modifier.fillMaxSize()) {
        MediumTopAppBar(
            title = { Text(stringResource(R.string.app_name), modifier = Modifier.semantics { heading() }) },
        )
        val body =
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                )
        val fold = info.fold?.takeIf { it.avoid }
        when {
            cards.isEmpty() -> {
                Text(
                    stringResource(R.string.home_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = body.padding(16.dp),
                )
            }

            fold?.orientation == FoldOrientation.Horizontal -> {
                TabletopLayout(
                    top = { Box(Modifier.padding(horizontal = 16.dp)) { cards.first()() } },
                    bottom = { Stack(cards.drop(1), Modifier.padding(16.dp)) },
                    modifier = body,
                    info = info,
                )
            }

            fold != null -> {
                TwoPane(
                    first = { Stack(cards.take(2)) },
                    second = { Stack(cards.drop(2)) },
                    modifier = body,
                    info = info,
                )
            }

            else -> {
                Grid(cards, info.widthClass, body.verticalScroll(rememberScrollState()).padding(16.dp))
            }
        }
    }
}

@Composable
private fun Stack(
    cards: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Gap)) { cards.forEach { it() } }
}

// Compact: one column. Medium: the first two side by side, the rest full width. Expanded: three columns.
@Composable
private fun Grid(
    cards: List<@Composable () -> Unit>,
    width: WidthClass,
    modifier: Modifier,
) {
    val rows =
        when (width) {
            WidthClass.Compact -> cards.map { listOf(it) }
            WidthClass.Medium -> listOf(cards.take(2)) + cards.drop(2).map { listOf(it) }
            WidthClass.Expanded -> cards.chunked(3)
        }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Gap)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Gap)) {
                row.forEach { card -> Box(Modifier.weight(1f)) { card() } }
                // An unfilled row keeps the column width.
                if (width == WidthClass.Expanded) repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
