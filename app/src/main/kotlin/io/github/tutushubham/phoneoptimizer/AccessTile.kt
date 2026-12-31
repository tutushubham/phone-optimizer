package io.github.tutushubham.phoneoptimizer

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.tutushubham.access.AccessManager
import io.github.tutushubham.designsystem.Tile
import io.github.tutushubham.model.AccessState

/** How many optional accesses are off, re-read on every resume. */
@Composable
internal fun rememberAccessOff(access: AccessManager): Int {
    LifecycleResumeEffect(access) {
        access.refresh()
        onPauseOrDispose {}
    }
    val states by access.states.collectAsState(initial = access.providers.associate { it.id to access.state(it.id) })
    return states.values.count { it != AccessState.Granted }
}

/** Home's note that optional features are off; it opens the Permission manager. */
@Composable
internal fun AccessTile(
    off: Int,
    onOpen: () -> Unit,
) {
    Tile(modifier = Modifier.fillMaxWidth(), onClick = onOpen) {
        Text(pluralStringResource(R.plurals.home_access_off, off, off), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.permissions_title), style = MaterialTheme.typography.bodyMedium)
    }
}
