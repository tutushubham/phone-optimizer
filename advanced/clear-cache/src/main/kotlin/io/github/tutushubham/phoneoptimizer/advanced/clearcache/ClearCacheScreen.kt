package io.github.tutushubham.phoneoptimizer.advanced.clearcache

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.scan.formatBytes

/** #119: one button, a confirmation, then Android's own dialog through [openDialog] (false when there is none). */
@Composable
internal fun ClearCacheRoute(
    model: ClearCacheViewModel,
    access: AccessState,
    usage: AccessState,
    onAllow: () -> Unit,
    onAllowUsage: () -> Unit,
    openDialog: () -> Boolean,
) {
    val busy by model.busy.collectAsStateWithLifecycle()
    val outcome by model.outcome.collectAsStateWithLifecycle()
    var asking by rememberSaveable { mutableStateOf(false) }
    val pending by model.openDialog.collectAsStateWithLifecycle()
    LaunchedEffect(pending) {
        if (pending) {
            model.opening()
            if (!openDialog()) model.unavailable()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.clear_heading),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(stringResource(R.string.clear_reach))
        if (access == AccessState.Granted) {
            Button(onClick = { asking = true }, Modifier.fillMaxWidth(), enabled = !busy) {
                Text(stringResource(R.string.clear_button))
            }
            if (usage == AccessState.Needed) {
                TextButton(onClick = onAllowUsage) { Text(stringResource(R.string.clear_allow_usage)) }
            }
        } else {
            Button(onClick = onAllow, Modifier.fillMaxWidth()) { Text(stringResource(R.string.clear_allow)) }
        }
        if (busy) CircularProgressIndicator()
        outcome?.let {
            val text =
                when (Outcome.valueOf(it)) {
                    Outcome.Freed -> {
                        stringResource(R.string.clear_freed, formatBytes(model.freed, LocalConfiguration.current.locales[0]))
                    }

                    Outcome.Unchanged -> {
                        stringResource(R.string.clear_unchanged)
                    }

                    Outcome.Unmeasured -> {
                        stringResource(R.string.clear_unmeasured)
                    }

                    Outcome.Cancelled -> {
                        stringResource(R.string.clear_cancelled)
                    }

                    Outcome.Unavailable -> {
                        stringResource(R.string.clear_unavailable)
                    }
                }
            Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium)
        }
    }

    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.clear_confirm_title)) },
            text = { Text(stringResource(R.string.clear_confirm_body), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = {
                TextButton(
                    onClick = {
                        asking = false
                        model.begin()
                    },
                ) { Text(stringResource(R.string.clear_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { asking = false }) { Text(stringResource(R.string.clear_cancel)) }
            },
        )
    }
}
