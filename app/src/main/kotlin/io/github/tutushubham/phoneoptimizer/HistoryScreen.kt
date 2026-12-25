package io.github.tutushubham.phoneoptimizer

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.FoldOrientation
import io.github.tutushubham.designsystem.TabletopLayout
import io.github.tutushubham.designsystem.TwoPane
import io.github.tutushubham.designsystem.WidthClass
import io.github.tutushubham.designsystem.rememberAdaptiveInfo
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.HistoryEntry
import io.github.tutushubham.model.Source
import io.github.tutushubham.safety.HistoryStore
import io.github.tutushubham.scan.formatBytes
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date

/** The local action log (X10, docs/screens/history.md). */
@Composable
internal fun HistoryRoute(
    history: HistoryStore,
    registry: FeatureRegistry,
    info: AdaptiveInfo = rememberAdaptiveInfo(),
) {
    // Null until the file is read, so a full log never flashes the empty state.
    val entries by remember(history) { history.entries }.collectAsState(initial = null)
    entries?.let { HistoryContent(it, registry, info) }
}

private val HistoryEntry.id: String get() = "${feature.value}@${timestamp.toEpochMilli()}"

@Composable
internal fun HistoryContent(
    entries: List<HistoryEntry>,
    registry: FeatureRegistry,
    info: AdaptiveInfo = rememberAdaptiveInfo(),
) {
    // Both survive a fold, a rotation and process death.
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val scroll = rememberLazyListState()
    if (entries.isEmpty()) {
        Text(
            stringResource(R.string.history_empty),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(16.dp),
        )
        return
    }
    // Chips only for features this build has, and only those with something to show.
    val chips = registry.entries.filter { feature -> feature.id.value == filter || entries.any { it.feature == feature.id } }
    val shown = entries.filter { filter == null || it.feature.value == filter }
    val open = shown.firstOrNull { it.id == selected }
    val list: @Composable () -> Unit = {
        EntryList(
            shown,
            registry,
            scroll,
            open?.id,
            onOpen = { selected = it },
            chips = {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(filter == null, { filter = null }, { Text(stringResource(R.string.history_filter_all)) })
                    chips.forEach { feature ->
                        FilterChip(
                            filter == feature.id.value,
                            { filter = feature.id.value },
                            { Text(stringResource(feature.title)) },
                        )
                    }
                }
            },
        )
    }
    // [modifier] scrolls the detail where no layout around it does; TabletopLayout's top must not scroll itself.
    val detail: @Composable (Modifier) -> Unit = { modifier ->
        if (open == null) {
            Text(stringResource(R.string.history_pick), modifier = Modifier.padding(16.dp))
        } else {
            key(open.id) { EntryDetail(open, registry, modifier) }
        }
    }
    val fold = info.fold?.takeIf { it.avoid }
    when {
        fold?.orientation == FoldOrientation.Horizontal -> {
            TabletopLayout({ detail(Modifier) }, list, Modifier.fillMaxSize(), info, scrollBottom = false)
        }

        fold != null || info.widthClass != WidthClass.Compact -> {
            TwoPane(
                list,
                { detail(Modifier.verticalScroll(rememberScrollState())) },
                Modifier.fillMaxSize(),
                info,
                scrollPanes = false,
            )
        }

        open != null -> {
            BackHandler { selected = null }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                TextButton(onClick = { selected = null }, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(stringResource(R.string.history_back))
                }
                EntryDetail(open, registry)
            }
        }

        else -> {
            list()
        }
    }
}

