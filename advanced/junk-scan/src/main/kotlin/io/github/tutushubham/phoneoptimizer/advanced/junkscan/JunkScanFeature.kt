package io.github.tutushubham.phoneoptimizer.advanced.junkscan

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
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object JunkScanKey : NavKey

/** F9: finds temp, log and installer files and empty folders, and deletes what the user selects and confirms. */
class JunkScanFeature
    @Inject
    constructor() : FeatureEntry {
        override val id = JUNK_SCAN
        override val title = R.string.junk_title
        override val icon = android.R.drawable.ic_menu_search
        override val tier = Tier.L1
        override val help =
            listOf(
                HelpEntry(R.string.junk_help_does_q, R.string.junk_help_does_a),
                HelpEntry(R.string.junk_help_cannot_q, R.string.junk_help_cannot_a),
            )
        override val distributionClass = DistributionClass.PP
        override val route: NavKey = JunkScanKey
        override val order = 60

        // Optional: without it the scan covers this app's cache and a folder the user picks.
        override val requiredAccess = setOf(AccessId.AllFiles)

        override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) {
            addEntryProvider(JunkScanKey, "junk-scan") { _: NavKey -> JunkScanRoute() }
        }

        @Composable
        override fun HomeCard(onOpen: () -> Unit) {
            OutlinedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.junk_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.junk_home_summary), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class JunkScanModule {
    @Binds
    @IntoSet
    abstract fun entry(feature: JunkScanFeature): FeatureEntry
}
