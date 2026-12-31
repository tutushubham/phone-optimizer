package io.github.tutushubham.phoneoptimizer.advanced.junkscan

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.CardState
import io.github.tutushubham.designsystem.ConfirmSheet
import io.github.tutushubham.designsystem.ConfirmSheetContent
import io.github.tutushubham.designsystem.FoldOrientation
import io.github.tutushubham.designsystem.ScreenBackground
import io.github.tutushubham.designsystem.SelectableGroup
import io.github.tutushubham.designsystem.SelectableItem
import io.github.tutushubham.designsystem.SelectableList
import io.github.tutushubham.designsystem.StateCard
import io.github.tutushubham.designsystem.TabletopLayout
import io.github.tutushubham.designsystem.Treemap
import io.github.tutushubham.designsystem.TreemapItem
import io.github.tutushubham.designsystem.TreemapState
import io.github.tutushubham.designsystem.TwoPane
import io.github.tutushubham.designsystem.WidthClass
import io.github.tutushubham.designsystem.rememberAdaptiveInfo
import io.github.tutushubham.designsystem.rememberTreemapState
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.safety.Preview
import io.github.tutushubham.scan.formatBytes
import kotlinx.coroutines.delay

private const val ANNOUNCE_EVERY_MILLIS = 5_000L
internal const val READ_MILLIS = 700L

/** Above this the map would be rows only, so the list is shown and there is nothing to switch to. */
private const val MAP_MAX_FONT_SCALE = 1.3f

internal class JunkScanActions(
    val onAllow: () -> Unit = {},
    val onPick: () -> Unit = {},
    val onScan: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onSelect: (Set<String>) -> Unit = {},
    val onReview: () -> Unit = {},
    val onDismiss: () -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onStop: () -> Unit = {},
)

/** F9, docs/screens/junk-scan.md: list and controls stacked on a phone, side by side from medium width, split at a fold. */
@Composable
internal fun JunkScanScreen(
    state: JunkState,
    actions: JunkScanActions,
    pickFailed: Boolean = false,
    info: AdaptiveInfo = rememberAdaptiveInfo(),
    resultAlreadyShown: Boolean = false,
) {
    // Held above the layout choice: the result moment plays once, also across rotation and fold changes.
    var played by rememberSaveable { mutableStateOf(resultAlreadyShown) }
    LaunchedEffect(state.phase) { if (state.phase != Phase.Done) played = false }
    val screen = Modifier.fillMaxSize().safeDrawingPadding()
    val scroll = rememberLazyListState()
    val map = rememberTreemapState()
    var asList by rememberSaveable { mutableStateOf(false) }
    // A new scan starts at the top of the map.
    LaunchedEffect(state.phase) { if (state.phase == Phase.Scanning) while (map.zoomedIn) map.zoomOut() }
    val canMap = LocalDensity.current.fontScale <= MAP_MAX_FONT_SCALE
    val showMap = canMap && !asList
    val hasList = state.findings.isNotEmpty() && (state.phase == Phase.Results || state.phase == Phase.Deleting)
    val head: @Composable () -> Unit = { Head(state, played, { played = true }, Modifier.padding(16.dp)) }
    val list: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier) {
            if (canMap) {
                TextButton(onClick = { asList = !asList }, modifier = Modifier.align(Alignment.End).padding(horizontal = 8.dp)) {
                    Text(stringResource(if (asList) R.string.junk_show_map else R.string.junk_show_list))
                }
            }
            val rest = Modifier.weight(1f).fillMaxWidth()
            if (showMap) FindingMap(state, actions, map, rest) else FindingList(state, actions, scroll, rest)
        }
    }
    BackHandler(enabled = hasList && showMap && map.zoomedIn && state.preview == null) { map.zoomOut() }
    val fold = info.fold?.takeIf { it.avoid }
    val split = fold != null || info.widthClass != WidthClass.Compact
    val side: @Composable () -> Unit = {
        val preview = state.preview
        if (split && preview != null) {
            // In the pane, so the question never crosses the fold.
            Confirm(preview, state, actions.onConfirm) { verb, summary, notAffected, undo, onConfirm ->
                ConfirmSheetContent(verb, summary, onConfirm, actions.onDismiss, notAffected = notAffected, undoNote = undo)
            }
        } else {
            Controls(state, actions, pickFailed, showMap, Modifier.padding(16.dp))
        }
    }
    ScreenBackground(Modifier.fillMaxSize()) {
        when {
            fold?.orientation == FoldOrientation.Horizontal -> {
                TabletopLayout(
                    top = head,
                    bottom = {
                        if (hasList && state.preview == null) {
                            Column(Modifier.fillMaxSize()) {
                                list(Modifier.weight(1f))
                                side()
                            }
                        } else {
                            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { side() }
                        }
                    },
                    modifier = screen,
                    info = info,
                    scrollBottom = false,
                )
            }

            split -> {
                TwoPane(
                    first = { if (hasList) list(Modifier.fillMaxSize()) else Scrolling { head() } },
                    second = {
                        Scrolling {
                            if (hasList) head()
                            side()
                        }
                    },
                    modifier = screen,
                    info = info,
                    scrollPanes = false,
                )
            }

            hasList -> {
                Column(screen) {
                    head()
                    list(Modifier.weight(1f))
                    side()
                }
            }

            else -> {
                Column(screen.verticalScroll(rememberScrollState())) {
                    head()
                    side()
                }
            }
        }
    }
    if (!split) {
        state.preview?.let { preview ->
            Confirm(preview, state, actions.onConfirm) { verb, summary, notAffected, undo, onConfirm ->
                ConfirmSheet(verb, summary, onConfirm, actions.onDismiss, notAffected = notAffected, undoNote = undo)
            }
        }
    }
}

