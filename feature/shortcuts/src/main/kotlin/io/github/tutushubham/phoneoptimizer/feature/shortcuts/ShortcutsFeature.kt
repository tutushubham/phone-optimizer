package io.github.tutushubham.phoneoptimizer.feature.shortcuts

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.tutushubham.feature.DistributionClass
import io.github.tutushubham.feature.FeatureEntry
import io.github.tutushubham.feature.FeatureNavigator
import io.github.tutushubham.feature.Tier
import io.github.tutushubham.model.FeatureId
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object ShortcutsKey : NavKey

/** F2: one tap to the system screens that save power. Needs no permission, so it is Play-safe. */
class ShortcutsFeature
    @Inject
    constructor() : FeatureEntry {
        override val id = FeatureId("shortcuts")
        override val title = R.string.shortcuts_title
        override val icon = android.R.drawable.ic_menu_manage
        override val tier = Tier.L0
        override val distributionClass = DistributionClass.PS
        override val route: NavKey = ShortcutsKey
        override val order = 30

        override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) {
            addEntryProvider(ShortcutsKey, "shortcuts") { _: NavKey -> ShortcutsRoute() }
        }

        @Composable
        override fun HomeCard(onOpen: () -> Unit) {
            OutlinedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.shortcuts_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.shortcuts_home_summary), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class ShortcutsModule {
    @Binds
    @IntoSet
    abstract fun entry(feature: ShortcutsFeature): FeatureEntry
}
