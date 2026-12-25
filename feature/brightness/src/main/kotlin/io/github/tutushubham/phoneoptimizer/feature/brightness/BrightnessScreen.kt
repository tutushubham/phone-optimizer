package io.github.tutushubham.phoneoptimizer.feature.brightness

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.access.writeSettingsAccess
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.CardState
import io.github.tutushubham.designsystem.FoldOrientation
import io.github.tutushubham.designsystem.StateCard
import io.github.tutushubham.designsystem.TabletopLayout
import io.github.tutushubham.designsystem.TwoPane
import io.github.tutushubham.designsystem.rememberAdaptiveInfo
import io.github.tutushubham.device.SystemScreen
import io.github.tutushubham.device.SystemScreens
import io.github.tutushubham.disclosure.DisclosureResult
import io.github.tutushubham.disclosure.DisclosureTarget
import io.github.tutushubham.disclosure.DisclosureText
import io.github.tutushubham.disclosure.rememberDisclosureRequester
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.safety.HistoryStore
import io.github.tutushubham.safety.Safety
import kotlinx.coroutines.launch

// docs/ux-flows.md 6.4.
private val MaxColumnWidth = 560.dp

private fun brightnessPresets(context: Context) =
    BrightnessPresets(
        SystemBrightnessSettings(context.contentResolver),
        SavedBrightness(context),
        Safety({ it !in BRIGHTNESS_KEYS }, HistoryStore(context)),
    )

/** What the screen shows, read from the phone on every resume and after every change. */
internal data class BrightnessUi(
    val brightness: Brightness?,
    val granted: Boolean,
    val canRestore: Boolean,
)

