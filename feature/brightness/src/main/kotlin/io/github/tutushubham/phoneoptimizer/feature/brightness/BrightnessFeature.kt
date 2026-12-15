package io.github.tutushubham.phoneoptimizer.feature.brightness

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
data object BrightnessKey : NavKey

/** F5: brightness presets. PS because the user grants the access; removable from play (requirements O3). */
class BrightnessFeature
    @Inject
    constructor() : FeatureEntry {
        override val id = BRIGHTNESS_FEATURE
        override val title = R.string.brightness_title
        override val icon = android.R.drawable.ic_menu_day
        override val tier = Tier.L1
        override val help =
            listOf(
                HelpEntry(R.string.brightness_help_does_q, R.string.brightness_help_does_a),
                HelpEntry(R.string.brightness_help_cannot_q, R.string.brightness_help_cannot_a),
            )
        override val distributionClass = DistributionClass.PS
        override val route: NavKey = BrightnessKey
        override val order = 50
        override val requiredAccess = setOf(AccessId.WriteSettings)

        override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) {
            addEntryProvider(BrightnessKey, "brightness") { _: NavKey -> BrightnessRoute() }
        }

        @Composable
        override fun HomeCard(onOpen: () -> Unit) {
            OutlinedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.brightness_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.brightness_home_summary), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class BrightnessModule {
    @Binds
    @IntoSet
    abstract fun entry(feature: BrightnessFeature): FeatureEntry
}
