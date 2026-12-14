package io.github.tutushubham.phoneoptimizer.feature.memory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.designsystem.TwoPane
import io.github.tutushubham.designsystem.WidthClass
import io.github.tutushubham.designsystem.rememberAdaptiveInfo
import io.github.tutushubham.device.MemoryReader
import io.github.tutushubham.device.MemoryStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

private const val REFRESH_MILLIS = 10_000L

/** Figures fit to show: a total above zero and an available amount within it. Anything else is "Not reported". */
internal data class MemoryFigures(
    val totalBytes: Long,
    val availableBytes: Long,
    val low: Boolean,
) {
    val usedBytes: Long get() = totalBytes - availableBytes
}

internal fun MemoryStatus.figures(): MemoryFigures? {
    val total = totalBytes.value
    val available = availableBytes.value
    return if (total > 0 && available in 0..total) MemoryFigures(total, available, low) else null
}

/** Decimal gigabytes with one decimal, as Android's storage screens count them. */
internal fun gigabytes(
    bytes: Long,
    locale: Locale = Locale.getDefault(),
): String = String.format(locale, "%.1f GB", bytes / 1_000_000_000.0)

@Composable
internal fun headline(figures: MemoryFigures?): String =
    if (figures == null) {
        stringResource(R.string.memory_not_reported)
    } else {
        stringResource(R.string.memory_header, gigabytes(figures.availableBytes), gigabytes(figures.totalBytes))
    }

/** Read on resume and every 10 s while resumed; nothing runs in the background. */
@Composable
internal fun rememberMemoryStatus(): MemoryStatus? {
    val context = LocalContext.current
    val reader = remember(context) { MemoryReader(context) }
    val owner = LocalLifecycleOwner.current
    // Read once at once, so the first frame has a value; getMemoryInfo is instant.
    var status by remember(reader) { mutableStateOf<MemoryStatus?>(reader.read()) }
    LaunchedEffect(reader, owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                status = withContext(Dispatchers.Default) { reader.read() }
                delay(REFRESH_MILLIS)
            }
        }
    }
    return status
}

@Composable
internal fun MemoryRoute() {
    val wide = rememberAdaptiveInfo().widthClass != WidthClass.Compact
    MemoryScreen(figures = rememberMemoryStatus()?.figures(), wide = wide)
}

/** F6: values and an explainer. There is deliberately no action on this screen (F6.2). */
@Composable
internal fun MemoryScreen(
    figures: MemoryFigures?,
    wide: Boolean,
) {
    if (wide) {
        TwoPane(
            first = { MemoryValues(figures) },
            second = { Explainer() },
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        )
    } else {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .safeDrawingPadding()
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MemoryValues(figures)
            Explainer()
        }
    }
}

@Composable
private fun MemoryValues(figures: MemoryFigures?) {
    val notReported = stringResource(R.string.memory_not_reported)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.memory_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(headline(figures), style = MaterialTheme.typography.titleLarge)
        if (figures != null) {
            val used = stringResource(R.string.memory_used, gigabytes(figures.usedBytes), gigabytes(figures.totalBytes))
            LinearProgressIndicator(
                progress = { figures.usedBytes.toFloat() / figures.totalBytes },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = used },
            )
        }
        ValueRow(stringResource(R.string.memory_total), figures?.let { gigabytes(it.totalBytes) } ?: notReported)
        ValueRow(stringResource(R.string.memory_available), figures?.let { gigabytes(it.availableBytes) } ?: notReported)
        LowMemoryRow(figures?.low)
    }
}

@Composable
private fun ValueRow(
    label: String,
    value: String,
) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(label, modifier = Modifier.weight(1f))
        Text(value)
    }
}

// The only announced change: a polite live region whose text changes only when the low-memory flag does.
@Composable
private fun LowMemoryRow(low: Boolean?) {
    val caution = low == true
    val color = if (caution) DsTokens.status.caution else Color.Unspecified
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.memory_low), modifier = Modifier.weight(1f))
        if (caution) {
            Icon(
                painterResource(android.R.drawable.stat_sys_warning),
                contentDescription = null,
                tint = color,
                modifier = Modifier.padding(end = 8.dp).size(20.dp),
            )
        }
        val value =
            when (low) {
                null -> R.string.memory_not_reported
                true -> R.string.memory_low_yes
                false -> R.string.memory_low_no
            }
        Text(stringResource(value), color = color)
    }
}

@Composable
private fun Explainer() {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.memory_explainer), modifier = Modifier.padding(16.dp))
    }
}
