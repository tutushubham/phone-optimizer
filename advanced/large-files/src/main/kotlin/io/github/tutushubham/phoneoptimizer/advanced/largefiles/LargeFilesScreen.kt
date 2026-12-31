package io.github.tutushubham.phoneoptimizer.advanced.largefiles

import android.text.format.DateUtils
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.CardState
import io.github.tutushubham.designsystem.ConfirmSheet
import io.github.tutushubham.designsystem.ConfirmSheetContent
import io.github.tutushubham.designsystem.FoldOrientation
import io.github.tutushubham.designsystem.SelectableGroup
import io.github.tutushubham.designsystem.SelectableItem
import io.github.tutushubham.designsystem.SelectableList
import io.github.tutushubham.designsystem.StateCard
import io.github.tutushubham.designsystem.TabletopLayout
import io.github.tutushubham.designsystem.TwoPane
import io.github.tutushubham.designsystem.WidthClass
import io.github.tutushubham.designsystem.rememberAdaptiveInfo
import io.github.tutushubham.media.MediaAccess
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.safety.Preview
import io.github.tutushubham.scan.formatBytes
import kotlinx.coroutines.delay

internal const val READ_MILLIS = 700L

internal class LargeFilesActions(
    val onSource: (Source) -> Unit = {},
    val onThreshold: (Long) -> Unit = {},
    val onAllowMedia: () -> Unit = {},
    val onAllowFiles: () -> Unit = {},
    val onPick: () -> Unit = {},
    val onReload: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onSelect: (Set<String>) -> Unit = {},
    val onReview: () -> Unit = {},
    val onDismiss: () -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onOpen: (LargeFile) -> Unit = {},
    val onDismissOpen: () -> Unit = {},
    val onConfirmOpen: () -> Unit = {},
)

