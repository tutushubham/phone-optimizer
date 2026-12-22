package io.github.tutushubham.phoneoptimizer.feature.cachehelper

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
import io.github.tutushubham.feature.HelpEntry
import io.github.tutushubham.feature.Tier
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.FeatureId
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object CacheHelperKey : NavKey

/** F4: a guided walk through App Info screens. The app deletes nothing itself: Play-safe. */
class CacheHelperFeature
    @Inject
    constructor() : FeatureEntry {
        override val id = FeatureId("cache-helper")
        override val title = R.string.cache_title
        override val icon = android.R.drawable.ic_menu_manage
        override val tier = Tier.L0
        override val help =
            listOf(
                HelpEntry(R.string.cache_help_does_q, R.string.cache_help_does_a),
                HelpEntry(R.string.cache_help_cannot_q, R.string.cache_help_cannot_a),
            )
        override val distributionClass = DistributionClass.PS
        override val route: NavKey = CacheHelperKey
        override val order = 40

        // For app sizes; the walk through App Info works without it.
        override val requiredAccess = setOf(AccessId.UsageAccess)

        override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) {
            addEntryProvider(CacheHelperKey, "cache-helper") { _: NavKey -> CacheHelperRoute() }
        }

        @Composable
        override fun HomeCard(onOpen: () -> Unit) {
            OutlinedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.cache_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.cache_promise), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class CacheHelperModule {
    @Binds
    @IntoSet
    abstract fun entry(feature: CacheHelperFeature): FeatureEntry
}