@Composable
private fun Scrolling(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { content() }
}

/**
 * The question. In a pane its button can be where `Review` was, so the tap that opened it must not answer it too:
 * an answer counts only once the question has been on screen for [READ_MILLIS]. An earlier one starts the wait again.
 */
@Composable
private fun Confirm(
    preview: Preview,
    state: JunkState,
    onConfirm: () -> Unit,
    sheet: @Composable (verb: String, summary: List<String>, notAffected: String, undo: String, onConfirm: () -> Unit) -> Unit,
) {
    var early by remember(preview) { mutableIntStateOf(0) }
    var readable by remember(preview, early) { mutableStateOf(false) }
    LaunchedEffect(preview, early) {
        withFrameNanos {}
        delay(READ_MILLIS)
        readable = true
    }
    val count = preview.keys.size
    val folders = preview.keys.count { it.endsWith("/") }
    // The sheet takes one answer and then disables its button: a new one after an early tap.
    key(early) {
        sheet(
            pluralStringResource(R.plurals.junk_confirm_verb, count, count),
            listOfNotNull(
                pluralStringResource(
                    R.plurals.junk_confirm_files,
                    count - folders,
                    count - folders,
                    formatBytes(state.bytesOf(preview.keys)),
                ).takeIf { count > folders },
                pluralStringResource(R.plurals.junk_confirm_folders, folders, folders).takeIf { folders > 0 },
            ),
            stringResource(R.string.junk_confirm_not_affected),
            stringResource(R.string.junk_confirm_undo),
            { if (readable) onConfirm() else early++ },
        )
    }
}

@Composable
private fun scannedName(scope: ScanScope): String =
    when (scope) {
        ScanScope.AllFiles -> stringResource(R.string.junk_scanned_all)
        ScanScope.OwnCache -> stringResource(R.string.junk_scanned_own)
        is ScanScope.Folder -> stringResource(R.string.junk_scanned_folder, scope.path)
    }

