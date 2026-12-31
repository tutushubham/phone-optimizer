package io.github.tutushubham.phoneoptimizer.feature.battery

import androidx.compose.runtime.Composable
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
import io.github.tutushubham.model.FeatureId
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object BatteryKey : NavKey

/** F1: the battery as the phone reports it. Read-only, no permission: Play-safe. */
class BatteryFeature
    @Inject
    constructor() : FeatureEntry {
        override val id = FeatureId("battery")
        override val title = R.string.battery_title
        override val icon = android.R.drawable.ic_lock_idle_charging
        override val tier = Tier.L0
        override val help =
            listOf(
                HelpEntry(R.string.battery_help_does_q, R.string.battery_help_does_a),
                HelpEntry(R.string.battery_help_cannot_q, R.string.battery_help_cannot_a),
            )
        override val distributionClass = DistributionClass.PS
        override val route: NavKey = BatteryKey
        override val order = 10

        override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) {
            addEntryProvider(BatteryKey, BatteryKey.toString()) { _: NavKey -> BatteryRoute() }
        }

        @Composable
        override fun HomeCard(onOpen: () -> Unit) {
            val reading = rememberBatteryReading()
            val levels =
                rememberSinceOpened(reading) {
                    it.status.levelPercent
                        ?.value
                        ?.toFloat()
                }
            BatteryHomeCard(reading, levels, onOpen)
        }
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class BatteryModule {
    @Binds
    @IntoSet
    abstract fun entry(feature: BatteryFeature): FeatureEntry
}