/** F11, docs/screens/large-files.md: list and controls stacked on a phone, side by side from medium width, split at a fold. */
@Composable
internal fun LargeFilesScreen(
    state: LargeState,
    actions: LargeFilesActions,
    pickFailed: Boolean = false,
    info: AdaptiveInfo = rememberAdaptiveInfo(),
) {
    val screen = Modifier.fillMaxSize().safeDrawingPadding()
    val scroll = rememberLazyListState()
    val hasList = state.files.isNotEmpty()
    val head: @Composable () -> Unit = { Head(state, actions, Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
    val list: @Composable (Modifier) -> Unit = { FileList(state, actions, scroll, it) }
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
            Controls(state, actions, pickFailed, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
    }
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
                        Scrolling { side() }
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
    if (!split) {
        state.preview?.let { preview ->
            Confirm(preview, state, actions.onConfirm) { verb, summary, notAffected, undo, onConfirm ->
                ConfirmSheet(verb, summary, onConfirm, actions.onDismiss, notAffected = notAffected, undoNote = undo)
            }
        }
    }
    state.opening?.let { file ->
        AlertDialog(
            onDismissRequest = actions.onDismissOpen,
            title = { Text(stringResource(R.string.large_open_title)) },
            text = { Text(stringResource(R.string.large_open_body, file.name)) },
            confirmButton = { TextButton(onClick = actions.onConfirmOpen) { Text(stringResource(R.string.large_open)) } },
            dismissButton = { TextButton(onClick = actions.onDismissOpen) { Text(stringResource(R.string.large_open_dismiss)) } },
        )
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
    state: LargeState,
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
    val trash = state.source == Source.Media
    // The sheet takes one answer and then disables its button: a new one after an early tap.
    key(early) {
        sheet(
            pluralStringResource(if (trash) R.plurals.large_confirm_trash else R.plurals.large_confirm_delete, count, count),
            listOf(pluralStringResource(R.plurals.large_confirm_summary, count, count, formatBytes(state.bytesOf(preview.keys)))),
            stringResource(R.string.large_confirm_not_affected),
            stringResource(if (trash) R.string.large_confirm_undo_trash else R.string.large_confirm_undo_none),
            { if (readable) onConfirm() else early++ },
        )
    }
}

@Composable
private fun sourceName(source: Source): String =
    stringResource(
        when (source) {
            Source.Media -> R.string.large_source_media
            Source.Folder -> R.string.large_source_folder
            Source.Downloads -> R.string.large_source_downloads
        },
    )

/** The title, the two filters and what the list holds. */
@Composable
private fun Head(
    state: LargeState,
    actions: LargeFilesActions,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.large_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Chips {
            Source.entries.forEach { source ->
                FilterChip(
                    selected = state.source == source,
                    onClick = { actions.onSource(source) },
                    enabled = !state.deleting,
                    label = { Text(sourceName(source)) },
                )
            }
        }
        Text(stringResource(R.string.large_over), style = MaterialTheme.typography.labelMedium)
        Chips {
            THRESHOLDS.forEach { bytes ->
                FilterChip(
                    selected = state.minBytes == bytes,
                    onClick = { actions.onThreshold(bytes) },
                    enabled = !state.deleting,
                    label = { Text(formatBytes(bytes)) },
                )
            }
        }
        Status(state)
    }
}

@Composable
private fun Chips(content: @Composable () -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun Status(state: LargeState) {
    val polite = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    val deletion = state.deletion
    if (deletion != null && !deletion.running) Result(deletion, polite)
    when (state.notice) {
        Notice.Gone -> Text(stringResource(R.string.large_gone), polite)
        Notice.OpenFailed -> Text(stringResource(R.string.large_open_failed), polite, color = MaterialTheme.colorScheme.error)
        Notice.PickRefused -> Text(stringResource(R.string.large_pick_refused), polite, color = MaterialTheme.colorScheme.error)
        null -> Unit
    }
    if (!state.available) return
    state.folder?.takeIf { state.source == Source.Folder }?.let { Text(it.path, style = MaterialTheme.typography.bodySmall) }
    when {
        deletion?.running == true -> {
            Text(
                if (deletion.trash) {
                    stringResource(R.string.large_waiting)
                } else {
                    stringResource(R.string.large_deleting, deletion.handled, deletion.total)
                },
            )
            if (deletion.trash) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(progress = { deletion.handled.toFloat() / deletion.total }, modifier = Modifier.fillMaxWidth())
            }
        }

        state.loading -> {
            Text(stringResource(R.string.large_loading), polite)
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }

        state.failed -> {
            Text(stringResource(R.string.large_failed), polite)
        }

        state.cancelled -> {
            Text(stringResource(R.string.large_cancelled), polite)
        }

        state.files.isEmpty() -> {
            Text(stringResource(R.string.large_none, formatBytes(state.minBytes), sourceName(state.source)), polite)
        }

        else -> {
            val count = state.files.size
            Text(pluralStringResource(R.plurals.large_found, count, count, formatBytes(state.files.sumOf { it.bytes })), polite)
        }
    }
    if (state.unreadable > 0) Text(pluralStringResource(R.plurals.large_unreadable, state.unreadable, state.unreadable))
}

@Composable
private fun Result(
    deletion: Deletion,
    polite: Modifier,
) {
    if (deletion.broken) {
        Text(stringResource(R.string.large_done_broken), polite)
        return
    }
    val text = if (deletion.trash) R.plurals.large_done_trashed else R.plurals.large_done_deleted
    Text(pluralStringResource(text, deletion.removed, deletion.removed, formatBytes(deletion.bytes)), polite)
    val kept = deletion.total - deletion.removed - deletion.unknown
    if (kept > 0) Text(pluralStringResource(R.plurals.large_done_kept, kept, kept))
    if (deletion.unknown > 0) Text(pluralStringResource(R.plurals.large_done_unknown, deletion.unknown, deletion.unknown))
}

@Composable
private fun FileList(
    state: LargeState,
    actions: LargeFilesActions,
    scroll: LazyListState,
    modifier: Modifier,
) {
    val title = sourceName(state.source)
    val byKey = remember(state.files) { state.files.associateBy { it.key } }
    val groups = remember(state.files, title) { listOf(SelectableGroup(title, state.files.map { SelectableItem(it.key) }, "files")) }
    SelectableList(
        groups = groups,
        selected = state.selected,
        onSelectionChange = actions.onSelect,
        row = { item ->
            val file = byKey[item.key] ?: return@SelectableList
            FileRow(file, state.deleting) { actions.onOpen(file) }
        },
        modifier = modifier.fillMaxWidth(),
        // What was reviewed is what gets removed.
        readOnly = state.deleting || state.preview != null,
        state = scroll,
    )
}

/** Name, size, folder and date, then Open. */
@Composable
private fun FileRow(
    file: LargeFile,
    busy: Boolean,
    onOpen: () -> Unit,
) {
    Text(file.name, style = MaterialTheme.typography.bodyMedium)
    val date = DateUtils.getRelativeTimeSpanString(file.modifiedMillis).toString()
    Text(stringResource(R.string.large_row, formatBytes(file.bytes), file.folder, date), style = MaterialTheme.typography.bodySmall)
    val description = stringResource(R.string.large_open_description, file.name)
    TextButton(onClick = onOpen, enabled = !busy, modifier = Modifier.semantics { contentDescription = description }) {
        Text(stringResource(R.string.large_open))
    }
}

@Composable
private fun Controls(
    state: LargeState,
    actions: LargeFilesActions,
    pickFailed: Boolean,
    modifier: Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (pickFailed) Text(stringResource(R.string.large_pick_failed), color = MaterialTheme.colorScheme.error)
        if (state.deleting) {
            if (state.source != Source.Media) WideOutlined(R.string.large_stop, actions.onStop)
            return@Column
        }
        Access(state, actions)
        if (!state.available) return@Column
        if (state.loading) {
            WideOutlined(R.string.large_cancel, actions.onCancel)
            return@Column
        }
        if (state.files.isNotEmpty()) {
            Text(
                if (state.selected.isEmpty()) {
                    stringResource(R.string.large_select_hint)
                } else {
                    stringResource(R.string.large_selected, state.selected.size, formatBytes(state.bytesOf(state.selected)))
                },
            )
            Button(onClick = actions.onReview, enabled = state.selected.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.large_review))
            }
        }
        if (state.source == Source.Folder) WideOutlined(R.string.large_pick_other, actions.onPick)
        if (state.source != Source.Media || state.failed || state.cancelled) WideOutlined(R.string.large_scan_again, actions.onReload)
    }
}

