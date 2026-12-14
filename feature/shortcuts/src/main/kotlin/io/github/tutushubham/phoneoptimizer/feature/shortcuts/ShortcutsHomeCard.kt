package io.github.tutushubham.phoneoptimizer.feature.shortcuts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.tutushubham.device.SystemScreen

/**
 * The Shortcuts card on Home: the title opens the feature, and each of the four buttons is its own target that
 * opens a system screen. [open] returns false when the phone has no such screen (F2.2).
 */
@Composable
internal fun ShortcutsHomeCard(
    open: (SystemScreen) -> Boolean,
    onOpen: () -> Unit,
) {
    var unavailable by rememberSaveable { mutableStateOf(emptySet<Shortcut>()) }
    Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Text(
            stringResource(R.string.shortcuts_title),
            style = MaterialTheme.typography.titleMedium,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpen)
                    .heightIn(min = 48.dp)
                    .wrapContentHeight()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
        )
        FlowRow(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Shortcut.entries.forEach { shortcut ->
                val missing = shortcut in unavailable
                OutlinedButton(
                    onClick = { if (!open(shortcut.screen)) unavailable = unavailable + shortcut },
                    enabled = !missing,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Column {
                        Text(stringResource(shortcut.button))
                        if (missing) {
                            Text(
                                stringResource(R.string.shortcut_unavailable),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}
