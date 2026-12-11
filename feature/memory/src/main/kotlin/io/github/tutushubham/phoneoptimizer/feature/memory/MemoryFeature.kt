package io.github.tutushubham.phoneoptimizer.feature.memory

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
data object MemoryKey : NavKey

/** F6: RAM as Android reports it. Read-only, no permission, no action: Play-safe. */
class MemoryFeature
    @Inject
    constructor() : FeatureEntry {
        override val id = FeatureId("memory")
        override val title = R.string.memory_title
        override val icon = android.R.drawable.ic_menu_info_details
        override val tier = Tier.L0
        override val distributionClass = DistributionClass.PS
        override val route: NavKey = MemoryKey
        override val order = 20

        override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) {
            addEntryProvider(MemoryKey, "memory") { _: NavKey -> MemoryRoute() }
        }

        @Composable
        override fun HomeCard(onOpen: () -> Unit) {
            val figures = rememberMemoryStatus()?.figures()
            OutlinedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.memory_title), style = MaterialTheme.typography.titleMedium)
                    Text(headline(figures), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class MemoryModule {
    @Binds
    @IntoSet
    abstract fun entry(feature: MemoryFeature): FeatureEntry
}