/** The title and where the screen stands: the scope, or what the scan found. */
@Composable
private fun Head(
    state: JunkState,
    played: Boolean,
    onPlayed: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.junk_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        when (state.phase) {
            Phase.Idle -> {
                Text(
                    when (val scope = state.scope) {
                        ScanScope.AllFiles -> stringResource(R.string.junk_scope_all)
                        ScanScope.OwnCache -> stringResource(R.string.junk_scope_own)
                        is ScanScope.Folder -> stringResource(R.string.junk_scope_folder, scope.path)
                    },
                )
                NotSearched(state.scope)
            }

            Phase.Scanning -> {
                Counter(stringResource(R.string.junk_progress, state.checked, state.found))
            }

            Phase.Results -> {
                val polite = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                val where = scannedName(state.scanned)
                Text(
                    if (state.findings.isEmpty()) {
                        stringResource(R.string.junk_none, where)
                    } else {
                        stringResource(R.string.junk_results, where, state.findings.size)
                    },
                    polite,
                )
                when (state.end) {
                    ScanEnd.Complete -> Unit
                    ScanEnd.Cancelled -> Text(stringResource(R.string.junk_end_cancelled))
                    ScanEnd.AccessLost -> Text(stringResource(R.string.junk_end_access))
                    ScanEnd.Failed -> Text(stringResource(R.string.junk_end_failed))
                }
                if (state.unreadable > 0) Text(pluralStringResource(R.plurals.junk_unreadable, state.unreadable, state.unreadable))
                // With a list this is its last line.
                if (state.findings.isEmpty()) NotSearched(state.scanned)
            }

            Phase.Deleting -> {
                val deletion = state.deletion ?: return@Column
                Counter(stringResource(R.string.junk_deleting, deletion.handled, deletion.total))
                LinearProgressIndicator(
                    progress = { deletion.handled.toFloat() / deletion.total },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Phase.Done -> {
                state.deletion?.let {
                    DoneSummary(it)
                    ResultMoment(it, played, onPlayed)
                }
            }
        }
    }
}

@Composable
private fun NotSearched(scope: ScanScope) {
    val text = if (scope == ScanScope.AllFiles) R.string.junk_not_searched_all else R.string.junk_not_searched_limited
    Text(stringResource(text), style = MaterialTheme.typography.bodySmall)
}

/** A changing count: seen at once, read out at most every five seconds. */
@Composable
private fun Counter(value: String) {
    val latest by rememberUpdatedState(value)
    var spoken by remember { mutableStateOf(value) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(ANNOUNCE_EVERY_MILLIS)
            spoken = latest
        }
    }
    Text(
        value,
        Modifier.clearAndSetSemantics {
            text = AnnotatedString(spoken)
            liveRegion = LiveRegionMode.Polite
        },
    )
}

