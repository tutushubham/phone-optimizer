package io.github.tutushubham.phoneoptimizer

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.tutushubham.safety.HistoryStore
import io.github.tutushubham.settings.SettingsRow
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/** Settings row that deletes the action log, and only that, after a confirmation (X10). */
@Composable
internal fun ClearHistoryRow(history: HistoryStore) {
    val entries by remember(history) { history.entries }.collectAsState(initial = null)
    var asking by rememberSaveable { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val count = entries?.size

    SettingsRow(
        stringResource(R.string.history_clear),
        onClick = { if (count != null && count > 0) asking = true },
        supporting =
            when (count) {
                null -> null
                0 -> stringResource(R.string.history_nothing_to_clear)
                else -> pluralStringResource(R.plurals.history_entries, count, count)
            },
    )
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.history_clear_question)) },
            text = { Text(stringResource(R.string.history_clear_text)) },
            confirmButton = {
                TextButton(onClick = {
                    asking = false
                    // A confirmed clear is finished even if the screen is left.
                    scope.launch {
                        try {
                            withContext(NonCancellable) { history.clear() }
                        } catch (_: IOException) {
                            failed = true
                        }
                    }
                }) { Text(stringResource(R.string.history_clear_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { asking = false }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
    if (failed) {
        AlertDialog(
            onDismissRequest = { failed = false },
            confirmButton = { TextButton(onClick = { failed = false }) { Text(stringResource(android.R.string.ok)) } },
            text = { Text(stringResource(R.string.history_clear_failed)) },
        )
    }
}
