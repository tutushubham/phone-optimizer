package io.github.tutushubham.phoneoptimizer.feature.memory

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.designsystem.Sparkline
import io.github.tutushubham.designsystem.Tile
import io.github.tutushubham.feature.DistributionClass
import io.github.tutushubham.feature.FeatureEntry
import io.github.tutushubham.feature.FeatureNavigator
import io.github.tutushubham.feature.HelpEntry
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
        override val help =
            listOf(
                HelpEntry(R.string.memory_help_does_q, R.string.memory_help_does_a),
                HelpEntry(R.string.memory_help_cannot_q, R.string.memory_help_cannot_a),
            )
        override val distributionClass = DistributionClass.PS
        override val route: NavKey = MemoryKey
        override val order = 20

        override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) {
            addEntryProvider(MemoryKey, "memory") { _: NavKey -> MemoryRoute() }
        }

        @Composable
        override fun HomeCard(onOpen: () -> Unit) {
            val figures = rememberMemoryStatus()?.figures()
            val available = rememberSinceOpened(figures) { it.availableBytes.toFloat() }
            MemoryHomeCard(figures, available, onOpen)
        }
    }

@Composable
internal fun MemoryHomeCard(
    figures: MemoryFigures?,
    available: List<Float?> = emptyList(),
    onOpen: () -> Unit,
) {
    Tile(modifier = Modifier.fillMaxWidth().fillMaxHeight(), onClick = onOpen) {
        Text(stringResource(R.string.memory_title), style = MaterialTheme.typography.titleMedium)
        if (figures == null) {
            Text(stringResource(R.string.memory_home_missing), style = MaterialTheme.typography.titleLarge)
        } else {
            Text(gigabytes(figures.availableBytes), style = DsTokens.numbers.large)
            Text(
                stringResource(R.string.memory_home_of, gigabytes(figures.totalBytes)),
                style = MaterialTheme.typography.bodyMedium,
            )
            Readings(available)
        }
    }
}

// Drawn only once there is something to compare: one reading is not a trend.
@Composable
private fun Readings(available: List<Float?>) {
    val seen = available.filterNotNull()
    if (seen.size < 2) return

    fun words(value: Float) = gigabytes(value.toLong())
    Sparkline(
        available,
        contentDescription =
            stringResource(R.string.memory_home_trend, words(seen.min()), words(seen.max()), words(seen.last())),
        color = MaterialTheme.colorScheme.secondary,
    )
    Text(stringResource(R.string.memory_home_since), style = MaterialTheme.typography.labelSmall)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class MemoryModule {
    @Binds
    @IntoSet
    abstract fun entry(feature: MemoryFeature): FeatureEntry
}
