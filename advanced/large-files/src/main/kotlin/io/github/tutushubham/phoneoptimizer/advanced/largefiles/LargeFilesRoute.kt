package io.github.tutushubham.phoneoptimizer.advanced.largefiles

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.tutushubham.disclosure.DisclosureTarget
import io.github.tutushubham.disclosure.DisclosureText
import io.github.tutushubham.disclosure.rememberDisclosureRequester
import io.github.tutushubham.media.MediaRemover
import io.github.tutushubham.media.MediaSource
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.phoneoptimizer.advanced.restrictedaccess.allFilesAccess
import io.github.tutushubham.safety.HistoryStore
import io.github.tutushubham.safety.Safety
import java.io.File
import io.github.tutushubham.phoneoptimizer.advanced.restrictedaccess.R as RestrictedR

private fun largeFilesViewModel(context: Context): LargeFilesViewModel {
    val access = allFilesAccess(context)
    val granted = {
        access.refresh()
        access.state.value == AccessState.Granted
    }
    val store = largeFilesStore(context, granted)
    // A path is checked again here; a media or document uri was judged when it was listed.
    val safety = Safety({ key -> key.startsWith("/") && !store.mayDelete(key) }, HistoryStore(context))
    return LargeFilesViewModel(MediaSource(context), MediaRemover(context), store, safety, access)
}

private fun mediaPermissions(): List<String> =
    when {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
            listOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
        }

        else -> {
            listOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            )
        }
    }

/** Hands one file, read only, to the system viewer. False when nothing on the phone opens it. */
private fun open(
    context: Context,
    file: LargeFile,
): Boolean =
    try {
        val uri = file.uri ?: FileProvider.getUriForFile(context, "${context.packageName}.largefiles", File(file.key))
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, context.contentResolver.getType(uri) ?: "*/*")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
        )
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    }

@Composable
internal fun LargeFilesRoute(
    model: LargeFilesViewModel = LocalContext.current.applicationContext.let { context -> viewModel { largeFilesViewModel(context) } },
) {
    val context = LocalContext.current
    val state by model.state.collectAsStateWithLifecycle()
    var pickFailed by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(model) {
        model.resume()
        onPauseOrDispose {}
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree -> tree?.let(model::pick) }
    val system =
        rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            model.answered(result.resultCode == Activity.RESULT_OK)
        }
    state.request?.let { request ->
        LaunchedEffect(request) {
            model.requestLaunched()
            system.launch(IntentSenderRequest.Builder(request.intentSender).build())
        }
    }
    val media =
        rememberDisclosureRequester(
            target = DisclosureTarget.Runtime(mediaPermissions()),
            text =
                DisclosureText(
                    title = stringResource(R.string.large_media_disclosure_title),
                    body = stringResource(R.string.large_media_disclosure_body),
                    acceptLabel = stringResource(R.string.large_media_disclosure_accept),
                    declineLabel = stringResource(R.string.large_media_disclosure_decline),
                    settingsNote = stringResource(R.string.large_media_disclosure_settings_note),
                    settingsLabel = stringResource(R.string.large_media_disclosure_settings),
                ),
        ) { model.resume() }
    val files =
        rememberDisclosureRequester(
            target = DisclosureTarget.Special(model.allFiles),
            text =
                DisclosureText(
                    title = stringResource(RestrictedR.string.all_files_disclosure_title),
                    body = stringResource(RestrictedR.string.all_files_disclosure_body),
                    acceptLabel = stringResource(RestrictedR.string.all_files_disclosure_accept),
                    declineLabel = stringResource(RestrictedR.string.all_files_disclosure_decline),
                    settingsNote = stringResource(RestrictedR.string.all_files_disclosure_settings_note),
                    settingsLabel = stringResource(RestrictedR.string.all_files_disclosure_settings),
                ),
        ) { model.resume() }
    BackHandler(enabled = state.preview != null, onBack = model::dismiss)
    LargeFilesScreen(
        state = state,
        actions =
            LargeFilesActions(
                onSource = model::show,
                onThreshold = model::threshold,
                onAllowMedia = media::launch,
                onAllowFiles = files::launch,
                onPick = {
                    pickFailed =
                        try {
                            picker.launch(null)
                            false
                        } catch (_: ActivityNotFoundException) {
                            true
                        }
                },
                onReload = model::load,
                onCancel = model::cancel,
                onSelect = model::select,
                onReview = model::review,
                onDismiss = model::dismiss,
                onConfirm = model::confirm,
                onStop = model::stopDeleting,
                onOpen = model::askOpen,
                onDismissOpen = model::dismissOpen,
                onConfirmOpen = { model.confirmOpen()?.let { if (!open(context, it)) model.openFailed() } },
            ),
        pickFailed = pickFailed,
    )
}
