package io.github.tutushubham.phoneoptimizer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.tutushubham.access.AccessManager
import io.github.tutushubham.feature.FeatureNavigator
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.prefs.SettingsRepository
import io.github.tutushubham.safety.HistoryStore
import kotlinx.serialization.Serializable

/** The start destination. `@Serializable` and not private, so `rememberNavBackStack` can save and restore it. */
@Serializable
data object HomeKey : NavKey

/** The action log (X10), opened from Settings and from Home's latest action. */
@Serializable
data object HistoryKey : NavKey

/**
 * The app shell: one back stack (Navigation 3) with Home at the root and every feature's destinations from
 * [registry]. The shell never names a feature; back at Home leaves the app.
 */
@Composable
fun AppShell(
    registry: FeatureRegistry,
    settings: SettingsRepository,
    access: AccessManager,
    about: AboutFacts,
    history: HistoryStore,
) {
    val backStack = rememberNavBackStack(HomeKey)
    val navigator = remember(backStack) { FeatureNavigator(backStack) }
    val deps = remember(registry, settings, access, about, history) { SettingsDeps(registry, settings, access, about, history) }
    NavDisplay(
        backStack = backStack,
        onBack = navigator::back,
        // A destination's ViewModel lives as long as its entry: popping the screen clears it.
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider =
            entryProvider {
                addEntryProvider(HomeKey, HomeKey.toString()) { _: NavKey ->
                    HomeScreen(
                        registry,
                        onOpen = navigator::push,
                        onSettings = { navigator.push(SettingsKey) },
                        history = history,
                        access = access,
                    )
                }
                settingsDestinations(deps, navigator)
                addEntryProvider(HistoryKey, "history") { _: NavKey ->
                    SubScreen(stringResource(R.string.history_title)) { HistoryRoute(history, registry) }
                }
                registry.destinations(this, navigator)
            },
    )
}
