package io.github.tutushubham.phoneoptimizer

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.tutushubham.feature.DistributionClass
import io.github.tutushubham.feature.FeatureEntry
import io.github.tutushubham.feature.FeatureNavigator
import io.github.tutushubham.feature.Tier
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.FeatureId
import kotlinx.serialization.Serializable

@Serializable
data class FakeList(
    val name: String,
) : NavKey

@Serializable
data class FakeDetail(
    val name: String,
) : NavKey

/** Counts clears, to prove that a popped screen's ViewModel goes with it. */
class DetailViewModel : ViewModel() {
    override fun onCleared() {
        cleared++
    }

    companion object {
        var cleared = 0
    }
}

/** A feature with two screens, contributed to the real Hilt set the way feature modules will be. */
class FakeFeature(
    private val name: String,
    override val order: Int = 0,
    override val distributionClass: DistributionClass = DistributionClass.PS,
    override val requiredAccess: Set<AccessId> = emptySet(),
) : FeatureEntry {
    override val id = FeatureId(name)
    override val title = android.R.string.untitled
    override val icon = android.R.drawable.ic_menu_info_details
    override val tier = Tier.L0
    override val route: NavKey = FakeList(name)

    override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) {
        addEntryProvider(FakeList(name), name) { _: NavKey ->
            Column {
                Text("Screen of $name")
                OutlinedButton(onClick = { navigator.push(FakeDetail(name)) }) { Text("Open $name detail") }
            }
        }
        addEntryProvider(FakeDetail(name), "$name detail") { _: NavKey ->
            viewModel { DetailViewModel() }
            Text("Detail of $name")
        }
    }

    @Composable
    override fun HomeCard(onOpen: () -> Unit) {
        OutlinedCard(onClick = onOpen) { Text("Card $name") }
    }
}
