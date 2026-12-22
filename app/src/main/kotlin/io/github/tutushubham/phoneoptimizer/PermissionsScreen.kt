package io.github.tutushubham.phoneoptimizer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.tutushubham.access.AccessManager
import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.designsystem.CardState
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.designsystem.StateCard
import io.github.tutushubham.disclosure.DisclosureTarget
import io.github.tutushubham.disclosure.DisclosureText
import io.github.tutushubham.disclosure.rememberDisclosureRequester
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState

/**
 * The Permission manager (docs/screens/settings.md): one card per access this build can ask for, with its state,
 * the features that need it and a button to the system screen. Re-read on every resume, since the system does not announce changes.
 */
@Composable
internal fun PermissionsScreen(
    access: AccessManager,
    registry: FeatureRegistry,
    modifier: Modifier = Modifier,
) {
    LifecycleResumeEffect(access) {
        access.refresh()
        onPauseOrDispose {}
    }
    val states by access.states.collectAsState(initial = access.providers.associate { it.id to access.state(it.id) })
    var failed by rememberSaveable { mutableStateOf<String?>(null) }
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(DsTokens.spacing.m),
        verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.m),
    ) {
        Text(
            stringResource(R.string.permissions_summary, states.values.count { it == AccessState.Granted }, access.providers.size),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        access.providers.forEach { provider ->
            val state = states[provider.id] ?: AccessState.Unavailable
            val copy = FlavorAccess.copy[provider.id]
            val name = stringResource(copy?.name ?: accessName(provider.id))
            val needing = registry.entries.filter { provider.id in it.requiredAccess }.map { stringResource(it.title) }
            StateCard(
                state = state.toCard(),
                stateLabel = stringResource(state.label()),
                title = { Text(name) },
                body = {
                    Text(
                        if (needing.isEmpty()) {
                            stringResource(R.string.permissions_needed_by_none)
                        } else {
                            stringResource(R.string.permissions_needed_by, needing.joinToString())
                        },
                    )
                },
            ) {
                // A flavor's own access is not offered while no feature uses it; once on, it can always be turned off.
                val offered = copy == null || state == AccessState.Granted || needing.isNotEmpty()
                if (state != AccessState.Unavailable && offered) {
                    val open = stringResource(copy?.open ?: accessOpen(provider.id))
                    // The disclosure is for granting. A granted access goes straight to the system screen.
                    val onClick =
                        if (copy != null && state != AccessState.Granted) {
                            disclosed(provider, copy.disclosure) { opened -> failed = name.takeUnless { opened } }
                        } else {
                            { failed = if (provider.request()) null else name }
                        }
                    OutlinedButton(onClick = onClick) { Text(open) }
                }
            }
        }
        failed?.let { Text(stringResource(R.string.permission_open_failed), style = MaterialTheme.typography.bodyMedium) }
    }
}

/** A click that shows the disclosure first; the system screen is requested only when the user accepts it. */
@Composable
private fun disclosed(
    provider: AccessProvider,
    copy: DisclosureCopy,
    onOpened: (Boolean) -> Unit,
): () -> Unit {
    val target =
        object : AccessProvider by provider {
            override fun request(): Boolean = provider.request().also(onOpened)
        }
    val requester =
        rememberDisclosureRequester(
            target = DisclosureTarget.Special(target),
            text =
                DisclosureText(
                    title = stringResource(copy.title),
                    body = stringResource(copy.body),
                    acceptLabel = stringResource(copy.accept),
                    declineLabel = stringResource(copy.decline),
                    settingsNote = stringResource(copy.settingsNote),
                    settingsLabel = stringResource(copy.settings),
                ),
        ) { provider.refresh() }
    return requester::launch
}

/** Off is neutral for an access that is optional; the others are needed to use a feature. */
internal fun AccessState.toCard(): CardState =
    when (this) {
        AccessState.Granted -> CardState.Granted
        AccessState.Needed -> CardState.Needed
        AccessState.Unavailable -> CardState.Unavailable
        AccessState.Blocked -> CardState.Blocked
    }

internal fun AccessState.label(): Int =
    when (this) {
        AccessState.Granted -> R.string.permission_state_on
        AccessState.Needed -> R.string.permission_state_off
        AccessState.Unavailable -> R.string.permission_state_unavailable
        AccessState.Blocked -> R.string.permission_state_blocked
    }

internal fun accessName(id: AccessId): Int =
    when (id) {
        AccessId.WriteSettings -> R.string.access_write_settings
        AccessId.UsageAccess -> R.string.access_usage
        else -> R.string.access_other
    }

private fun accessOpen(id: AccessId): Int =
    when (id) {
        AccessId.WriteSettings -> R.string.access_open_write_settings
        AccessId.UsageAccess -> R.string.access_open_usage
        else -> R.string.access_open_other
    }
