package io.github.tutushubham.phoneoptimizer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.tutushubham.feature.FeatureNavigator
import io.github.tutushubham.feature.FeatureRegistry
import kotlinx.serialization.Serializable

/** The start destination. `@Serializable` and not private, so `rememberNavBackStack` can save and restore it. */
@Serializable
data object HomeKey : NavKey

/**
 * The app shell: one back stack (Navigation 3) with Home at the root and every feature's destinations from
 * [registry]. The shell never names a feature; back at Home leaves the app.
 */
@Composable
fun AppShell(registry: FeatureRegistry) {
    val backStack = rememberNavBackStack(HomeKey)
    val navigator = remember(backStack) { FeatureNavigator(backStack) }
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
                    HomeScreen(registry, onOpen = navigator::push)
                }
                registry.destinations(this, navigator)
            },
    )
}

/** Home lists exactly the registry's entries, in its order, or says that this build has none. */
@Composable
private fun HomeScreen(
    registry: FeatureRegistry,
    onOpen: (NavKey) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .safeDrawingPadding()
                .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        if (registry.entries.isEmpty()) {
            Text(stringResource(R.string.home_empty), style = MaterialTheme.typography.bodyLarge)
        } else {
            registry.entries.forEach { entry -> entry.HomeCard { onOpen(entry.route) } }
        }
    }
}
