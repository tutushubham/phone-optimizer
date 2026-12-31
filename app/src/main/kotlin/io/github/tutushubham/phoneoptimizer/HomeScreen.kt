package io.github.tutushubham.phoneoptimizer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import io.github.tutushubham.access.AccessManager
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.designsystem.FoldOrientation
import io.github.tutushubham.designsystem.ScreenBackground
import io.github.tutushubham.designsystem.TabletopLayout
import io.github.tutushubham.designsystem.TwoPane
import io.github.tutushubham.designsystem.WidthClass
import io.github.tutushubham.designsystem.rememberAdaptiveInfo
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.safety.HistoryStore
import kotlinx.coroutines.flow.emptyFlow
import kotlin.math.roundToInt

private val Gap = 12.dp
private val PairWidth = 300.dp
private const val PAIR_FONT_SCALE = 1.3f

/** Home shows the card of each of the registry's entries, in its order, or says that this build has none. */
@Composable
internal fun HomeScreen(
    registry: FeatureRegistry,
    onOpen: (NavKey) -> Unit,
    onSettings: (() -> Unit)? = null,
    info: AdaptiveInfo = rememberAdaptiveInfo(),
    history: HistoryStore? = null,
    access: AccessManager? = null,
) {
    val entries by remember(history) { history?.entries ?: emptyFlow() }.collectAsState(initial = emptyList())
    val features =
        registry.entries.map<_, @Composable () -> Unit> { entry ->
            { key(entry.id) { entry.HomeCard { onOpen(entry.route) } } }
        }
    val off = access?.let { rememberAccessOff(it) } ?: 0
    // Absent while the log is empty; both are absent in a build with no features.
    val latest = entries.firstOrNull().takeIf { features.isNotEmpty() }
    val cards =
        buildList {
            addAll(features)
            if (off > 0 && features.isNotEmpty()) add { AccessTile(off) { onOpen(PermissionsKey) } }
            if (latest != null) add { LatestActionCard(latest, registry) { onOpen(HistoryKey) } }
        }
    // A build with no features is a bare shell: no rings either.
    val hero: (@Composable () -> Unit)? =
        if (features.isEmpty()) null else ({ HomeHero(rememberHeroFigures()) })
    HomeLayout(cards, info, onSettings, hero)
}

/**
 * The dashboard's layout (docs/screens/home.md, docs/ux-flows.md 6.4). The [hero] leads across the width, is
 * left of a book fold and above a tabletop fold. The first two cards are the pair side by side on medium widths
 * and go with the hero left of a book fold; without a hero the first card stays above a tabletop fold.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeLayout(
    cards: List<@Composable () -> Unit>,
    info: AdaptiveInfo,
    onSettings: (() -> Unit)? = null,
    hero: (@Composable () -> Unit)? = null,
) {
    // Each card is composed once and moved between postures and width classes, so its state comes with it.
    val latest by rememberUpdatedState(cards)
    // Remembered per position: the latest-action card arriving at the end leaves the others' state alone.
    val moved = List(cards.size) { index -> key(index) { remember { movableContentOf { latest[index]() } } } }
    val latestHero by rememberUpdatedState(hero)
    val movedHero = remember(hero == null) { if (hero == null) null else movableContentOf { latestHero?.invoke() } }
    // Held here, so the column is where it was after a fold and unfold.
    val scroll = rememberScrollState()
    ScreenBackground(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            val tabletop = info.fold?.takeIf { it.avoid && it.orientation == FoldOrientation.Horizontal }
            HomeBar(onSettings, short = tabletop != null)
            // Where the body starts in the window, to know the room above a tabletop fold.
            var bodyTop by remember { mutableIntStateOf(0) }
            val margin = with(LocalDensity.current) { DsTokens.spacing.m.roundToPx() }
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
                        top = {
                            val room = fold.bounds.top - margin - bodyTop
                            // Never at large text: shrinking would undo the size the user asked for, so it scrolls instead (H5).
                            val shrink = movedHero != null && LocalDensity.current.fontScale <= 1f
                            val fit = Modifier.fitHeight { if (shrink) room else 0 }
                            Box(fit.padding(horizontal = 16.dp)) { (movedHero ?: moved.first())() }
                        },
                        bottom = {
                            val below = Modifier.padding(16.dp)
                            // Without a hero the first card is above the fold, and no pair is left.
                            if (movedHero == null) {
                                Column(below, verticalArrangement = Arrangement.spacedBy(Gap)) { moved.drop(1).forEach { it() } }
                            } else {
                                Stack(moved, below)
                            }
                        },
                        modifier = body.onGloballyPositioned { bodyTop = it.positionInWindow().y.roundToInt() },
                        info = info,
                    )
                }

                fold != null -> {
                    TwoPane(
                        first = { Stack(moved.take(2), leading = movedHero) },
                        second = { Column(verticalArrangement = Arrangement.spacedBy(Gap)) { moved.drop(2).forEach { it() } } },
                        modifier = body,
                        info = info,
                    )
                }

                else -> {
                    Column(body.verticalScroll(scroll).padding(16.dp), verticalArrangement = Arrangement.spacedBy(Gap)) {
                        movedHero?.invoke()
                        Grid(moved, info.widthClass, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

// Short above a tabletop fold, where every dp of the top half is the hero's.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeBar(
    onSettings: (() -> Unit)?,
    short: Boolean,
) {
    val title: @Composable () -> Unit = {
        Text(stringResource(R.string.app_name), modifier = Modifier.semantics { heading() })
    }
    val actions: @Composable RowScope.() -> Unit = {
        onSettings?.let { TextButton(onClick = it) { Text(stringResource(R.string.home_settings)) } }
    }
    if (short) {
        TopAppBar(title, actions = actions, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
    } else {
        MediumTopAppBar(title, actions = actions, colors = TopAppBarDefaults.mediumTopAppBarColors(containerColor = Color.Transparent))
    }
}

@Composable
private fun Stack(
    cards: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Gap)) {
        leading?.invoke()
        Pair(cards.take(2))
        cards.drop(2).forEach { it() }
    }
}

// Side by side where each gets a readable width, as equal in height; else one above the other.
@Composable
private fun Pair(cards: List<@Composable () -> Unit>) {
    val large = LocalDensity.current.fontScale > PAIR_FONT_SCALE
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (cards.size < 2 || large || maxWidth < PairWidth) {
            Column(verticalArrangement = Arrangement.spacedBy(Gap)) { cards.forEach { it() } }
        } else {
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Gap)) {
                cards.forEach { card -> Box(Modifier.weight(1f).fillMaxHeight()) { card() } }
            }
        }
    }
}

// One column under the pair; expanded: three columns.
@Composable
private fun Grid(
    cards: List<@Composable () -> Unit>,
    width: WidthClass,
    modifier: Modifier,
) {
    if (width != WidthClass.Expanded) {
        Stack(cards, modifier)
        return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Gap)) {
        cards.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Gap)) {
                row.forEach { card -> Box(Modifier.weight(1f)) { card() } }
                // An unfilled row keeps the column width.
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