@Composable
private fun EntryList(
    entries: List<HistoryEntry>,
    registry: FeatureRegistry,
    state: LazyListState,
    selected: String?,
    onOpen: (String) -> Unit,
    chips: @Composable () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val days = entries.groupBy { it.timestamp.atZone(zone).toLocalDate() }
    LazyColumn(Modifier.fillMaxSize(), state = state) {
        item(key = "retention") {
            Text(
                stringResource(R.string.history_retention),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        item(key = "chips") { chips() }
        days.forEach { (day, ofDay) ->
            item(key = day.toString()) {
                Text(
                    dayText(ofDay.first()),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(16.dp).semantics { heading() },
                )
            }
            items(ofDay) { entry ->
                EntryRow(entry, registry, Modifier.selectable(entry.id == selected) { onOpen(entry.id) })
            }
        }
    }
}

/** One focus target: title, result, day and time. */
@Composable
private fun EntryRow(
    entry: HistoryEntry,
    registry: FeatureRegistry,
    modifier: Modifier,
) {
    val time = timeText(entry)
    val spoken = "${dayText(entry)}, $time"
    ListItem(
        headlineContent = { Text(titleText(entry, registry)) },
        supportingContent = {
            Column {
                Text(resultText(entry))
                Text(time, Modifier.semantics { contentDescription = spoken })
            }
        },
        leadingContent = registry[entry.feature]?.let { { Icon(painterResource(it.icon), contentDescription = null) } },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
        modifier = modifier,
    )
}

@Composable
private fun EntryDetail(
    entry: HistoryEntry,
    registry: FeatureRegistry,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            titleText(entry, registry),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text("${dayText(entry)}, ${timeText(entry)}")
        Text(stringResource(R.string.history_status, statusText(entry.result.status)))
        if (entry.result.count > 0) {
            Text(pluralStringResource(R.plurals.history_count, entry.result.count, entry.result.count))
        }
        measuredText(entry)?.let { Text(it) }
    }
}

/** The newest entry, on Home. */
@Composable
internal fun LatestActionCard(
    entry: HistoryEntry,
    registry: FeatureRegistry,
    onOpen: () -> Unit,
) {
    OutlinedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.history_latest), style = MaterialTheme.typography.titleMedium)
            Text(titleText(entry, registry))
            Text(resultText(entry))
            Text("${dayText(entry)}, ${timeText(entry)}")
        }
    }
}

// An entry of a feature this build no longer has is still listed.
@Composable
private fun titleText(
    entry: HistoryEntry,
    registry: FeatureRegistry,
): String = stringResource(registry[entry.feature]?.title ?: R.string.history_other)

@Composable
private fun statusText(status: ActionStatus): String =
    stringResource(
        when (status) {
            ActionStatus.Done -> R.string.history_done
            ActionStatus.Partial -> R.string.history_partial
            ActionStatus.Interrupted -> R.string.history_interrupted
            ActionStatus.Cancelled -> R.string.history_cancelled
            ActionStatus.Undone -> R.string.history_restored
            ActionStatus.Unverified -> R.string.history_unverified
        },
    )

// The log keeps no unit: every value is the bytes an action freed (docs/screens/history.md).
@Composable
private fun measuredText(entry: HistoryEntry): String? {
    val measured = entry.result.measured?.takeIf { it.value >= 0 } ?: return null
    val text = if (measured.source == Source.Measured) R.string.history_measured else R.string.history_reported
    return stringResource(text, formatBytes(measured.value, LocalConfiguration.current.locales[0]))
}

// The log keeps no total, so an interrupted entry says how many were done, not "of how many".
@Composable
private fun resultText(entry: HistoryEntry): String {
    val result = entry.result
    val count = pluralStringResource(R.plurals.history_count, result.count, result.count)
    val value =
        measuredText(entry) ?: stringResource(R.string.history_unmeasured)
    // A count of 0 is an action that cannot say how many, so none is printed.
    if (result.count == 0) {
        return when (result.status) {
            ActionStatus.Done -> value
            ActionStatus.Partial -> "${statusText(result.status)}: $value"
            else -> statusText(result.status)
        }
    }
    // An unverified count is what was confirmed; the action may have done more.
    return when (result.status) {
        ActionStatus.Done -> "$count, $value"
        ActionStatus.Partial -> "${statusText(result.status)}: $count, $value"
        ActionStatus.Interrupted -> "${statusText(result.status)}: $count"
        ActionStatus.Cancelled, ActionStatus.Undone -> statusText(result.status)
        ActionStatus.Unverified -> stringResource(R.string.history_unverified_result, count)
    }
}

@Composable
private fun dayText(entry: HistoryEntry): String {
    val locale = LocalConfiguration.current.locales[0]
    return DateTimeFormatter
        .ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(locale)
        .format(entry.timestamp.atZone(ZoneId.systemDefault()))
}

@Composable
private fun timeText(entry: HistoryEntry): String = DateFormat.getTimeFormat(LocalContext.current).format(Date.from(entry.timestamp))
