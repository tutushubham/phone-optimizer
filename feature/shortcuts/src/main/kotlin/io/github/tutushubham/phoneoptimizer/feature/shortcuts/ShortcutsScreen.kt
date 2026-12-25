package io.github.tutushubham.phoneoptimizer.feature.shortcuts

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tutushubham.designsystem.WidthClass
import io.github.tutushubham.designsystem.rememberAdaptiveInfo
import io.github.tutushubham.device.BatteryReader
import io.github.tutushubham.device.BatteryStatus
import io.github.tutushubham.device.SystemScreen
import io.github.tutushubham.device.SystemScreens

/** The four targets of F2.1, in screen order. The app only opens them; the user makes any change. */
internal enum class Shortcut(
    val screen: SystemScreen,
    @param:StringRes val headline: Int,
    @param:StringRes val info: Int,
    /** The short label of the Home card's button. */
    @param:StringRes val button: Int,
) {
    Display(SystemScreen.Display, R.string.shortcut_display, R.string.shortcut_display_info, R.string.home_display),
    BatterySaver(
        SystemScreen.BatterySaver,
        R.string.shortcut_saver,
        R.string.shortcut_saver_info,
        R.string.shortcut_saver,
    ),
    AllApps(
        SystemScreen.AllApps,
        R.string.shortcut_all_apps,
        R.string.shortcut_all_apps_info,
        R.string.shortcut_all_apps,
    ),
    AppBattery(
        SystemScreen.BatteryOptimization,
        R.string.shortcut_app_battery,
        R.string.shortcut_app_battery_info,
        R.string.home_app_battery,
    ),
}

/** F2.3: battery saver as the phone reports it. */
internal enum class SaverState(
    @param:StringRes val label: Int,
) {
    On(R.string.state_on),
    Off(R.string.state_off),
}

/** No reading yet means no state text, never a guess. */
internal fun saverState(status: BatteryStatus?): SaverState? =
    when {
        status == null -> null
        status.powerSaveOn -> SaverState.On
        else -> SaverState.Off
    }

@Composable
internal fun ShortcutsRoute() {
    val context = LocalContext.current
    // The Activity context keeps the settings screen in the app's task, so back returns here.
    val screens = remember(context) { SystemScreens(context) }
    val reader = remember(context) { BatteryReader(context) }
    // Live: the reader follows the power-save broadcast, so the state is current on return from settings.
    val status by remember(reader) { reader.battery() }.collectAsStateWithLifecycle(initialValue = null as BatteryStatus?)
    val wide = rememberAdaptiveInfo().widthClass != WidthClass.Compact
    ShortcutsScreen(saver = saverState(status), open = screens::open, wide = wide)
}

/** [open] returns false when the phone has no such screen (F2.2): the row says so and is disabled. */
@Composable
internal fun ShortcutsScreen(
    saver: SaverState?,
    open: (SystemScreen) -> Boolean,
    wide: Boolean,
    modifier: Modifier = Modifier,
) {
    var unavailable by rememberSaveable { mutableStateOf(emptySet<Shortcut>()) }
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .safeDrawingPadding()
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.shortcuts_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Shortcut.entries.chunked(if (wide) 2 else 1).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                row.forEach { shortcut ->
                    ShortcutCard(
                        shortcut = shortcut,
                        state = if (shortcut == Shortcut.BatterySaver) saver else null,
                        unavailable = shortcut in unavailable,
                        onClick = { if (!open(shortcut.screen)) unavailable = unavailable + shortcut },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

// One focus target; TalkBack reads the merged text in order: headline, state, then what the tap does.
@Composable
private fun ShortcutCard(
    shortcut: Shortcut,
    state: SaverState?,
    unavailable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(onClick = onClick, enabled = !unavailable, modifier = modifier.heightIn(min = 48.dp)) {
        // Plain texts, not ListItem: ListItem merges its own semantics, which would split the row into two focus
        // targets and leave the clickable card without words.
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(shortcut.headline), style = MaterialTheme.typography.titleMedium)
            state?.let { Text(stringResource(it.label), style = MaterialTheme.typography.labelLarge) }
            Text(
                stringResource(if (unavailable) R.string.shortcut_unavailable else shortcut.info),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
