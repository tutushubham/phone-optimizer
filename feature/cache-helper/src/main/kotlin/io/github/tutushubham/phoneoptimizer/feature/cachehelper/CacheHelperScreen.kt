package io.github.tutushubham.phoneoptimizer.feature.cachehelper

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.CardState
import io.github.tutushubham.designsystem.Posture
import io.github.tutushubham.designsystem.StateCard
import io.github.tutushubham.designsystem.TabletopLayout
import io.github.tutushubham.designsystem.TwoPane
import io.github.tutushubham.designsystem.WidthClass
import io.github.tutushubham.designsystem.rememberAdaptiveInfo
import kotlinx.coroutines.delay

private const val LOADING_DELAY_MILLIS = 400L

internal enum class Sizes { Granted, Needed, Unavailable }

internal class CacheHelperActions(
    val onState: (CacheHelperState) -> Unit = {},
    val onAllow: () -> Unit = {},
    val onStart: () -> Unit = {},
    val onOpen: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onSkip: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onStop: () -> Unit = {},
)

/** F4: one pane on a phone (the queue takes it over), list and queue side by side from medium width. */
@Composable
internal fun CacheHelperScreen(
    apps: List<AppRow>?,
    state: CacheHelperState,
    sizes: Sizes,
    actions: CacheHelperActions,
    openFailed: String? = null,
    info: AdaptiveInfo = rememberAdaptiveInfo(),
    icon: @Composable (String) -> Unit = {},
) {
    val screen = Modifier.fillMaxSize().safeDrawingPadding()
    if (apps == null) {
        Loading(screen)
        return
    }
    val list: @Composable (Modifier) -> Unit = { AppList(apps, state, sizes, actions, icon, it) }
    val side: @Composable (Modifier) -> Unit = { modifier ->
        val queue = state.queue
        if (queue == null) {
            StartBar(state, actions, modifier)
        } else {
            // In tabletop the top half already holds the title and the instruction.
            QueuePane(apps, queue, actions, openFailed, modifier, intro = info.posture != Posture.Tabletop)
        }
    }
    when {
        info.posture == Posture.Tabletop -> {
            TabletopLayout(
                top = {
                    Column(Modifier.padding(16.dp)) {
                        Title()
                        Text(stringResource(R.string.cache_selected, state.selected.size))
                        val instruction = if (state.queue == null) R.string.cache_promise else R.string.cache_instruction
                        Text(stringResource(instruction))
                    }
                },
                bottom = {
                    if (state.queue == null) {
                        Column(Modifier.fillMaxSize()) {
                            list(Modifier.weight(1f))
                            side(Modifier)
                        }
                    } else {
                        side(Modifier.fillMaxSize())
                    }
                },
                modifier = screen,
                info = info,
                scrollBottom = false,
            )
        }

        info.widthClass != WidthClass.Compact -> {
            TwoPane(
                first = { list(Modifier.fillMaxSize()) },
                second = { side(Modifier.fillMaxSize()) },
                modifier = screen,
                info = info,
                scrollPanes = false,
            )
        }

        state.queue != null -> {
            side(screen)
        }

        else -> {
            Column(screen) {
                list(Modifier.weight(1f))
                side(Modifier)
            }
        }
    }
}

