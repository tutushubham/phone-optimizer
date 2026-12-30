package io.github.tutushubham.phoneoptimizer.advanced.junkscan

import android.content.ActivityNotFoundException
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.tutushubham.device.StorageReader
import io.github.tutushubham.disclosure.DisclosureTarget
import io.github.tutushubham.disclosure.DisclosureText
import io.github.tutushubham.disclosure.rememberDisclosureRequester
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.phoneoptimizer.advanced.restrictedaccess.allFilesAccess
import io.github.tutushubham.safety.HistoryStore
import io.github.tutushubham.safety.Safety
import io.github.tutushubham.phoneoptimizer.advanced.restrictedaccess.R as RestrictedR

private fun junkScanViewModel(context: Context): JunkScanViewModel {
    val access = allFilesAccess(context)
    val rules = junkRules(context)
    val granted = {
        access.refresh()
        access.state.value == AccessState.Granted
    }
    val storage = StorageReader(context)
    return JunkScanViewModel(
        junkStorage(context, rules, granted),
        Safety(rules, HistoryStore(context)),
        access,
        freeSpace = { storage.read().availableBytes?.value },
    )
}

@Composable
internal fun JunkScanRoute(
    model: JunkScanViewModel = LocalContext.current.applicationContext.let { context -> viewModel { junkScanViewModel(context) } },
) {
    val state by model.state.collectAsStateWithLifecycle()
    var pickFailed by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(model) {
        model.refreshAccess()
        onPauseOrDispose {}
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree -> tree?.let(model::pick) }
    val disclosure =
        rememberDisclosureRequester(
            target = DisclosureTarget.Special(model.access),
            text =
                DisclosureText(
                    title = stringResource(RestrictedR.string.all_files_disclosure_title),
                    body = stringResource(RestrictedR.string.all_files_disclosure_body),
                    acceptLabel = stringResource(RestrictedR.string.all_files_disclosure_accept),
                    declineLabel = stringResource(RestrictedR.string.all_files_disclosure_decline),
                    settingsNote = stringResource(RestrictedR.string.all_files_disclosure_settings_note),
                    settingsLabel = stringResource(RestrictedR.string.all_files_disclosure_settings),
                ),
        ) { model.refreshAccess() }
    BackHandler(enabled = state.preview != null, onBack = model::dismiss)
    JunkScanScreen(
        state = state,
        actions =
            JunkScanActions(
                onAllow = disclosure::launch,
                onPick = {
                    pickFailed =
                        try {
                            picker.launch(null)
                            false
                        } catch (_: ActivityNotFoundException) {
                            true
                        }
                },
                onScan = model::scan,
                onCancel = model::cancelScan,
                onSelect = model::select,
                onReview = model::review,
                onDismiss = model::dismiss,
                onConfirm = model::confirm,
                onStop = model::stopDeleting,
            ),
        pickFailed = pickFailed,
    )
}
