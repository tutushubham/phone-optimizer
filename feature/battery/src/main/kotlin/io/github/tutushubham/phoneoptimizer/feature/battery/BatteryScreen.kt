package io.github.tutushubham.phoneoptimizer.feature.battery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.CardState
import io.github.tutushubham.designsystem.Posture
import io.github.tutushubham.designsystem.SourceLabel
import io.github.tutushubham.designsystem.StateCard
import io.github.tutushubham.designsystem.TabletopLayout
import io.github.tutushubham.designsystem.TwoPane
import io.github.tutushubham.designsystem.WidthClass
import io.github.tutushubham.designsystem.rememberAdaptiveInfo
import io.github.tutushubham.device.BatteryHealth
import io.github.tutushubham.device.BatteryStatus
import io.github.tutushubham.device.ChargingState
import io.github.tutushubham.model.Source
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val ANNOUNCE_GAP_MILLIS = 5_000L
private const val ANNOUNCE_STEP = 5

/** Capacity implied by the charge left and the level. Null when either is missing: nothing is guessed. */
internal fun estimatedCapacityMah(status: BatteryStatus): Int? {
    val counter = status.chargeCounterMicroAmpHours?.value ?: return null
    val level = status.levelPercent?.value?.takeIf { it in 1..100 } ?: return null
    return (counter / 1000.0 * 100 / level).roundToInt()
}

@Composable
internal fun BatteryRoute(viewModel: BatteryViewModel = defaultViewModel()) {
    val reading by viewModel.reading.collectAsStateWithLifecycle()
    // F1.3: no design capacity is known, so there is no estimate (docs/screens/battery.md, default hidden).
    BatteryScreen(reading = reading, designCapacityMah = null, info = rememberAdaptiveInfo())
}

@Composable
private fun defaultViewModel(): BatteryViewModel {
    val context = LocalContext.current.applicationContext
    return viewModel { BatteryViewModel(context) }
}

@Composable
internal fun statusText(charging: ChargingState?): String =
    stringResource(
        when (charging) {
            ChargingState.Charging -> R.string.battery_charging
            ChargingState.Discharging -> R.string.battery_discharging
            ChargingState.Full -> R.string.battery_full
            ChargingState.NotCharging -> R.string.battery_not_charging
            null -> R.string.battery_status_unknown
        },
    )

@Composable
private fun levelText(level: Int?): String =
    if (level == null) stringResource(R.string.battery_level_unknown) else stringResource(R.string.battery_level, level)

@Composable
internal fun summary(reading: BatteryReading?): String =
    if (reading == null) {
        stringResource(R.string.battery_reading)
    } else {
        stringResource(
            R.string.battery_summary,
            levelText(reading.status.levelPercent?.value),
            statusText(reading.status.charging),
        )
    }

@Composable
internal fun BatteryScreen(
    reading: BatteryReading?,
    designCapacityMah: Int?,
    info: AdaptiveInfo,
) {
    // Held above the layout choice, so folding or rotating keeps it open.
    var aboutOpen by rememberSaveable { mutableStateOf(false) }
    val about = @Composable { About(aboutOpen) { aboutOpen = !aboutOpen } }
    val header = @Composable { Header(reading) }
    val values = @Composable { if (reading != null) Values(reading.status, designCapacityMah) }
    val root = Modifier.fillMaxSize().safeDrawingPadding()
    Box {
        when {
            info.posture == Posture.Tabletop -> {
                TabletopLayout(
                    top = { Box(Modifier.padding(16.dp)) { header() } },
                    bottom = { Stack(Modifier.padding(16.dp), values, about) },
                    modifier = root,
                    info = info,
                )
            }

            // A fold to avoid keeps the header in the start pane, so nothing crosses it.
            info.widthClass == WidthClass.Expanded && info.fold?.avoid != true -> {
                Column(root) {
                    Box(Modifier.padding(start = 24.dp, top = 16.dp, end = 24.dp)) { header() }
                    TwoPane(first = values, second = about, modifier = Modifier.weight(1f), info = info)
                }
            }

            info.widthClass != WidthClass.Compact -> {
                TwoPane(first = { Stack(Modifier, header, values) }, second = about, modifier = root, info = info)
            }

            else -> {
                Stack(root.verticalScroll(rememberScrollState()).padding(16.dp), header, values, about)
            }
        }
        if (reading != null) Announcement(reading.status)
    }
}

@Composable
private fun Stack(
    modifier: Modifier,
    vararg parts: @Composable () -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) { parts.forEach { it() } }
}

@Composable
private fun Header(reading: BatteryReading?) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.battery_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        if (reading == null) {
            Text(stringResource(R.string.battery_reading), style = MaterialTheme.typography.titleLarge)
        } else {
            Level(reading)
        }
    }
}

@Composable
private fun Level(reading: BatteryReading) {
    val level = reading.status.levelPercent?.value
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Static: the level is real. The text beside it says the same, so the ring is silent.
        if (level != null) {
            CircularProgressIndicator(
                progress = { level / 100f },
                modifier = Modifier.size(64.dp).clearAndSetSemantics {},
            )
        }
        Column {
            Crossfade(levelText(level), label = "level") { Text(it, style = MaterialTheme.typography.displaySmall) }
            Text(statusText(reading.status.charging), style = MaterialTheme.typography.titleMedium)
            reading.plug?.let { PlugLine(it) }
        }
    }
}

@Composable
private fun PlugLine(plug: Plug) {
    val name =
        when (plug) {
            Plug.Ac -> R.string.battery_plug_ac
            Plug.Usb -> R.string.battery_plug_usb
            Plug.Wireless -> R.string.battery_plug_wireless
            Plug.Dock -> R.string.battery_plug_dock
        }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(android.R.drawable.ic_lock_idle_charging),
            contentDescription = null,
            modifier = Modifier.padding(end = 4.dp).size(16.dp),
        )
        Text(stringResource(name))
    }
}

