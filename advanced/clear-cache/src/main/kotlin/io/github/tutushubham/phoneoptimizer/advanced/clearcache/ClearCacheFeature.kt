package io.github.tutushubham.phoneoptimizer.advanced.clearcache

import android.app.Activity
import android.app.usage.StorageStatsManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Process
import android.os.storage.StorageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.tutushubham.access.usageAccess
import io.github.tutushubham.disclosure.DisclosureTarget
import io.github.tutushubham.disclosure.DisclosureText
import io.github.tutushubham.disclosure.rememberDisclosureRequester
import io.github.tutushubham.feature.DistributionClass
import io.github.tutushubham.feature.FeatureEntry
import io.github.tutushubham.feature.FeatureNavigator
import io.github.tutushubham.feature.HelpEntry
import io.github.tutushubham.feature.Tier
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.phoneoptimizer.advanced.restrictedaccess.allFilesAccess
import io.github.tutushubham.safety.HistoryStore
import kotlinx.serialization.Serializable
import java.io.IOException
import javax.inject.Inject
import io.github.tutushubham.phoneoptimizer.advanced.restrictedaccess.R as RestrictedR

@Serializable
data object ClearCacheKey : NavKey

/** F4 in `full`: Android's own dialog clears other apps' shared-storage cache. */
class ClearCacheFeature
    @Inject
    constructor() : FeatureEntry {
        override val id = CACHE
        override val title = R.string.clear_title
        override val icon = android.R.drawable.ic_menu_manage
        override val tier = Tier.L1
        override val help =
            listOf(
                HelpEntry(R.string.clear_help_does_q, R.string.clear_help_does_a),
                HelpEntry(R.string.clear_help_cannot_q, R.string.clear_help_cannot_a),
            )
        override val distributionClass = DistributionClass.PP
        override val route: NavKey = ClearCacheKey
        override val order = 40
        override val requiredAccess = setOf(AccessId.AllFiles, AccessId.UsageAccess)

        override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) {
            addEntryProvider(ClearCacheKey, "cache-helper") { _: NavKey -> ClearCacheDestination() }
        }

        @Composable
        override fun HomeCard(onOpen: () -> Unit) {
            OutlinedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.clear_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.clear_heading), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class ClearCacheModule {
    @Binds
    @IntoSet
    abstract fun entry(feature: ClearCacheFeature): FeatureEntry
}

/** The shared-storage cache Android reports for this user; null without usage access. */
private fun sharedCacheBytes(context: Context): Long? =
    try {
        context
            .getSystemService(StorageStatsManager::class.java)
            .queryStatsForUser(StorageManager.UUID_DEFAULT, Process.myUserHandle())
            .externalCacheBytes
    } catch (_: SecurityException) {
        null
    } catch (_: IOException) {
        null
    }

@Composable
private fun ClearCacheDestination() {
    val context = LocalContext.current
    val app = context.applicationContext
    val model =
        viewModel<ClearCacheViewModel>(
            factory =
                viewModelFactory {
                    initializer {
                        ClearCacheViewModel(HistoryStore(app), createSavedStateHandle(), { sharedCacheBytes(app) })
                    }
                },
        )
    val files = remember(app) { allFilesAccess(app) }
    val usage = remember(app) { usageAccess(app) }
    val filesState by files.state.collectAsStateWithLifecycle()
    val usageState by usage.state.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            files.refresh()
            usage.refresh()
        }
    }

    val filesDisclosure =
        rememberDisclosureRequester(
            target = DisclosureTarget.Special(files),
            text =
                DisclosureText(
                    title = stringResource(RestrictedR.string.all_files_disclosure_title),
                    body = stringResource(RestrictedR.string.all_files_disclosure_body),
                    acceptLabel = stringResource(RestrictedR.string.all_files_disclosure_accept),
                    declineLabel = stringResource(RestrictedR.string.all_files_disclosure_decline),
                    settingsNote = stringResource(RestrictedR.string.all_files_disclosure_settings_note),
                    settingsLabel = stringResource(RestrictedR.string.all_files_disclosure_settings),
                ),
        ) { files.refresh() }
    val usageDisclosure =
        rememberDisclosureRequester(
            target = DisclosureTarget.Special(usage),
            text =
                DisclosureText(
                    title = stringResource(R.string.clear_usage_title),
                    body = stringResource(R.string.cache_disclosure_body),
                    acceptLabel = stringResource(R.string.clear_usage_accept),
                    declineLabel = stringResource(R.string.clear_usage_decline),
                    settingsNote = stringResource(R.string.clear_usage_settings_note),
                    settingsLabel = stringResource(R.string.clear_usage_settings),
                ),
        ) { usage.refresh() }
    val dialog =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            model.finished(it.resultCode == Activity.RESULT_OK)
        }

    ClearCacheRoute(model, filesState, usageState, filesDisclosure::launch, usageDisclosure::launch) {
        try {
            dialog.launch(Intent(StorageManager.ACTION_CLEAR_APP_CACHE))
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