@Composable
private fun Title() {
    Text(
        stringResource(R.string.cache_title),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun Loading(modifier: Modifier) {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LOADING_DELAY_MILLIS)
        slow = true
    }
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Title()
        if (slow) {
            Text(stringResource(R.string.cache_loading))
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}

// Everything above the rows scrolls with them, so 200% text on a short window still reaches every app.
@Composable
private fun AppList(
    apps: List<AppRow>,
    state: CacheHelperState,
    sizes: Sizes,
    actions: CacheHelperActions,
    icon: @Composable (String) -> Unit,
    modifier: Modifier,
) {
    val hasSizes = sizes == Sizes.Granted && apps.any { it.cacheBytes != null }
    val rows = visibleApps(apps, state.query, state.bySize && hasSizes)
    LazyColumn(modifier.fillMaxWidth()) {
        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Title()
                Text(stringResource(R.string.cache_promise))
                if (sizes != Sizes.Granted) AccessBanner(sizes, actions.onAllow)
                OutlinedTextField(
                    value = state.query,
                    onValueChange = { actions.onState(state.copy(query = it)) },
                    label = { Text(stringResource(R.string.cache_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (hasSizes) SortChoice(state.bySize) { actions.onState(state.copy(bySize = it)) }
                if (rows.isEmpty()) Text(stringResource(R.string.cache_no_match))
            }
        }
        items(rows, key = { it.packageName }) { app ->
            AppListRow(
                app = app,
                checked = app.packageName in state.selected,
                enabled = state.queue == null,
                showSize = hasSizes,
                onToggle = { actions.onState(state.toggle(app.packageName)) },
                icon = icon,
            )
        }
    }
}

@Composable
private fun AccessBanner(
    sizes: Sizes,
    onAllow: () -> Unit,
) {
    val failed = sizes == Sizes.Unavailable
    StateCard(
        state = if (failed) CardState.Unavailable else CardState.Needed,
        title = { Text(stringResource(R.string.cache_access_title)) },
        body = {
            Text(stringResource(if (failed) R.string.cache_access_failed else R.string.cache_access_body))
        },
        actions = {
            if (!failed) TextButton(onClick = onAllow) { Text(stringResource(R.string.cache_access_allow)) }
        },
    )
}

@Composable
private fun SortChoice(
    bySize: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val choices = listOf(false to R.string.cache_sort_name, true to R.string.cache_sort_size)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        choices.forEachIndexed { index, (size, label) ->
            SegmentedButton(
                selected = bySize == size,
                onClick = { onChange(size) },
                shape = SegmentedButtonDefaults.itemShape(index, choices.size),
            ) { Text(stringResource(label)) }
        }
    }
}

// One target per row: the node that toggles also holds the app's name and size.
@Composable
private fun AppListRow(
    app: AppRow,
    checked: Boolean,
    enabled: Boolean,
    showSize: Boolean,
    onToggle: () -> Unit,
    icon: @Composable (String) -> Unit,
) {
    val context = LocalContext.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        icon(app.packageName)
        Column(Modifier.weight(1f)) {
            Text(app.label, style = MaterialTheme.typography.bodyLarge)
            val bytes = app.cacheBytes
            if (showSize && bytes != null) {
                Text(
                    stringResource(R.string.cache_size_reported, Formatter.formatShortFileSize(context, bytes)),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun StartBar(
    state: CacheHelperState,
    actions: CacheHelperActions,
    modifier: Modifier,
) {
    Column(modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val count = state.selected.size
        Text(
            if (count == 0) {
                stringResource(R.string.cache_select_hint)
            } else {
                stringResource(R.string.cache_selected, count)
            },
        )
        Button(onClick = actions.onStart, enabled = count > 0, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.cache_start))
        }
    }
}

// The text scrolls, the buttons stay put.
@Composable
private fun QueuePane(
    apps: List<AppRow>,
    queue: GuidedQueue,
    actions: CacheHelperActions,
    openFailed: String?,
    modifier: Modifier,
    intro: Boolean,
) {
    val context = LocalContext.current
    val labels = apps.associate { it.packageName to it.label }

    fun label(packageName: String) = labels[packageName] ?: packageName

    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (intro) Title()
            val current = queue.current
            val headline =
                if (current == null) {
                    stringResource(R.string.cache_done, queue.opened.size, queue.apps.size)
                } else {
                    stringResource(R.string.cache_position, queue.position + 1, queue.apps.size, label(current))
                }
            Text(
                headline,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (queue.removed > 0) Text(stringResource(R.string.cache_removed))
            if (current != null) {
                LinearProgressIndicator(
                    progress = { (queue.position + 1f) / queue.apps.size },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (intro) Text(stringResource(R.string.cache_instruction))
                if (openFailed == current) {
                    Text(
                        stringResource(R.string.cache_open_failed, label(current)),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            } else {
                val now = apps.associate { it.packageName to it.cacheBytes }
                queue.apps.filter { it in queue.opened }.forEach { packageName ->
                    val before = queue.before[packageName]
                    val after = now[packageName]
                    if (before != null && after != null) {
                        Text(
                            stringResource(
                                R.string.cache_measured,
                                label(packageName),
                                Formatter.formatShortFileSize(context, before),
                                Formatter.formatShortFileSize(context, after),
                            ),
                        )
                    }
                }
            }
        }
        if (queue.done) {
            Button(onClick = actions.onStop, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.cache_finish))
            }
        } else {
            Button(onClick = actions.onNext, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.cache_next))
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = actions.onOpen) { Text(stringResource(R.string.cache_open)) }
                OutlinedButton(onClick = actions.onSkip) { Text(stringResource(R.string.cache_skip)) }
                if (queue.position > 0) {
                    OutlinedButton(onClick = actions.onPrevious) { Text(stringResource(R.string.cache_previous)) }
                }
                TextButton(onClick = actions.onStop) { Text(stringResource(R.string.cache_stop)) }
            }
        }
    }
}