@Composable
internal fun BrightnessRoute(
    access: AccessProvider = LocalContext.current.let { context -> remember(context) { writeSettingsAccess(context) } },
    presets: BrightnessPresets = LocalContext.current.let { context -> remember(context) { brightnessPresets(context) } },
    screens: SystemScreens = LocalContext.current.let { context -> remember(context) { SystemScreens(context) } },
    info: AdaptiveInfo = rememberAdaptiveInfo(),
) {
    val owner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var ui by remember { mutableStateOf<BrightnessUi?>(null) }
    // Asked and refused: the buttons then open Display settings (F5.3).
    var denied by rememberSaveable { mutableStateOf(false) }
    var displayUnavailable by rememberSaveable { mutableStateOf(false) }

    fun read() {
        access.refresh()
        val granted = access.state.value == AccessState.Granted
        if (granted) denied = false
        ui = BrightnessUi(presets.current(), granted, presets.canRestore())
    }

    LaunchedEffect(access, presets, owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) { read() }
    }

    val disclosure =
        rememberDisclosureRequester(
            target = DisclosureTarget.Special(access),
            text =
                DisclosureText(
                    title = stringResource(R.string.brightness_disclosure_title),
                    body = stringResource(R.string.brightness_disclosure_body),
                    acceptLabel = stringResource(R.string.brightness_disclosure_accept),
                    declineLabel = stringResource(R.string.brightness_disclosure_decline),
                    settingsNote = stringResource(R.string.brightness_disclosure_settings_note),
                    settingsLabel = stringResource(R.string.brightness_disclosure_settings),
                ),
        ) { result ->
            denied = result == DisclosureResult.Denied || result == DisclosureResult.PermanentlyDenied
            read()
        }

    fun openDisplay() {
        displayUnavailable = !screens.open(SystemScreen.Display)
    }

    // The access is read at the tap: it can be taken away while the screen is open.
    fun whenGranted(change: () -> Unit) {
        access.refresh()
        when {
            access.state.value == AccessState.Granted -> change()
            denied -> openDisplay()
            else -> disclosure.launch()
        }
    }

    // Auto and level are two writes: the phone can take one and refuse the other.
    fun failure(before: Brightness?) =
        if (presets.current() == before) R.string.brightness_failed else R.string.brightness_partly

    fun restore() =
        whenGranted {
            scope.launch {
                val before = presets.current()
                val done = presets.restore()
                read()
                if (done) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(
                    resources.getString(if (done) R.string.brightness_restored else failure(before)),
                )
            }
        }

    fun apply(preset: Preset) =
        whenGranted {
            scope.launch {
                val before = presets.current()
                val previous = presets.apply(preset)
                read()
                snackbar.currentSnackbarData?.dismiss()
                if (previous == null) {
                    snackbar.showSnackbar(resources.getString(failure(before)))
                    return@launch
                }
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                val applied =
                    if (preset == Preset.TwentyPercent) R.string.brightness_applied_20 else R.string.brightness_applied_auto_off
                val auto = resources.getString(if (previous.auto) R.string.brightness_on else R.string.brightness_off)
                val result =
                    snackbar.showSnackbar(
                        resources.getString(applied, percentOf(previous.level), auto),
                        actionLabel = resources.getString(R.string.brightness_snackbar_restore),
                        duration = SnackbarDuration.Long,
                    )
                if (result == SnackbarResult.ActionPerformed) restore()
            }
        }

    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        ui?.let {
            BrightnessScreen(
                ui = it,
                info = info,
                displayUnavailable = displayUnavailable,
                onPreset = { preset -> apply(preset) },
                onRestore = { restore() },
                onAllow = { disclosure.launch() },
                onOpenDisplay = ::openDisplay,
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

/** Book posture: state beside the buttons. Otherwise one centred column, split at a horizontal fold. */
@Composable
internal fun BrightnessScreen(
    ui: BrightnessUi,
    info: AdaptiveInfo,
    displayUnavailable: Boolean,
    onPreset: (Preset) -> Unit,
    onRestore: () -> Unit,
    onAllow: () -> Unit,
    onOpenDisplay: () -> Unit,
) {
    val state: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.brightness_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            if (!ui.granted) AccessCard(displayUnavailable, onAllow, onOpenDisplay)
            StateValues(ui.brightness)
            Text(stringResource(R.string.brightness_note), style = MaterialTheme.typography.bodyMedium)
        }
    }
    val buttons: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val button = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            Button(onClick = { onPreset(Preset.AutoOff) }, modifier = button) {
                Text(stringResource(R.string.brightness_preset_auto_off))
            }
            Button(onClick = { onPreset(Preset.TwentyPercent) }, modifier = button) {
                Text(stringResource(R.string.brightness_preset_20))
            }
            OutlinedButton(onClick = onRestore, enabled = ui.canRestore, modifier = button) {
                Text(stringResource(R.string.brightness_restore))
            }
            if (!ui.canRestore) {
                Text(stringResource(R.string.brightness_nothing_to_restore), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    if (info.fold?.takeIf { it.avoid }?.orientation == FoldOrientation.Vertical) {
        TwoPane(first = state, second = buttons, info = info)
    } else {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            TabletopLayout(
                top = { Box(Modifier.padding(16.dp)) { state() } },
                bottom = { Box(Modifier.padding(16.dp)) { buttons() } },
                modifier = Modifier.widthIn(max = MaxColumnWidth).fillMaxSize(),
                info = info,
            )
        }
    }
}

@Composable
private fun StateValues(brightness: Brightness?) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        // One focus target that reads all the values.
        Column(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (brightness == null) {
                Text(stringResource(R.string.brightness_unknown), style = MaterialTheme.typography.titleMedium)
            } else {
                Text(
                    stringResource(if (brightness.auto) R.string.brightness_auto_on else R.string.brightness_auto_off),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(R.string.brightness_level, percentOf(brightness.level)),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(R.string.brightness_setting, brightness.level),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun AccessCard(
    displayUnavailable: Boolean,
    onAllow: () -> Unit,
    onOpenDisplay: () -> Unit,
) {
    StateCard(
        state = CardState.Needed,
        title = { Text(stringResource(R.string.brightness_access_title)) },
        body = {
            Column {
                Text(stringResource(R.string.brightness_access_body))
                if (displayUnavailable) Text(stringResource(R.string.brightness_display_unavailable))
            }
        },
        actions = {
            TextButton(onClick = onAllow) { Text(stringResource(R.string.brightness_allow)) }
            TextButton(onClick = onOpenDisplay) { Text(stringResource(R.string.brightness_open_display)) }
        },
    )
}
