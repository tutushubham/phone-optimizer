package io.github.tutushubham.phoneoptimizer.feature.battery

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.designsystem.Sparkline
import io.github.tutushubham.designsystem.Tile
import io.github.tutushubham.device.BatteryHealth
import io.github.tutushubham.device.BatteryStatus
import io.github.tutushubham.device.ChargingState

internal const val CHARGING_ICON = "battery-charging-icon"

/** The Battery card on Home (docs/screens/home.md): one focus target, the same values as the Battery screen. */
@Composable
internal fun BatteryHomeCard(
    reading: BatteryReading?,
    levels: List<Float?> = emptyList(),
    onOpen: () -> Unit,
) {
    Box {
        Tile(modifier = Modifier.fillMaxWidth().fillMaxHeight(), onClick = onOpen) {
            Text(stringResource(R.string.battery_title), style = MaterialTheme.typography.titleMedium)
            if (reading == null) {
                Text(stringResource(R.string.battery_reading), style = MaterialTheme.typography.titleLarge)
            } else {
                Values(reading.status)
                Levels(levels)
            }
        }
        if (reading != null) Announcement(reading.status)
    }
}

@Composable
private fun Values(status: BatteryStatus) {
    Crossfade(status.levelPercent?.value, label = "level") {
        if (it == null) {
            Text(stringResource(R.string.battery_home_missing), style = MaterialTheme.typography.titleLarge)
        } else {
            Text(stringResource(R.string.battery_level, it), style = DsTokens.numbers.large)
        }
    }
    StatusLine(status)
    if (status.powerSaveOn) {
        Text(stringResource(R.string.battery_home_saver), style = MaterialTheme.typography.bodyLarge)
    }
    if (status.health == BatteryHealth.Overheat) Hot()
}

// Drawn only once there is something to compare: one reading is not a trend.
@Composable
private fun Levels(levels: List<Float?>) {
    val seen = levels.filterNotNull()
    if (seen.size < 2) return
    Sparkline(
        levels,
        contentDescription = stringResource(R.string.battery_home_trend, seen.first().toInt(), seen.last().toInt()),
        color = MaterialTheme.colorScheme.tertiary,
    )
    Text(stringResource(R.string.battery_home_since), style = MaterialTheme.typography.labelSmall)
}

@Composable
private fun StatusLine(status: BatteryStatus) {
    val locale = LocalConfiguration.current.locales[0]
    val charging = statusText(status.charging)
    val degrees = status.temperatureCelsius?.value?.let { String.format(locale, "%.1f", it) }
    val missing = stringResource(R.string.battery_home_no_temperature)
    // A half-width tile wraps the line: the number keeps its unit.
    val shown = degrees?.let { stringResource(R.string.battery_celsius, it).replace(' ', '\u00a0') } ?: missing
    val spoken = degrees?.let { stringResource(R.string.battery_celsius_spoken, it) } ?: missing
    val line = stringResource(R.string.battery_home_status, charging, shown)
    val words = stringResource(R.string.battery_home_status, charging, spoken)
    Row(verticalAlignment = Alignment.CenterVertically) {
        // The plug means charging; every other state is said by the words alone.
        if (status.charging == ChargingState.Charging) {
            Icon(
                painterResource(android.R.drawable.ic_lock_idle_charging),
                contentDescription = null,
                modifier = Modifier.padding(end = 8.dp).size(20.dp).testTag(CHARGING_ICON),
            )
        }
        Text(
            line,
            style = MaterialTheme.typography.bodyLarge,
            modifier = if (words == line) Modifier else Modifier.clearAndSetSemantics { text = AnnotatedString(words) },
        )
    }
}

@Composable
private fun Hot() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = DsTokens.status.cautionContainer,
        contentColor = DsTokens.status.onCautionContainer,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(android.R.drawable.stat_sys_warning),
                contentDescription = null,
                modifier = Modifier.padding(end = 8.dp).size(20.dp),
            )
            Column {
                Text(stringResource(R.string.battery_home_hot), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.battery_home_cool), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
