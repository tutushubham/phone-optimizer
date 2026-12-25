package io.github.tutushubham.phoneoptimizer

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.tutushubham.access.AccessManager
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.designsystem.rememberAdaptiveInfo
import io.github.tutushubham.feature.FeatureNavigator
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.prefs.SettingsRepository
import io.github.tutushubham.safety.HistoryStore
import io.github.tutushubham.settings.AboutContact
import io.github.tutushubham.settings.AboutScreen
import io.github.tutushubham.settings.HelpDetail
import io.github.tutushubham.settings.HelpList
import io.github.tutushubham.settings.SettingsRow
import io.github.tutushubham.settings.SettingsScreen
import io.github.tutushubham.settings.SettingsSection
import io.github.tutushubham.settings.helpTopics
import kotlinx.serialization.Serializable

@Serializable
data object SettingsKey : NavKey

/** [topicId] null is the list of topics; a feature screen's help button passes its feature id. */
@Serializable
data class HelpKey(
    val topicId: String? = null,
) : NavKey

@Serializable
data object AboutKey : NavKey

@Serializable
data object PermissionsKey : NavKey

/** The app's own state the Settings, Help and About screens read. */
internal class SettingsDeps(
    val registry: FeatureRegistry,
    val settings: SettingsRepository,
    val access: AccessManager,
    val about: AboutFacts,
    val history: HistoryStore,
)

/** Registers the four destinations next to the features' own. */
internal fun EntryProviderScope<NavKey>.settingsDestinations(
    deps: SettingsDeps,
    navigator: FeatureNavigator,
) {
    addEntryProvider(SettingsKey, "settings") { _: NavKey ->
        SubScreen(stringResource(R.string.settings_title)) { SettingsRoute(deps, navigator) }
    }
    addEntryProvider(PermissionsKey, "permissions") { _: NavKey ->
        SubScreen(stringResource(R.string.permissions_title)) { PermissionsScreen(deps.access, deps.registry) }
    }
    addEntryProvider(AboutKey, "about") { _: NavKey ->
        SubScreen(stringResource(R.string.about_title)) { AboutRoute(deps.about) }
    }
    // Any HelpKey: the list (no topic) and each topic are the same destination.
    entry<HelpKey> { key ->
        val topicId = key.topicId
        SubScreen(stringResource(R.string.help_title)) {
            val topics = remember(deps.registry) { helpTopics(deps.registry) }
            val topic = topics.firstOrNull { it.id == topicId }
            if (topic == null) {
                HelpList(topics, onOpen = { navigator.push(HelpKey(it.id)) })
            } else {
                HelpDetail(topic)
            }
        }
    }
}

@Composable
private fun SettingsRoute(
    deps: SettingsDeps,
    navigator: FeatureNavigator,
) {
    val summary = accessSummary(deps.access)
    SettingsScreen(
        repository = deps.settings,
        wallpaperColors = true,
        onHelp = { navigator.push(HelpKey()) },
        onAbout = { navigator.push(AboutKey) },
        data =
            SettingsSection(stringResource(R.string.settings_data)) {
                SettingsRow(stringResource(R.string.history_title), onClick = { navigator.push(HistoryKey) })
                ClearHistoryRow(deps.history)
            },
        // No provider, no row: a build that cannot ask for anything has no Access group.
        access =
            if (deps.access.providers.isEmpty()) {
                null
            } else {
                SettingsSection(stringResource(R.string.settings_access)) {
                    SettingsRow(
                        stringResource(R.string.permissions_title),
                        onClick = { navigator.push(PermissionsKey) },
                        supporting = summary,
                    )
                }
            },
    )
}

/** "N of M on", re-read on every resume. */
@Composable
internal fun accessSummary(access: AccessManager): String {
    LifecycleResumeEffect(access) {
        access.refresh()
        onPauseOrDispose {}
    }
    val states by access.states.collectAsState(initial = access.providers.associate { it.id to access.state(it.id) })
    return stringResource(
        R.string.permissions_summary,
        states.values.count { it == AccessState.Granted },
        access.providers.size,
    )
}

@Composable
internal fun AboutRoute(
    facts: AboutFacts,
    adaptive: AdaptiveInfo = rememberAdaptiveInfo(),
) {
    val context = LocalContext.current
    val info = remember(facts) { facts.toInfo() }
    // The library's contact row is always a button, so a placeholder is shown as plain text instead.
    val placeholder = ReleaseGate.isPlaceholder(facts.contactValue)
    AboutScreen(
        if (placeholder) info.copy(contact = null) else info,
        onContact = { openContact(context, it) },
        adaptive = adaptive,
        footer = { if (placeholder) ContactPlaceholder(facts) },
    )
}

@Composable
private fun ContactPlaceholder(facts: AboutFacts) {
    Column(Modifier.fillMaxWidth().padding(DsTokens.spacing.m).semantics(mergeDescendants = true) {}) {
        Text(facts.contactLabel, style = MaterialTheme.typography.bodyLarge)
        Text(facts.contactValue, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun openContact(
    context: android.content.Context,
    contact: AboutContact,
) {
    val uri = mailtoUri(contact.value) ?: return
    try {
        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // No mail app: the address stays on screen to copy by eye.
    }
}

/** A title bar over the library's content, which draws none. Back is the system's, as on every other screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SubScreen(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(title, Modifier.semantics { heading() }) })
        Box(
            Modifier
                .weight(1f)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
        ) { content() }
    }
}
