package io.github.tutushubham.phoneoptimizer.feature.shortcuts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.tutushubham.device.SystemScreens
import io.github.tutushubham.feature.DistributionClass
import io.github.tutushubham.feature.FeatureEntry
import io.github.tutushubham.feature.FeatureNavigator
import io.github.tutushubham.feature.HelpEntry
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
        override val help =
            listOf(
                HelpEntry(R.string.shortcuts_help_does_q, R.string.shortcuts_help_does_a),
                HelpEntry(R.string.shortcuts_help_cannot_q, R.string.shortcuts_help_cannot_a),
            )
        override val distributionClass = DistributionClass.PS
        override val route: NavKey = ShortcutsKey
        override val order = 30

        override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) {
            addEntryProvider(ShortcutsKey, "shortcuts") { _: NavKey -> ShortcutsRoute() }
        }

        @Composable
        override fun HomeCard(onOpen: () -> Unit) {
            val context = LocalContext.current
            // The Activity context keeps the settings screen in the app's task, so back returns here.
            val screens = remember(context) { SystemScreens(context) }
            ShortcutsHomeCard(open = screens::open, onOpen = onOpen)
        }
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class ShortcutsModule {
    @Binds
    @IntoSet
    abstract fun entry(feature: ShortcutsFeature): FeatureEntry
}
