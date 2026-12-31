package io.github.tutushubham.phoneoptimizer.advanced.largefiles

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
data object LargeFilesKey : NavKey

/** F11: lists the biggest files, and opens or removes what the user chooses and confirms. */
class LargeFilesFeature
    @Inject
    constructor() : FeatureEntry {
        override val id = LARGE_FILES
        override val title = R.string.large_title
        override val icon = android.R.drawable.ic_menu_sort_by_size
        override val tier = Tier.L1
        override val help =
            listOf(
                HelpEntry(R.string.large_help_does_q, R.string.large_help_does_a),
                HelpEntry(R.string.large_help_cannot_q, R.string.large_help_cannot_a),
            )
        override val distributionClass = DistributionClass.PP
        override val route: NavKey = LargeFilesKey
        override val order = 61

        // Optional: without it photos, videos and a picked folder are listed. PP: the All files part never ships in play.
        override val requiredAccess = setOf(AccessId.AllFiles)

        override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) {
            addEntryProvider(LargeFilesKey, "large-files") { _: NavKey -> LargeFilesRoute() }
        }

        @Composable
        override fun HomeCard(onOpen: () -> Unit) {
            OutlinedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.large_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.large_home_summary), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class LargeFilesModule {
    @Binds
    @IntoSet
    abstract fun entry(feature: LargeFilesFeature): FeatureEntry
}