/** Why the shown source cannot be listed, and what turns it on. */
@Composable
private fun Access(
    state: LargeState,
    actions: LargeFilesActions,
) {
    when (state.source) {
        Source.Media -> {
            if (state.mediaAccess == MediaAccess.None) {
                StateCard(
                    state = CardState.Off,
                    title = { Text(stringResource(R.string.large_media_off_title)) },
                    body = { Text(stringResource(R.string.large_media_off_body)) },
                ) {
                    OutlinedButton(onClick = actions.onAllowMedia) { Text(stringResource(R.string.large_media_allow)) }
                    OutlinedButton(onClick = actions.onPick) { Text(stringResource(R.string.large_pick)) }
                }
            } else if (state.mediaAccess != MediaAccess.Full) {
                Text(stringResource(R.string.large_some_only))
                WideOutlined(R.string.large_choose_photos, actions.onAllowMedia)
            }
        }

        Source.Folder -> {
            if (state.folder == null) {
                Text(stringResource(R.string.large_folder_none))
                WideOutlined(R.string.large_pick, actions.onPick)
            }
        }

        Source.Downloads -> {
            if (state.allFiles != AccessState.Granted) {
                val possible = state.allFiles == AccessState.Needed
                StateCard(
                    state = if (possible) CardState.Off else CardState.Unavailable,
                    title = { Text(stringResource(R.string.large_all_off_title)) },
                    body = { Text(stringResource(if (possible) R.string.large_all_off_body else R.string.large_all_unavailable)) },
                ) {
                    if (possible) OutlinedButton(onClick = actions.onAllowFiles) { Text(stringResource(R.string.large_all_allow)) }
                }
            }
        }
    }
}

@Composable
private fun WideOutlined(
    label: Int,
    onClick: () -> Unit,
) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(stringResource(label)) }
}