@Composable
private fun DoneSummary(deletion: Deletion) {
    val freed = deletion.freedBytes
    val summary =
        when {
            deletion.broken -> stringResource(R.string.junk_done_broken)
            freed != null -> stringResource(R.string.junk_done_measured, deletion.deleted, deletion.total, formatBytes(freed))
            else -> stringResource(R.string.junk_done_unmeasured, deletion.deleted, deletion.total)
        }
    Text(summary, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    val skipped = deletion.total - deletion.handled
    if (skipped > 0 && !deletion.broken) Text(stringResource(R.string.junk_done_skipped, skipped))
}

private const val MAX_FAILURES_SHOWN = 100

@Composable
private fun Failures(deletion: Deletion) {
    if (deletion.failures.isEmpty()) return
    Text(stringResource(R.string.junk_done_failed, deletion.failures.size))
    SelectionContainer {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            deletion.failures.take(MAX_FAILURES_SHOWN).forEach { (key, failure) ->
                val reason =
                    when (failure) {
                        DeleteFailure.Protected -> R.string.junk_failure_protected
                        DeleteFailure.AccessOff -> R.string.junk_failure_access
                        DeleteFailure.Changed -> R.string.junk_failure_changed
                        DeleteFailure.Gone -> R.string.junk_failure_gone
                        DeleteFailure.Failed -> R.string.junk_failure_failed
                    }
                Text(stringResource(R.string.junk_failure, key, stringResource(reason)), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun categoryTitles(): Map<Category, String> =
    mapOf(
        Category.OwnCache to stringResource(R.string.junk_category_own_cache),
        Category.EmptyFolders to stringResource(R.string.junk_category_empty),
        Category.TempAndLog to stringResource(R.string.junk_category_temp),
        Category.Installers to stringResource(R.string.junk_category_installers),
    )

/** The same findings and selection as [FindingList], with area in proportion to the size the scan read. */
@Composable
private fun FindingMap(
    state: JunkState,
    actions: JunkScanActions,
    map: TreemapState,
    modifier: Modifier,
) {
    val titles = categoryTitles()
    val resources = LocalResources.current
    val items =
        remember(state.findings, titles, resources) {
            Category.entries.mapNotNull { category ->
                val found = state.findings.filter { it.category == category }
                if (found.isEmpty()) return@mapNotNull null
                val bytes = found.sumOf { it.sizeBytes }
                val folders = category == Category.EmptyFolders
                val count = found.size
                TreemapItem(
                    id = category.name,
                    label = titles.getValue(category),
                    value = bytes.takeIf { it > 0 }?.toDouble(),
                    valueText =
                        if (folders) {
                            resources.getQuantityString(R.plurals.junk_confirm_folders, count, count)
                        } else {
                            formatBytes(bytes)
                        },
                    detail = if (folders) null else resources.getQuantityString(R.plurals.junk_map_files, count, count),
                    children =
                        found.map {
                            TreemapItem(
                                id = it.key,
                                label = it.key.removeSuffix("/").substringAfterLast('/'),
                                value = it.sizeBytes.takeIf { size -> size > 0 }?.toDouble(),
                                valueText = if (folders) resources.getString(R.string.junk_folder_row) else formatBytes(it.sizeBytes),
                                detail = it.key,
                            )
                        },
                )
            }
        }
    // The model ignores a change while the question is open or a deletion runs, and the marks stay.
    Treemap(
        items = items,
        modifier = modifier.padding(horizontal = 16.dp),
        state = map,
        selected = state.selected,
        onSelectionChange = actions.onSelect,
    )
}

@Composable
private fun FindingList(
    state: JunkState,
    actions: JunkScanActions,
    scroll: LazyListState,
    modifier: Modifier,
) {
    val titles = categoryTitles()
    val byKey = remember(state.findings) { state.findings.associateBy { it.key } }
    val groups =
        remember(state.findings, titles) {
            Category.entries.mapNotNull { category ->
                val items = state.findings.filter { it.category == category }.map { SelectableItem(it.key) }
                if (items.isEmpty()) null else SelectableGroup(titles.getValue(category), items, category.name)
            }
        }
    SelectableList(
        groups = groups,
        selected = state.selected,
        onSelectionChange = actions.onSelect,
        row = { item ->
            val finding = byKey[item.key] ?: return@SelectableList
            Text(finding.key, style = MaterialTheme.typography.bodyMedium)
            Text(
                if (finding.category == Category.EmptyFolders) stringResource(R.string.junk_folder_row) else formatBytes(finding.sizeBytes),
                style = MaterialTheme.typography.bodySmall,
            )
        },
        modifier = modifier.fillMaxWidth(),
        totals = { Column(Modifier.padding(16.dp)) { NotSearched(state.scanned) } },
        // What was reviewed is what gets deleted.
        readOnly = state.phase != Phase.Results || state.preview != null,
        state = scroll,
    )
}

@Composable
private fun Controls(
    state: JunkState,
    actions: JunkScanActions,
    pickFailed: Boolean,
    mapShown: Boolean,
    modifier: Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (state.phase) {
            Phase.Idle -> {
                Access(state, actions, pickFailed)
                Wide(R.string.junk_scan, actions.onScan)
            }

            Phase.Scanning -> {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                WideOutlined(R.string.junk_cancel, actions.onCancel)
            }

            Phase.Results -> {
                if (state.findings.isEmpty()) {
                    Access(state, actions, pickFailed)
                    Wide(R.string.junk_scan_again, actions.onScan)
                } else {
                    Text(
                        if (state.selected.isEmpty()) {
                            stringResource(R.string.junk_select_hint)
                        } else {
                            stringResource(R.string.junk_selected, state.selected.size, formatBytes(state.bytesOf(state.selected)))
                        },
                    )
                    Wide(R.string.junk_review, actions.onReview, enabled = state.selected.isNotEmpty())
                    WideOutlined(R.string.junk_scan_again, actions.onScan)
                    // The list has this as its last line.
                    if (mapShown) NotSearched(state.scanned)
                }
            }

            Phase.Deleting -> {
                WideOutlined(R.string.junk_stop, actions.onStop)
            }

            Phase.Done -> {
                state.deletion?.let { Failures(it) }
                Wide(R.string.junk_scan_again, actions.onScan)
            }
        }
    }
}

@Composable
private fun Access(
    state: JunkState,
    actions: JunkScanActions,
    pickFailed: Boolean,
) {
    if (state.access == AccessState.Granted) return
    val available = state.access == AccessState.Needed
    StateCard(
        state = if (available) CardState.Off else CardState.Unavailable,
        title = { Text(stringResource(R.string.junk_access_title)) },
        body = { Text(stringResource(if (available) R.string.junk_access_body else R.string.junk_access_unavailable)) },
    ) {
        if (available) OutlinedButton(onClick = actions.onAllow) { Text(stringResource(R.string.junk_access_allow)) }
        OutlinedButton(onClick = actions.onPick) {
            Text(stringResource(if (state.folder == null) R.string.junk_pick else R.string.junk_pick_other))
        }
    }
    if (state.folderRefused) Text(stringResource(R.string.junk_pick_refused), color = MaterialTheme.colorScheme.error)
    if (pickFailed) Text(stringResource(R.string.junk_pick_failed), color = MaterialTheme.colorScheme.error)
}

@Composable
private fun Wide(
    label: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(stringResource(label)) }
}

@Composable
private fun WideOutlined(
    label: Int,
    onClick: () -> Unit,
) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(stringResource(label)) }
}
