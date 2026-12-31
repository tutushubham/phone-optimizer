package io.github.tutushubham.phoneoptimizer.feature.battery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.CardState
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.designsystem.FillCell
import io.github.tutushubham.designsystem.Posture
import io.github.tutushubham.designsystem.ScreenBackground
import io.github.tutushubham.designsystem.SourceLabel
import io.github.tutushubham.designsystem.Sparkline
import io.github.tutushubham.designsystem.StateCard
import io.github.tutushubham.designsystem.TabletopLayout
import io.github.tutushubham.designsystem.Tile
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
private const val SURFACE_ALPHA = 0.6f

/** The room two value tiles need side by side at normal text size. */
private val SideBySide = 300.dp

/** Capacity implied by the charge left and the level. Null when either is missing: nothing is guessed. */
internal fun estimatedCapacityMah(status: BatteryStatus): Int? {
    val counter = status.chargeCounterMicroAmpHours?.value ?: return null
    val level = status.levelPercent?.value?.takeIf { it in 1..100 } ?: return null
    return (counter / 1000.0 * 100 / level).roundToInt()
}

@Composable
internal fun BatteryRoute(viewModel: BatteryViewModel = defaultViewModel()) {
    val reading by viewModel.reading.collectAsStateWithLifecycle()
    // Held above the layout choice, so folding or rotating keeps the line.
    val temperatures =
        rememberSinceOpened(reading) {
            it.status.temperatureCelsius
                ?.value
        }
    // F1.3: no design capacity is known, so there is no estimate (docs/screens/battery.md, default hidden).
    BatteryScreen(reading, temperatures, designCapacityMah = null, info = rememberAdaptiveInfo())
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
internal fun BatteryScreen(
    reading: BatteryReading?,
    temperatures: List<Float?>,
    designCapacityMah: Int?,
    info: AdaptiveInfo,
) {
    // Held above the layout choice, so folding or rotating keeps it open.
    var aboutOpen by rememberSaveable { mutableStateOf(false) }
    val about = @Composable { About(aboutOpen) { aboutOpen = !aboutOpen } }
    val header = @Composable { Header(reading) }
    val values = @Composable { if (reading != null) Values(reading.status, temperatures, designCapacityMah) }
    val root = Modifier.fillMaxSize().safeDrawingPadding()
    ScreenBackground(Modifier.fillMaxSize()) {
        when {
            info.posture == Posture.Tabletop -> {
                TabletopLayout(
                    // Little space above and below, so the cell stays whole above the fold.
                    top = { Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { header() } },
                    bottom = { Stack(Modifier.padding(16.dp), values, about) },
                    modifier = root,
                    info = info,
                )
            }

            // On a wide window with no fold to follow, the cell has the start pane to itself.
            info.widthClass == WidthClass.Expanded && info.fold?.avoid != true -> {
                TwoPane(first = header, second = { Stack(Modifier, values, about) }, modifier = root, info = info)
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
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Level(reading) }
        }
    }
}

// The cell is filled to the reported level and nothing else; it moves only while the phone says it is charging.
@Composable
private fun Level(reading: BatteryReading) {
    val level = reading.status.levelPercent?.value
    FillCell(
        level = level?.let { it / 100f },
        live = reading.status.charging == ChargingState.Charging,
        // Softer than the text, so the number stays readable where the surface runs through it.
        surfaceColor = MaterialTheme.colorScheme.primary.copy(alpha = SURFACE_ALPHA),
    ) {
        Crossfade(level, label = "level") {
            Text(
                levelText(it),
                // A missing level is words, not a number, so it is not set as large as one.
                style =
                    (if (it == null) MaterialTheme.typography.titleLarge else DsTokens.numbers.hero)
                        .copy(textDirection = TextDirection.Content),
                textAlign = TextAlign.Center,
            )
        }
        Text(
            statusText(reading.status.charging),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        reading.plug?.let { PlugLine(it) }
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
internal fun Announcement(status: BatteryStatus) {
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
    temperatures: List<Float?>,
    designCapacityMah: Int?,
) {
    val locale = LocalConfiguration.current.locales[0]
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        status.health?.takeIf { it != BatteryHealth.Good }?.let { HealthCaution(it) }
        Temperature(status.temperatureCelsius?.value, temperatures)
        TilePair(
            { modifier ->
                ValueTile(
                    R.string.battery_voltage,
                    status.voltageMillivolts?.value?.let {
                        val millivolts = String.format(locale, "%,d", it)
                        Shown(
                            stringResource(R.string.battery_millivolts, millivolts),
                            stringResource(R.string.battery_millivolts_spoken, millivolts),
                        )
                    },
                    modifier,
                )
            },
            { modifier ->
                ValueTile(
                    R.string.battery_health,
                    status.health?.let { Shown(stringResource(healthName(it))) },
                    modifier,
                    missing = R.string.battery_unknown,
                )
            },
        )
        TilePair(
            { ValueTile(R.string.battery_technology, status.technology?.let { name -> Shown(name) }, it) },
            {
                ValueTile(
                    R.string.battery_cycle_count,
                    status.cycleCount?.value?.let { count -> Shown(count.toString()) },
                    it,
                    missing = R.string.battery_cycle_missing,
                )
            },
        )
        val counter = status.chargeCounterMicroAmpHours?.value
        Tile(Modifier.fillMaxWidth()) {
            ValueRow(R.string.battery_charge_counter, counter?.let { milliampHours((it / 1000.0).roundToInt()) })
            if (counter != null) {
                Text(stringResource(R.string.battery_charge_counter_note), style = MaterialTheme.typography.bodySmall)
            }
        }
        Estimate(status, designCapacityMah)
    }
}

/** Two tiles side by side and equally high, or one under the other where there is no room for two. */
@Composable
private fun TilePair(
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    val room = SideBySide * LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= room) {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                first(Modifier.weight(1f).fillMaxHeight())
                second(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                first(Modifier.fillMaxWidth())
                second(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ValueTile(
    label: Int,
    value: Shown?,
    modifier: Modifier,
    missing: Int = R.string.battery_not_reported,
) {
    Tile(modifier) { ValueRow(label, value, missing) }
}

// The line is drawn only beside a current value, and once there are two readings: one is not a trend.
@Composable
private fun Temperature(
    now: Float?,
    since: List<Float?>,
) {
    val locale = LocalConfiguration.current.locales[0]

    fun degrees(value: Float) = String.format(locale, "%.1f", value)
    Tile(Modifier.fillMaxWidth()) {
        ValueRow(
            R.string.battery_temperature,
            now?.let {
                Shown(
                    stringResource(R.string.battery_celsius, degrees(it)),
                    stringResource(R.string.battery_celsius_spoken, degrees(it)),
                )
            },
        )
        val seen = since.filterNotNull()
        if (now != null && seen.size >= 2) {
            Sparkline(
                since,
                contentDescription =
                    stringResource(
                        R.string.battery_temperature_trend,
                        degrees(seen.min()),
                        degrees(seen.max()),
                        degrees(seen.last()),
                    ),
            )
            Text(stringResource(R.string.battery_temperature_since), style = MaterialTheme.typography.labelSmall)
        }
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
            Text(
                it.text,
                style =
                    (if (value == null) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                        .copy(textDirection = TextDirection.Content),
                modifier = spoken,
            )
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
    Tile(Modifier.fillMaxWidth()) {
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