// TalkBack hears level steps of 5% and status changes, at most every 5 s.
@Composable
private fun Announcement(status: BatteryStatus) {
    val step = status.levelPercent?.value?.let { it / ANNOUNCE_STEP * ANNOUNCE_STEP }
    val words =
        if (step == null) {
            statusText(status.charging)
        } else {
            stringResource(R.string.battery_announcement, step, statusText(status.charging))
        }
    val latest by rememberUpdatedState(words)
    var spoken by remember { mutableStateOf(words) }
    LaunchedEffect(Unit) {
        snapshotFlow { latest }.collect {
            if (it != spoken) {
                spoken = it
                delay(ANNOUNCE_GAP_MILLIS)
            }
        }
    }
    Box(
        Modifier.size(1.dp).semantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = spoken
        },
    )
}

private data class Shown(
    val text: String,
    val spoken: String = text,
)

@Composable
private fun Values(
    status: BatteryStatus,
    designCapacityMah: Int?,
) {
    val locale = LocalConfiguration.current.locales[0]
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        status.health?.takeIf { it != BatteryHealth.Good }?.let { HealthCaution(it) }
        ValueRow(
            R.string.battery_temperature,
            status.temperatureCelsius?.value?.let {
                val degrees = String.format(locale, "%.1f", it)
                Shown(
                    stringResource(R.string.battery_celsius, degrees),
                    stringResource(R.string.battery_celsius_spoken, degrees),
                )
            },
        )
        ValueRow(
            R.string.battery_voltage,
            status.voltageMillivolts?.value?.let {
                val millivolts = String.format(locale, "%,d", it)
                Shown(
                    stringResource(R.string.battery_millivolts, millivolts),
                    stringResource(R.string.battery_millivolts_spoken, millivolts),
                )
            },
        )
        ValueRow(
            R.string.battery_health,
            status.health?.let { Shown(stringResource(healthName(it))) },
            missing = R.string.battery_unknown,
        )
        ValueRow(R.string.battery_technology, status.technology?.let { Shown(it) })
        val counter = status.chargeCounterMicroAmpHours?.value
        ValueRow(R.string.battery_charge_counter, counter?.let { milliampHours((it / 1000.0).roundToInt()) })
        if (counter != null) {
            Text(stringResource(R.string.battery_charge_counter_note), style = MaterialTheme.typography.bodySmall)
        }
        ValueRow(
            R.string.battery_cycle_count,
            status.cycleCount?.value?.let { Shown(it.toString()) },
            missing = R.string.battery_cycle_missing,
        )
        Estimate(status, designCapacityMah)
    }
}

@Composable
private fun milliampHours(value: Int): Shown {
    val number = String.format(LocalConfiguration.current.locales[0], "%,d", value)
    return Shown(stringResource(R.string.battery_mah, number), stringResource(R.string.battery_mah_spoken, number))
}

private fun healthName(health: BatteryHealth): Int =
    when (health) {
        BatteryHealth.Good -> R.string.battery_health_good
        BatteryHealth.Overheat -> R.string.battery_health_overheat
        BatteryHealth.Dead -> R.string.battery_health_dead
        BatteryHealth.OverVoltage -> R.string.battery_health_over_voltage
        BatteryHealth.Cold -> R.string.battery_health_cold
        BatteryHealth.Failure -> R.string.battery_health_failure
    }

@Composable
private fun HealthCaution(health: BatteryHealth) {
    StateCard(
        state = CardState.Needed,
        title = { Text(stringResource(healthName(health))) },
        body = { Text(stringResource(R.string.battery_health_note)) },
        stateLabel = stringResource(R.string.battery_caution),
    )
}

// One focus item: label, value, source. A missing value has no source to name.
@Composable
private fun ValueRow(
    label: Int,
    value: Shown?,
    missing: Int = R.string.battery_not_reported,
    source: Source = Source.Reported,
) {
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
        Crossfade(value ?: Shown(stringResource(missing)), label = "value") {
            val spoken =
                if (it.spoken == it.text) {
                    Modifier
                } else {
                    Modifier.clearAndSetSemantics { text = AnnotatedString(it.spoken) }
                }
            Text(it.text, style = MaterialTheme.typography.bodyLarge, modifier = spoken)
        }
        if (value != null) {
            val words =
                stringResource(if (source == Source.Estimate) R.string.battery_estimate else R.string.battery_reported)
            // SourceLabel is its own focus item; here it is read as part of the row.
            Box(Modifier.clearAndSetSemantics { text = AnnotatedString(words) }) {
                SourceLabel(source, text = words)
            }
        }
    }
}

@Composable
private fun Estimate(
    status: BatteryStatus,
    designCapacityMah: Int?,
) {
    if (designCapacityMah == null) {
        Text(stringResource(R.string.battery_estimate_hidden))
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.battery_estimate_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        ValueRow(
            R.string.battery_capacity,
            estimatedCapacityMah(status)?.let { milliampHours(it) },
            source = Source.Estimate,
        )
        Text(stringResource(R.string.battery_estimate_method), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun About(
    open: Boolean,
    onToggle: () -> Unit,
) {
    val state = stringResource(if (open) R.string.battery_expanded else R.string.battery_collapsed)
    OutlinedCard(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.battery_about),
            style = MaterialTheme.typography.titleMedium,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics { stateDescription = state }
                    .heightIn(min = 48.dp)
                    .padding(16.dp),
        )
        AnimatedVisibility(open) {
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.battery_about_reported))
                Text(stringResource(R.string.battery_about_missing))
                Text(stringResource(R.string.battery_about_counter))
            }
        }
    }
}
